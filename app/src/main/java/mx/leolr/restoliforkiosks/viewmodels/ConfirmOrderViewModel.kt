package mx.leolr.restoliforkiosks.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.CreationExtras
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import mx.leolr.restoliforkiosks.KioskApplication
import mx.leolr.restoliforkiosks.repositories.CommandRepository
import mx.leolr.restoliforkiosks.utils.ConfirmOrderState
import mx.leolr.restoliforkiosks.utils.SelectedProductUI
import mx.leolr.restoliforkiosks.utils.SharedPreferencesManager

class ConfirmOrderViewModel(
    private val repository: CommandRepository,
    private val app: KioskApplication,
    private val prefs: SharedPreferencesManager): ViewModel() {

    companion object {
        @Suppress("UNCHECKED_CAST")
        val Factory: ViewModelProvider.Factory = object: ViewModelProvider.Factory {
            override fun <T : ViewModel> create(modelClass: Class<T>, extras: CreationExtras): T {
                val app = checkNotNull(
                    extras[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY])
                            as KioskApplication
                val savedState = extras.createSavedStateHandle()
                return ConfirmOrderViewModel(
                    app.commandRepository,
                    app,
                    app.prefs
                ) as T
            }
        }
    }

    private val _uiState = MutableStateFlow(ConfirmOrderState())
    val uiState: StateFlow<ConfirmOrderState> = _uiState.asStateFlow()

    val userOrder: StateFlow<List<SelectedProductUI>> = _uiState
        .map { state ->
            state.selectedProducts
        }.distinctUntilChanged()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    fun fillUserOrder(selectedProducts: List<SelectedProductUI>) = viewModelScope.launch {
        _uiState.value = _uiState.value.copy(selectedProducts = selectedProducts)
    }



}