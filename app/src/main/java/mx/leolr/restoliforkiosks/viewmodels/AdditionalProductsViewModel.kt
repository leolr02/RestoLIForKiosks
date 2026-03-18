package mx.leolr.restoliforkiosks.viewmodels

import androidx.core.os.bundleOf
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
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import mx.leolr.restoliforkiosks.KioskApplication
import mx.leolr.restoliforkiosks.components.ADDITIONALS_NOTES
import mx.leolr.restoliforkiosks.components.ADDITIONALS_RESULT
import mx.leolr.restoliforkiosks.components.ADDITIONALS_SELECTED_GROUPS
import mx.leolr.restoliforkiosks.components.ADDITIONALS_SELECTED_SUBPRODUCTS
import mx.leolr.restoliforkiosks.components.ADD_PRODUCT_ID
import mx.leolr.restoliforkiosks.components.ADD_PRODUCT_NAME
import mx.leolr.restoliforkiosks.database.entities.GroupEntity
import mx.leolr.restoliforkiosks.database.entities.SubProductEntity
import mx.leolr.restoliforkiosks.repositories.AdditionalsRepository
import mx.leolr.restoliforkiosks.utils.AdditionalUIEvents
import mx.leolr.restoliforkiosks.utils.AdditionalsState
import mx.leolr.restoliforkiosks.utils.AdditionalsUIItem
import mx.leolr.restoliforkiosks.utils.SharedPreferencesManager
import mx.leolr.restoliforkiosks.utils.log
import kotlin.math.log

