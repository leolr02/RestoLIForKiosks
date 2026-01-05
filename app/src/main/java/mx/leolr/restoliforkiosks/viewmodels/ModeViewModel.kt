package mx.leolr.restoliforkiosks.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.CreationExtras
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.launch
import mx.leolr.restoliforkiosks.KioskApplication
import mx.leolr.restoliforkiosks.constants.UserServiceMode
import mx.leolr.restoliforkiosks.constants.WorkModes
import mx.leolr.restoliforkiosks.utils.ServiceType
import mx.leolr.restoliforkiosks.utils.SharedPreferencesManager
import mx.leolr.restoliforkiosks.utils.UserServiceType
import mx.leolr.restoliforkiosks.utils.WorkModeEvents
import kotlin.reflect.KClass


class ModeViewModel(private val prefs: SharedPreferencesManager): ViewModel() {

    companion object {
        val Factory = object: ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>, extras: CreationExtras): T {
                val app =
                    checkNotNull(extras[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY])
                            as KioskApplication
                return ModeViewModel(prefs = app.prefs) as T
            }
        }
    }

    private val _uiEvents = MutableSharedFlow<WorkModeEvents>()
    val uiEvents: SharedFlow<WorkModeEvents> = _uiEvents.asSharedFlow()


    fun onServiceClick(serviceType: UserServiceType) = viewModelScope.launch {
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
        // Enviar la comanda después de elegir el modo de servicio:
        _uiEvents.emit(WorkModeEvents.NavigateToGreetings("¡Enviando orden!"))
    }

}