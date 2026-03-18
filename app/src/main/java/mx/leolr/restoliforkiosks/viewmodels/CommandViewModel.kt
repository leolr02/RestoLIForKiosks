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
import mx.leolr.restoliforkiosks.constants.ApiConstants
import mx.leolr.restoliforkiosks.constants.DirectoryConstants
import mx.leolr.restoliforkiosks.constants.UserServiceMode
import mx.leolr.restoliforkiosks.constants.WorkModes
import mx.leolr.restoliforkiosks.database.entities.LineEntity
import mx.leolr.restoliforkiosks.database.entities.ProductEntity
import mx.leolr.restoliforkiosks.fragments.USER_SERVICE_TYPE
import mx.leolr.restoliforkiosks.repositories.CommandRepository
import mx.leolr.restoliforkiosks.utils.AdditionalInfo
import mx.leolr.restoliforkiosks.utils.AdditionalsUIItem
import mx.leolr.restoliforkiosks.utils.AlertType
import mx.leolr.restoliforkiosks.utils.CommandEvents
import mx.leolr.restoliforkiosks.utils.CommandUIState
import mx.leolr.restoliforkiosks.utils.LineUI
import mx.leolr.restoliforkiosks.utils.ProductImageSource
import mx.leolr.restoliforkiosks.utils.ProductUI
import mx.leolr.restoliforkiosks.utils.SelectedProductUI
import mx.leolr.restoliforkiosks.utils.SharedPreferencesManager
import mx.leolr.restoliforkiosks.utils.UserData
import mx.leolr.restoliforkiosks.utils.log

import java.io.File
import java.util.UUID
import kotlin.collections.filter
import kotlin.collections.map
import kotlin.collections.sumOf
import kotlin.reflect.KClass

