package mx.leolr.restoliforkiosks.viewmodels

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.CreationExtras
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import mx.leolr.restoliforkiosks.KioskApplication
import mx.leolr.restoliforkiosks.R
import mx.leolr.restoliforkiosks.constants.DirectoryConstants
import mx.leolr.restoliforkiosks.database.entities.LineEntity
import mx.leolr.restoliforkiosks.database.entities.ProductEntity
import mx.leolr.restoliforkiosks.fragments.USER_SERVICE_TYPE
import mx.leolr.restoliforkiosks.repositories.CommandRepository
import mx.leolr.restoliforkiosks.utils.CommandEvents
import mx.leolr.restoliforkiosks.utils.CommandUIState
import mx.leolr.restoliforkiosks.utils.LineUI
import mx.leolr.restoliforkiosks.utils.ProductAdditionalInfo
import mx.leolr.restoliforkiosks.utils.ProductImageSource
import mx.leolr.restoliforkiosks.utils.ProductUI
import mx.leolr.restoliforkiosks.utils.SelectedProductUI
import mx.leolr.restoliforkiosks.utils.SharedPreferencesManager
import mx.leolr.restoliforkiosks.utils.log
import java.io.File
import kotlin.reflect.KClass

class CommandViewModel(
    private val prefs: SharedPreferencesManager,
    private val app: KioskApplication,
    private val repository: CommandRepository,
    val stateHandle: SavedStateHandle): ViewModel()
{

    private val _uiState = MutableStateFlow(CommandUIState())
    val uiState: StateFlow<CommandUIState> = _uiState.asStateFlow()

    private val _uiEvents: MutableSharedFlow<CommandEvents> = MutableSharedFlow<CommandEvents>()
    val uiEvents = _uiEvents.asSharedFlow()

    companion object {
        val Factory = object: ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: KClass<T>, extras: CreationExtras): T {
                val app = extras[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as KioskApplication
                return CommandViewModel(
                    app.prefs,
                    app,
                    app.commandRepository,
                    extras.createSavedStateHandle()) as T
            }
        }
    }

    init {
        stateHandle.get<String>(USER_SERVICE_TYPE)?.let {serviceType ->
            setInitialState(serviceType)
        }
    }


    fun setInitialState(serviceType: String) {
        _uiState.value = _uiState.value.copy(
            serviceType = serviceType
        )
    }


    val linesUi: StateFlow<List<LineUI>> = combine(
        uiState.map { it.selectedLine }.distinctUntilChanged(),
        repository.lines
    ) {selected, lines ->
        val bestSellers = LineEntity (
            -1, "", "PRODUCTOS MÁS VENDIDOS",
            "A", "A", 1,
            "A"
        )
        listOf(LineUI(bestSellers,  isSelected = selected?.entity?.id == -1)) +
                lines.map { entity ->
                    LineUI(
                        entity,
                        isSelected = entity.id == selected?.entity?.id
                    )
                }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList()
    )

    val allProducts: Flow<List<ProductEntity>> = repository.allProducts

    @OptIn(ExperimentalCoroutinesApi::class)
    val productsByLine: Flow<List<ProductEntity>> = _uiState.map { state -> state.selectedLine }
        .flatMapLatest { line ->
            "line:::: $line".log()
            if (line == null) {
                flowOf(emptyList())
            } else {
                "line id: ${line.entity.id}".log()
                repository.getProductsByLine(line.entity.id)
            }
        }

    val commandProducts: StateFlow<List<ProductUI>> = combine(
        uiState.map {state -> state.searchQuery },
        uiState.map { state ->  state.selectedLine },
        productsByLine,
        allProducts
    ) { query, line, byLine, products ->
        if (query.isBlank()) {
            byLine to (line?.entity?.id != null && line.entity.id < 0)
        } else {
            products.filter {product ->
                product.name.contains(query, true) ||
                        product.price.toString().contains(query, true)
            } to (line?.entity?.id != null && line.entity.id < 0 )
        }
    }.map {productData ->
        transformToProductModel(productData.first, productData.second)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList()
    )

    val productsOrder: StateFlow<List<SelectedProductUI>> = uiState
        .map { state ->  state.selectedProducts }
        .distinctUntilChanged()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    val totalOrder: StateFlow<Double> = uiState
        .map {state -> state.totalOrder }
        .distinctUntilChanged()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = 0.0
        )

    fun setCurrentLine(line: LineUI) = viewModelScope.launch {
        _uiState.value = _uiState.value.copy(
            selectedLine = line
        )
    }

    fun transformToProductModel(products: List<ProductEntity>, bestSeller: Boolean = false): List<ProductUI> = products.mapNotNull {product ->
        if (product.is86 == "A") {
            null
        } else {
            val imageSource = if (product.image.isNotBlank()) {
                val filePath = app.filesDir.path + DirectoryConstants.RECIPE_IMAGE_PATH + product.image
                ProductImageSource.FromFile(filePath)
            } else {
                val filePath = File(app.filesDir.path + DirectoryConstants.LOGO_IMAGE_PATH + "logo.png")
                if (filePath.exists()) {
                    ProductImageSource.FromLogo(filePath.path)
                } else {
                    ProductImageSource.FromResource(R.drawable.logo_app_default)
                }
            }
            ProductUI(product, bestSeller, imageSource)
        }
    }


    fun onSearchProduct(query: String) = viewModelScope.launch {
        _uiState.value = _uiState.value.copy(searchQuery = query)
    }

    fun checkToOrder(product: ProductUI) = viewModelScope.launch {
        //Verify if product has groups or has option texts
        if (repository.hasGroups(product.entity.id) || product.entity.optionGroups.length > 3) {
            "has product groups or options ".log()
            _uiEvents.emit(CommandEvents.OpenAdditionalsDialog(product))
        } else {
            addToOrder(product, ProductAdditionalInfo())
        }
    }

    fun addToOrder(product: ProductUI,  additionalInfo: ProductAdditionalInfo) {
        _uiState.update {state ->
            val entity = product.entity
            val selectedProduct = SelectedProductUI(
                productId = entity.id,
                productName = entity.name,
                price = entity.price,
                quantity = 1.0,
                subTotal = entity.price,
                additionalInfo = additionalInfo,
                productionCenter = entity.productionCenter,
                selected = true,
                mediaImage = product.imageSource
            )
            val newOrder = state.selectedProducts.map { it.copy(selected = false) } + selectedProduct
            state.copy(selectedProducts = newOrder)
        }
    }

    fun plusQuantity(newQuantity: Double, product: SelectedProductUI, listIndex: Int) {
        _uiState.update { state ->
            val updatedProducts = state.selectedProducts.mapIndexed { index, item ->
                if (item.productId == product.productId && index == listIndex) {
                    item.copy(quantity = newQuantity, subTotal = item.price * newQuantity)
                } else {
                    item
                }
            }
            val totalOrder = updatedProducts.sumOf { it.subTotal }
            state.copy(selectedProducts = updatedProducts, totalOrder = totalOrder)
        }
    }

    fun minusQuantity(newQuantity: Double, product: SelectedProductUI, listIndex: Int) {
        _uiState.update { state ->
            val updatedProducts = state.selectedProducts.mapIndexedNotNull { index, item ->
                if (item.productId == product.productId && index == listIndex) {
                    if (newQuantity == 0.0) {
                        null
                    } else {
                        item.copy(quantity = newQuantity, subTotal = item.price * newQuantity)
                    }
                } else {
                    item
                }
            }
            val totalOrder = updatedProducts.sumOf { it.subTotal }
            state.copy(selectedProducts = updatedProducts, totalOrder = totalOrder)
        }
    }
}