package mx.leolr.restoliforkiosks.viewmodels

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.CreationExtras
import androidx.savedstate.savedState
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import mx.leolr.restoliforkiosks.KioskApplication
import mx.leolr.restoliforkiosks.components.ADD_IS_FROM_SELECTED
import mx.leolr.restoliforkiosks.components.ADD_ORIGIN
import mx.leolr.restoliforkiosks.components.ADD_PRODUCT_ID
import mx.leolr.restoliforkiosks.components.ADD_PRODUCT_NAME
import mx.leolr.restoliforkiosks.components.ADD_SELL_DETAIL_ID
import mx.leolr.restoliforkiosks.components.ADD_SELL_ID
import mx.leolr.restoliforkiosks.repositories.AdditionalsRepository
import mx.leolr.restoliforkiosks.utils.AdditionalsState
import mx.leolr.restoliforkiosks.utils.SharedPreferencesManager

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

    init {
        val productName: String = savedState.get<String>(ADD_PRODUCT_NAME) ?: ""
        val productId: Int = savedState.get<Int>(ADD_PRODUCT_ID) ?: 0
        val sellId: Int = savedState.get<Int>(ADD_SELL_ID) ?: 0
        val sellDetailId: Int = savedState.get<Int>(ADD_SELL_DETAIL_ID) ?: 0
        val origin: String = savedState.get<String>(ADD_ORIGIN) ?: "command"
        val isFromSelected: Boolean = savedState.get<Boolean>(ADD_IS_FROM_SELECTED) ?: false
        setInitialState(productName, productId, sellId, sellDetailId, origin, isFromSelected)
    }

    private fun setInitialState(
        productName: String,
        productId: Int,
        sellId: Int,
        sellDetailId: Int,
        origin: String,
        isFromSelected: Boolean) = viewModelScope.launch {
        _uiState.value = _uiState.value.copy(
            mainProductName = productName,
            mainProductId = productId,
            promoSellId = sellId,
            promoSellDetailId = sellDetailId,
            origin = origin,
            isFromSelected = isFromSelected
        )
    }

    fun clearState() = viewModelScope.launch {
        _uiState.value = AdditionalsState()
    }

    val title: Flow<String> = _uiState
        .map { state ->  "OPCIONES PARA ${state.mainProductName}" }
        .distinctUntilChanged()

    @OptIn(ExperimentalCoroutinesApi::class)
    val productGroups = _uiState
        .map { state -> state.mainProductId }
        .distinctUntilChanged()
        .flatMapLatest {productId ->
            repository.getProductGroups(productId)
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )
}