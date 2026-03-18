package mx.leolr.restoliforkiosks.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.CreationExtras
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import mx.leolr.restoliforkiosks.KioskApplication
import mx.leolr.restoliforkiosks.constants.ApiConstants
import mx.leolr.restoliforkiosks.constants.UserServiceMode
import mx.leolr.restoliforkiosks.constants.WorkModes
import mx.leolr.restoliforkiosks.repositories.CommandRepository
import mx.leolr.restoliforkiosks.utils.AlertType
import mx.leolr.restoliforkiosks.utils.SelectedProductUI
import mx.leolr.restoliforkiosks.utils.SharedPreferencesManager
import mx.leolr.restoliforkiosks.utils.UserData
import mx.leolr.restoliforkiosks.utils.UserServiceType
import mx.leolr.restoliforkiosks.utils.WorkModeEvents


class ModeViewModel(private val prefs: SharedPreferencesManager,
                    private val repository: CommandRepository): ViewModel() {

    companion object {
        val Factory = object: ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>, extras: CreationExtras): T {
                val app =
                    checkNotNull(extras[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY])
                            as KioskApplication
                return ModeViewModel(prefs = app.prefs, repository = app.commandRepository) as T
            }
        }
    }

    private val _uiEvents = MutableSharedFlow<WorkModeEvents>()
    val uiEvents: SharedFlow<WorkModeEvents> = _uiEvents.asSharedFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    fun onServiceClick(serviceType: UserServiceType, userOrder: List<SelectedProductUI> = emptyList()) =
        viewModelScope.launch {
        // first check if service mode if config for first select mode type:
        val userMode = if (serviceType == UserServiceType.RESTAURANT_SERVICE) {
            UserServiceMode.RESTAURANT
        } else {
            UserServiceMode.TAKE_AWAY
        }
        prefs.setCurrentService(userMode)
        if (prefs.getWorkMode() == WorkModes.FIRST_SELECT_MODE || prefs.getWorkMode().isEmpty()) {
            _uiEvents.emit(WorkModeEvents.NavigateToCommand(userMode))
            return@launch
        }
        // Send command after checking the service mode:
        _uiEvents.emit(
            WorkModeEvents.NavigateToLastStep (
                orderType = userMode,
                selectedProducts = userOrder
            )
        )
    }

    fun onCancelClick() = viewModelScope.launch {
        when (prefs.getWorkMode()) {
            WorkModes.FIRST_SELECT_MODE -> _uiEvents.emit(WorkModeEvents.NavigateToHome)
            else -> {
                val userMode = prefs.getCurrentService()
                _uiEvents.emit(WorkModeEvents.NavigateToCommand(userMode))
            }
        }
    }


    fun sendKioskOrder(userData: UserData, selectedProducts: List<SelectedProductUI>) = viewModelScope.launch {
        val isLoading = _isLoading.value
        if (isLoading) {
            return@launch
        }
        val serviceType = prefs.getCurrentService()
        if (serviceType.isBlank() || serviceType == UserServiceMode.NO_DEFINED) {
            _uiEvents.emit(WorkModeEvents.ShowMessage(
                "Selecciona si tu orden es para llevar o para comer aquí!"))
            return@launch
        }
        if (selectedProducts.isEmpty()) {
            _uiEvents.emit(WorkModeEvents.ShowMessage(
                "Selecciona al menos un producto para poder realizar tu pedido!"))
            return@launch
        }
        _isLoading.value = true
        val responseOrder = repository.sendKioskOrder(
            orderType = serviceType,
            products = selectedProducts,
            userData = userData
        )
        // system message | sellId | sell import | accountName | orderDay
        val orderParts = responseOrder.second.split("|")
        when (responseOrder.first) {
            ApiConstants.SUCCESS_MESSAGE -> {
                _uiEvents.emit(
                    WorkModeEvents.NotifyNewKioskOrder(
                        orderParts[1].toInt(),
                        orderParts[2],
                        orderParts[0]
                    )
                )
            }
            ApiConstants.ERROR_MESSAGE -> {
                _uiEvents.emit(WorkModeEvents.OnAlert(
                    responseOrder.second,
                    "Error al enviar tu orden",
                    AlertType.ERROR_TYPE
                    )
                )
            }
            ApiConstants.ALERT_MESSAGE -> {
                _uiEvents.emit(
                    WorkModeEvents.ShowAlertAndNotifyNewKioskOrder(
                        sellId = orderParts[1].toInt(),
                        accountName = orderParts[3],
                        title = "Error de impresión",
                        message = orderParts[0]
                    )
                )
            }
        }
        _isLoading.value = false
    }
}