class AdditionalProductsViewModel(
    private val repository: AdditionalsRepository,
    private val prefs: SharedPreferencesManager,
    savedState: SavedStateHandle): ViewModel() {
    companion object {
        val Factory: ViewModelProvider.Factory = object: ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>, extras: CreationExtras): T {
                val app = checkNotNull(
                    extras[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY]
                ) as KioskApplication
                val savedState = extras.createSavedStateHandle()
                return AdditionalProductsViewModel(
                    app.additionalsRepository, app.prefs, savedState) as T
            }
        }
    }

    private val _uiState = MutableStateFlow(AdditionalsState())
    val uiState: StateFlow<AdditionalsState> = _uiState.asStateFlow()

    private val _uiEvents = MutableSharedFlow<AdditionalUIEvents>()
    val uiEvents: SharedFlow<AdditionalUIEvents> = _uiEvents.asSharedFlow()

    init {
        val productName: String = savedState.get<String>(ADD_PRODUCT_NAME) ?: ""
        val productId: Int = savedState.get<Int>(ADD_PRODUCT_ID) ?: 0

        setInitialState(productName, productId)
    }

    private fun setInitialState(
        productName: String,
        productId: Int) = viewModelScope.launch {
        _uiState.value = _uiState.value.copy(
            mainProductName = productName,
            mainProductId = productId
        )
    }

    fun clearState() = viewModelScope.launch {
        _uiState.value = AdditionalsState()
    }

    val title: Flow<String> = _uiState
        .map { state ->  "OPCIONES PARA ${state.mainProductName}" }
        .distinctUntilChanged()

    @OptIn(ExperimentalCoroutinesApi::class)
    val dbProductGroups: Flow<List<GroupEntity>> = _uiState
        .map {state ->
            state.mainProductId
        }
        .distinctUntilChanged()
        .flatMapLatest {productId->
            repository.getProductGroups(productId)
        }

    /**
     * Obtains all products in all groups ordered by current product groups
     */
    @OptIn(ExperimentalCoroutinesApi::class)
    val dbProductSubProducts: Flow<List<SubProductEntity>> = dbProductGroups.flatMapLatest { groups ->
        repository.getProductsForGroups(groups.map { it.groupId })
    }

    val additionalsUI: StateFlow<List<AdditionalsUIItem>> = combine(
        dbProductGroups,
        dbProductSubProducts,
        uiState.map {state -> state.groupSelections }.distinctUntilChanged(),
        uiState.map {state -> state.subProductSelections }.distinctUntilChanged()
    ) {dbGroups, dbProducts, selectedGroups, selectedProducts ->
        val uiProducts = dbProducts.map {prod ->
            val currentSelection = selectedProducts.find { it.entity.id == prod.id }
            AdditionalsUIItem.Product(
                entity = prod,
                selected = currentSelection?.selected ?: 0,
                additionalImport = currentSelection?.additionalImport ?: 0.0,
                groupId = prod.groupId,
                originalSelected = currentSelection?.selected ?: 0
            )
        }
        val productsMap = uiProducts.groupBy { it.groupId }
        val flatList = mutableListOf<AdditionalsUIItem>()
        dbGroups.forEach {groupEntity ->
            val currentGroupInfo = selectedGroups.find { it.groupId == groupEntity.groupId }
            flatList.add(
                AdditionalsUIItem.Header(
                    groupId = groupEntity.groupId,
                    min = groupEntity.min,
                    max = groupEntity.max,
                    sumType = groupEntity.additionalSumType,
                    totalGroup = currentGroupInfo?.totalGroup ?: 0.0,
                    totalSelected = currentGroupInfo?.totalSelected ?: 0,
                    entity = groupEntity
                )
            )
            productsMap[groupEntity.groupId]?.let {productsInGroup ->
                flatList.addAll(productsInGroup.map { it.copy(sumType = groupEntity.additionalSumType) })
            }
        }
        flatList
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList()
    )


    fun onIncrement(productUI: AdditionalsUIItem.Product) = viewModelScope.launch {
        val currentGroups = additionalsUI.value.filterIsInstance<AdditionalsUIItem.Header>()
        val productGroup = currentGroups.find { it.groupId == productUI.groupId }

        if (productGroup == null) {
            _uiEvents.emit(AdditionalUIEvents.OnError("No se encontró el grupo del producto seleccionado."))
            return@launch
        }
        if (!isValidMaxQuantity(
                productUI.sumType,
                productUI.groupId,
                productGroup.max,
                additionalsUI.value.filterIsInstance<AdditionalsUIItem.Product>(),
                true)) {
            _uiEvents.emit(AdditionalUIEvents.OnError(
                "No puedes seleccionar más de ${productGroup.max} " +
                        "productos de ${productGroup.entity.groupDescription}"))
            return@launch
        }
        _uiState.update {state ->
            val currentSelections = state.subProductSelections.toMutableList()
            val index = currentSelections.indexOfFirst { it.entity.productId == productUI.entity.productId && it.groupId == productUI.groupId }
            if (index >= 0) {
                val currentProduct = currentSelections[index]
                currentSelections[index] = currentProduct.copy(
                    selected = currentProduct.selected + 1,
                    originalSelected = currentProduct.selected + 1
                )
            } else {
                currentSelections.add(productUI.copy(selected = 1, originalSelected = 1))
            }

            val newProductsInGroup = calculateAmountInGroup(
                groupId =  productGroup.groupId,
                sumType = productGroup.sumType,
                maxGroup = productGroup.max,
                allSelectedProducts = currentSelections
            )
            val finalSelectedProducts = currentSelections.map { current ->
                newProductsInGroup.find {
                    it.entity.productId == current.entity.productId && it.groupId == current.groupId
                } ?: current
            }
            val groupTotal = newProductsInGroup.sumOf { it.additionalImport }
            val groupSelected = newProductsInGroup.sumOf { it.selected }
            val currentGroups = state.groupSelections.toMutableList()
            val groupIndex = currentGroups.indexOfFirst { it.groupId == productUI.groupId }
            val newHeader = AdditionalsUIItem.Header(
                groupId = productGroup.groupId,
                min = productGroup.min,
                max = productGroup.max,
                sumType = productGroup.sumType,
                totalGroup = groupTotal,
                totalSelected = groupSelected,
                entity = productGroup.entity
            )

            if (groupIndex >= 0) currentGroups[groupIndex] = newHeader else currentGroups.add(newHeader)

            state.copy(
                groupSelections = currentGroups,
                subProductSelections = finalSelectedProducts
            )
        }
    }


    fun onDecrement(productUI: AdditionalsUIItem.Product) = viewModelScope.launch {
        if (productUI.selected < 1) {
            return@launch
        }
        var errorMessage: String? = null

        _uiState.update {state ->
            val currentGroups = state.groupSelections.toMutableList()
            val currentProducts = state.subProductSelections.toMutableList()
            val groupIndex = currentGroups.indexOfFirst { it.groupId == productUI.groupId }
            val productIndex = currentProducts.indexOfFirst {
                it.groupId == productUI.groupId && it.entity.productId == productUI.entity.productId
            }

            if (groupIndex < 0) {
                errorMessage = "No se encontró el grupo del producto seleccionado"
                return@update state
            }
            if (productIndex < 0) {
                errorMessage = "No se encontró el producto seleccionado!"
                return@update state
            }
            val productGroup = currentGroups[groupIndex]
            val maxInGroup = productGroup.max
            val productToUpdate = currentProducts[productIndex]
            if (productToUpdate.selected == 1) {
                currentProducts.removeAt(productIndex)
            } else {
                currentProducts[productIndex] = productToUpdate.copy(
                    selected = productToUpdate.selected - 1,
                    originalSelected = productToUpdate.selected - 1)
            }

            val updatedProductsInGroup = calculateAmountInGroup(
                groupId = productUI.groupId,
                sumType = productUI.sumType,
                maxGroup = maxInGroup,
                allSelectedProducts = currentProducts
            )
            val finalSelectedProducts = currentProducts.map {current ->
                updatedProductsInGroup.find {
                    it.entity.productId == current.entity.productId && it.groupId == current.groupId
                } ?: current
            }
            val groupTotal = updatedProductsInGroup.sumOf { it.additionalImport }
            val groupSelected = updatedProductsInGroup.sumOf { it.selected }
            if (groupSelected <= 0) {
                currentGroups.removeAt(groupIndex)
            } else {
                currentGroups[groupIndex] = currentGroups[groupIndex]
                    .copy(totalSelected = groupSelected, totalGroup = groupTotal)
            }

            state.copy(
                groupSelections = currentGroups,
                subProductSelections = finalSelectedProducts
            )
        }
        errorMessage?.let {
            _uiEvents.emit(AdditionalUIEvents.OnError(it))
        }
    }

    fun onDelete(productUI: AdditionalsUIItem.Product) = viewModelScope.launch {
        var errorMessage: String? = null
        _uiState.update {state ->
            val currentProducts = state.subProductSelections.toMutableList()
            val productIndex = currentProducts.indexOfFirst {
                it.groupId == productUI.groupId && it.entity.productId == productUI.entity.productId
            }
            if (productIndex < 0) {
                return@update state
            }
            currentProducts.removeAt(productIndex)
            val currentGroups = state.groupSelections.toMutableList()
            val groupIndex = currentGroups.indexOfFirst { it.groupId == productUI.groupId }
            if (groupIndex < 0) {
                errorMessage = "No se encontró el grupo del producto seleccionado."
                return@update state
            }
            val productGroup = currentGroups[groupIndex]
            val newProductsInGroup = calculateAmountInGroup(
                groupId = productUI.groupId,
                sumType = productUI.sumType,
                maxGroup = productGroup.max,
                allSelectedProducts = currentProducts)
            val finalSelectedProducts = currentProducts.map {current ->
                newProductsInGroup.find {
                    it.entity.productId == current.entity.productId && current.groupId == it.groupId
                } ?: current
            }
            val groupTotal = newProductsInGroup.sumOf { it.additionalImport }
            val groupSelected = newProductsInGroup.sumOf { it.selected }
            if (groupSelected <= 0) {
                currentGroups.removeAt(groupIndex)
            } else {
                currentGroups[groupIndex] = currentGroups[groupIndex]
                    .copy(totalSelected = groupSelected, totalGroup = groupTotal)
            }
            state.copy(
                groupSelections = currentGroups,
                subProductSelections = finalSelectedProducts
            )
        }
        errorMessage?.let {
            _uiEvents.emit(AdditionalUIEvents.OnError(it))
        }
    }

    private fun calculateAmountInGroup(
                                     groupId: Int,
                                     sumType: String,
                                     maxGroup: Int,
                                     allSelectedProducts: List<AdditionalsUIItem.Product>): List<AdditionalsUIItem.Product> {
        val productsInGroup = allSelectedProducts.filter { it.groupId == groupId }
        if (productsInGroup.isEmpty()) {
            return emptyList()
        }
        return when (sumType.lowercase().trim()) {
            "sumatoría", "sumatoria" ->  {
                productsInGroup.map { it.copy(additionalImport = it.selected * it.entity.additionalAmount) }
            }
            "el más caro" -> {
                val maxUnitPrice = productsInGroup.maxOfOrNull { it.entity.additionalAmount } ?: 0.0
                productsInGroup.map {
                    val price = if (it.entity.additionalAmount == maxUnitPrice && it.selected > 0) it.entity.additionalAmount else 0.0
                    it.copy(additionalImport = price)
                }
            }
            "el más barato" -> {
                val minUnitPrice = productsInGroup.minOfOrNull { it.entity.additionalAmount } ?: 0.0
                productsInGroup.map {
                    val price = if (it.entity.additionalAmount == minUnitPrice && it.selected > 0) it.entity.additionalAmount else 0.0
                    it.copy(additionalImport = price)
                }
            }
            "sumatoría máximo", "sumatoría maximo" -> {
                var totalSelected = 0
                productsInGroup.map {p ->
                    totalSelected += p.selected
                    val paidUnits = (totalSelected - maxGroup).coerceIn(0, p.selected)
                    p.copy(additionalImport = paidUnits * p.entity.additionalAmount)
                }
            }
            else -> {// ninguno:
                productsInGroup.map { it.copy(additionalImport = 0.0) }
            }
        }
    }

    fun isValidMaxQuantity(sumType: String,
                           productGroup: Int,
                           maxInGroup: Int,
                           currentProducts: List<AdditionalsUIItem.Product>,
                           plusOne: Boolean = false): Boolean {
        val isMaxSumType = sumType.lowercase().trim() == "sumatoría máximo" ||
                sumType.lowercase().trim() == "sumatoría maximo"
        if (isMaxSumType) return true
        // if plusOne is true, means that currentProducts not have the new product selection:
        val currentSelections = currentProducts
            .filter { it.groupId == productGroup}
            .sumOf { it.selected } + if (plusOne) 1 else 0
        "current selections: $currentSelections max in group: $maxInGroup"
        return maxInGroup >= currentSelections
    }

    fun onConfirmAdditionalsSelection(notes: String) = viewModelScope.launch {
        val currentGroups: List<AdditionalsUIItem.Header> =
            additionalsUI.value.filterIsInstance<AdditionalsUIItem.Header>()
        val selectedGroups = uiState.value.groupSelections
        val selectedProducts = uiState.value.subProductSelections
        if (selectedGroups.isEmpty() && currentGroups.sumOf { it.min } > 0) {
            _uiEvents.emit(AdditionalUIEvents.OnError("Debes de seleccionar mínimo un producto de los que se muestran"))
            return@launch
        }
        currentGroups.forEach {group ->
            val selectedInGroup = selectedGroups.find { it.groupId == group.groupId }?.totalSelected ?: 0
            if (group.min > selectedInGroup) {
                _uiEvents.emit(AdditionalUIEvents.OnError("Selecciona mínimo ${group.min} productos del grupo ${group.entity.groupDescription}"))
                return@launch
            }
            val sumType = group.sumType.lowercase().trim()
            if (sumType != "sumatoría máximo" && sumType != "sumatoría maximo") {
                if (group.max < selectedInGroup) {
                    _uiEvents.emit(AdditionalUIEvents.OnError("Selecciona máximo ${group.max} productos para el grupo ${group.entity.groupDescription}"))
                    return@launch
                }
            }
        }
        "selected groups: $selectedGroups selected products: $selectedProducts".log()
        _uiEvents.emit(AdditionalUIEvents.GetSubProductSelections(
            ADDITIONALS_RESULT,
            bundleOf(
                ADDITIONALS_NOTES to notes.uppercase().trim(),
                ADDITIONALS_SELECTED_GROUPS to selectedGroups,
                ADDITIONALS_SELECTED_SUBPRODUCTS to selectedProducts
            )
        ))
    }
}