class CommandViewModel(
    private val prefs: SharedPreferencesManager,
    private val app: KioskApplication,
    private val repository: CommandRepository,
    val stateHandle: SavedStateHandle): ViewModel()
{

    private val _uiState = MutableStateFlow(CommandUIState())
    val uiState: StateFlow<CommandUIState> = _uiState.asStateFlow()

    private val _uiEvents: MutableSharedFlow<CommandEvents> = MutableSharedFlow()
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

    val isLoading: StateFlow<Boolean>  = uiState.map { state ->  state.isLoading }
        .distinctUntilChanged()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = false
        )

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
            if (line == null) {
                flowOf(emptyList())
            } else {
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


    fun getLogoImg(): ProductImageSource {
        val filePath = File(
            app.filesDir.path + DirectoryConstants.STATIC_KIOSK_MEDIA + "/logocomercial.png")
        return if (filePath.exists()) {
            ProductImageSource.FromLogo(filePath.path)
        } else  {
            val filePath = File(
                app.filesDir.path + DirectoryConstants.STATIC_KIOSK_MEDIA + "/logocomercial.jpg")
            if (filePath.exists()) {
                ProductImageSource.FromLogo(filePath.path)
            } else {
                ProductImageSource.FromResource(R.drawable.logo_app_default)
            }
        }
    }

    fun transformToProductModel(products: List<ProductEntity>, bestSeller: Boolean = false): List<ProductUI> = products.mapNotNull {product ->
        if (product.is86 == "A") {
            null
        } else {
            val imageSource = if (product.image.isNotBlank()) {
                val filePath = app.filesDir.path + DirectoryConstants.RECIPE_IMAGE_PATH + product.image
                ProductImageSource.FromFile(filePath)
            } else {
                val filePath = File(app.filesDir.path + DirectoryConstants.STATIC_KIOSK_MEDIA + "/default.png")
                if (filePath.exists()) {
                    ProductImageSource.FromLogo(filePath.path)
                } else {
                    val filePath = File(app.filesDir.path + DirectoryConstants.STATIC_KIOSK_MEDIA + "/default.jpg")
                    if (filePath.exists()) {
                        ProductImageSource.FromLogo(filePath.path)
                    } else {
                        val filePath = File(app.filesDir.path + DirectoryConstants.STATIC_KIOSK_MEDIA + "/logocomercial.png")
                        if (filePath.exists()) {
                            ProductImageSource.FromLogo(filePath.path)
                        } else {
                            val filePath = File(app.filesDir.path + DirectoryConstants.STATIC_KIOSK_MEDIA + "/logocomercial.jpg")
                            if (filePath.exists()) {
                                ProductImageSource.FromLogo(filePath.path)
                            } else {
                                ProductImageSource.FromResource(R.drawable.logo_app_default)
                            }
                        }
                    }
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
        val numProductGroups = repository.countProductGroups(product.entity.id)
        if (numProductGroups > 0 || product.entity.optionGroups.length > 2)
        {
            _uiState.value = _uiState.value.copy(temporal = product)
            _uiEvents.emit(CommandEvents.OpenAdditionalsDialog(product, numProductGroups))
        } else {
            addToOrder(product)
        }
    }

    fun addAdditionalsToProduct(
        groups: List<AdditionalsUIItem.Header>?,
        subProducts: List<AdditionalsUIItem.Product>?,
        notes: String) = viewModelScope.launch {
        val currentState = uiState.value
        val currentProduct = currentState.temporal
        if (groups == null) {
            _uiEvents.emit(CommandEvents.OnError("No se encontraron grupos para los productos seleccionados"))
            return@launch
        }
        if (subProducts == null) {
            _uiEvents.emit(CommandEvents.OnError("No se encontraron productos seleccionados"))
            return@launch
        }
        if (currentProduct == null) {
            _uiEvents.emit(CommandEvents.OnAlert(
                "No pudimos encontrar el producto para asignarle los adicionales que elegiste, vuelve a intentarlo nuevamente :(",
                "Error",
                AlertType.ERROR_TYPE))
            return@launch
        }
        addToOrder(currentProduct, AdditionalInfo(notes, "", subProducts, groups))
    }

    fun addToOrder(product: ProductUI,  additionalInfo: AdditionalInfo = AdditionalInfo()) {
        _uiState.update {state ->
            val entity = product.entity

            val additionalAmount = additionalInfo.subRecipes.sumOf { it.additionalImport }

            val selectedProduct = SelectedProductUI(
                productId = entity.id,
                productName = entity.name,
                price = entity.price,
                quantity = 1.0,
                subTotal = entity.price + additionalAmount,
                additionalInfo = additionalInfo,
                productionCenter = entity.productionCenter,
                selected = true,
                unity = entity.unity,
                mediaImage = product.imageSource,
                uuID = UUID.randomUUID().toString()
            )
            val newOrder = state.selectedProducts.map { it.copy(selected = false) } + selectedProduct
            state.copy(selectedProducts = newOrder, totalOrder = newOrder.sumOf { it.subTotal }, temporal = null)
        }
    }

    fun plusQuantity(newQuantity: Double, product: SelectedProductUI) {
        _uiState.update { state ->
            val updatedProducts = state.selectedProducts.map {item ->
                if (item.productId == product.productId && item.uuID == product.uuID) {
                    getNewProductInfo(item, newQuantity)
                } else {
                    item
                }
            }
            val totalOrder = updatedProducts.sumOf { it.subTotal }
            state.copy(selectedProducts = updatedProducts, totalOrder = totalOrder)
        }
    }

    fun minusQuantity(newQuantity: Double, product: SelectedProductUI) {
        _uiState.update { state ->
            val updatedProducts = state.selectedProducts.mapNotNull { item ->
                if (item.productId == product.productId && product.uuID == item.uuID && item.quantity -1 == newQuantity) {
                    if (newQuantity <= 0.0) {
                        null
                    } else {
                        //item.copy(quantity = newQuantity, subTotal = item.price * newQuantity)
                        getNewProductInfo(item, newQuantity)
                    }
                } else {
                    item
                }
            }
            val totalOrder = updatedProducts.sumOf { it.subTotal }
            state.copy(selectedProducts = updatedProducts, totalOrder = totalOrder)
        }
    }

    fun getNewProductInfo(item: SelectedProductUI, newQuantity: Double): SelectedProductUI {
        val currentAdditionals = item.additionalInfo
        val updatedSubRecipes = currentAdditionals.subRecipes.map {sub ->
            val newSubQuantity = sub.originalSelected * newQuantity.toInt()
            //If is bigger than 0 then take the price of additional product for new import
            val unitPrice =  if (sub.additionalImport > 0) sub.entity.additionalAmount else 0.0

            sub.copy(
                selected = newSubQuantity,
                additionalImport = newSubQuantity * unitPrice
            )
        }
        val updatedGroups = currentAdditionals.groups.map {group ->
            val subRecipesInGroup = updatedSubRecipes.filter { it.groupId == group.groupId }
            val totalSelectedInGroup = subRecipesInGroup.sumOf { it.selected }
            val totalAdditionalAmountInGroup = subRecipesInGroup.sumOf { it.additionalImport }
            group.copy(totalSelected = totalSelectedInGroup, totalGroup = totalAdditionalAmountInGroup)
        }
        val newAdditionalImport = updatedSubRecipes.sumOf { it.additionalImport }
        return item.copy(
            quantity = newQuantity,
            subTotal = (item.price * newQuantity) + newAdditionalImport,
            additionalInfo = currentAdditionals.copy(
                subRecipes = updatedSubRecipes,
                groups = updatedGroups
            )
        )
    }


    fun checkOderForBack() = viewModelScope.launch {
        val currentOrder = productsOrder.value
        if (currentOrder.isEmpty()) {
            val screen = when (prefs.getWorkMode()) {
                WorkModes.FIRST_COMMAND -> "home"
                else -> "mode"
            }
            "current screen: $screen   prefs work mode: ${prefs.getWorkMode()}".log()
            _uiEvents.emit(CommandEvents.NavigateTo(screen))
            return@launch
        }
        _uiEvents.emit(CommandEvents.ShowPreventAlert)
    }

    fun checkScreenForNavigate(isConfirmedOrder: Boolean = false) = viewModelScope.launch {
        val screen = if (!isConfirmedOrder)  {
            when (prefs.getWorkMode()) {
                WorkModes.FIRST_COMMAND -> "home"
                else -> "mode"
            }
        } else {
            when (prefs.getWorkMode()) {
                WorkModes.FIRST_COMMAND -> "mode"
                else -> "send order"
            }
        }
        if (screen == "send order") {
            _uiEvents.emit(CommandEvents.RequestUserData)
        } else {
            val products = uiState.value.selectedProducts
            _uiEvents.emit(CommandEvents.NavigateTo(screen, products))
        }
    }

    fun checkUserOrder() = viewModelScope.launch {
        val userOrder = uiState.value.selectedProducts
        if (userOrder.isEmpty()) {
            _uiEvents.emit(CommandEvents.OnError("Selecciona al menos un producto!"))
            return@launch
        }
        _uiEvents.emit(CommandEvents.ConfirmOrder(userOrder))
    }

    fun sendKioskOrder(userData: UserData) = viewModelScope.launch {
        val currentState = uiState.value
        if (currentState.isLoading) {
            return@launch
        }
        val order = currentState.selectedProducts
        if (order.isEmpty()) {
            _uiEvents.emit(CommandEvents.OnError("Selecciona al menos un producto para realizar tu pedido!"))
            return@launch
        }
        val serviceType = currentState.serviceType
        if (serviceType.isBlank() || serviceType == UserServiceMode.NO_DEFINED) {
            _uiEvents.emit(CommandEvents.OnAlert(
                "No se pudo encontrar la forma en la que se va a preparar tu orden, inténtalo nuevamente.",
                "Error", AlertType.ERROR_TYPE
            ))
            return@launch
        }
        _uiState.value = _uiState.value.copy(isLoading = true)
        //Send command from normal process, first select work mode and then command,this is the first process:
        val responseOrder = repository.sendKioskOrder(
            orderType = serviceType,
            products = currentState.selectedProducts,
            userData = userData
        )
        // system message | sellId | sell import | accountName | orderDay
        val orderParts = responseOrder.second.split("|")
        when (responseOrder.first) {
            ApiConstants.SUCCESS_MESSAGE -> {
                _uiEvents.emit(
                    CommandEvents.NotifyNewKioskOrder(
                        orderParts[1].toInt(),
                        orderParts[2],
                        orderParts[0]
                    )
                )
            }
            ApiConstants.ERROR_MESSAGE -> {
                _uiEvents.emit(
                    CommandEvents.OnAlert(responseOrder.second,
                        "Error al enviar tu orden",
                        AlertType.ERROR_TYPE)
                )
            }
            ApiConstants.ALERT_MESSAGE -> {
                // system message | sellId | sell import | accountName | orderDay
                _uiEvents.emit(
                    CommandEvents.ShowAlertAndNotifyNewKioskOrder(
                        sellId = orderParts[1].toInt(),
                        accountName = orderParts[3],
                        title = "Error en impresión",
                        message = orderParts[0])
                )
            }
        }
        _uiState.value = _uiState.value.copy(isLoading = false)
    }

}