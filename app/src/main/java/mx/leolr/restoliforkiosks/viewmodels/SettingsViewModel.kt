package mx.leolr.restoliforkiosks.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.CreationExtras
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import mx.leolr.restoliforkiosks.KioskApplication
import mx.leolr.restoliforkiosks.R
import mx.leolr.restoliforkiosks.constants.DirectoryConstants
import mx.leolr.restoliforkiosks.constants.WorkModes
import mx.leolr.restoliforkiosks.repositories.SettingsRepository
import mx.leolr.restoliforkiosks.utils.ImageSource
import mx.leolr.restoliforkiosks.utils.SettingsEvents
import mx.leolr.restoliforkiosks.utils.SettingsFormData
import mx.leolr.restoliforkiosks.utils.SettingsUIHints
import mx.leolr.restoliforkiosks.utils.SharedPreferencesManager
import mx.leolr.restoliforkiosks.utils.isInteger
import mx.leolr.restoliforkiosks.utils.isIpAddress
import mx.leolr.restoliforkiosks.utils.isValidText
import java.io.File

class SettingsViewModel(
    private val repository: SettingsRepository,
    private val prefs: SharedPreferencesManager,
    private val app: KioskApplication): ViewModel() {

    companion object {
        val Factory = object: ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>, extras: CreationExtras): T {
                val app = checkNotNull(extras[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY])
                        as KioskApplication
                return SettingsViewModel(app.settingsRepository, app.prefs, app) as T
            }
        }
    }

    private val _uiHintsState = MutableStateFlow(SettingsUIHints())
    val uiHintsState: StateFlow<SettingsUIHints> = _uiHintsState.asStateFlow()

    private val _formDataState = MutableStateFlow(SettingsFormData())
    val formDataState: StateFlow<SettingsFormData> = _formDataState.map {state ->
        var logoPath = app.filesDir.path + DirectoryConstants.LOGO_IMAGE_PATH + "logocomercial.png"
        var systemImage: ImageSource? = null
        if (!File(logoPath).exists()) {
            logoPath = app.filesDir.path + DirectoryConstants.LOGO_IMAGE_PATH + "logocomercial.jpg"
            if (!File(logoPath).exists()) {
                logoPath = app.filesDir.path + DirectoryConstants.LOGO_IMAGE_PATH + "logocomercial.svg"
                if (File(logoPath).exists()) {
                    systemImage = ImageSource.FromFile(logoPath)
                }
            } else {
                systemImage = ImageSource.FromFile(logoPath)
            }
        } else {
            systemImage = ImageSource.FromFile(logoPath)
        }
        state.copy(
            systemName = prefs.getSystemName().ifBlank { "restoli" },
            ktorUrl = prefs.getKtorURL().ifBlank { "192.168.1." },
            ktorPort = prefs.getKtorPort().ifBlank { "8081" },
            phpUrl = prefs.getPhpURL().ifBlank { "192.168.1." },
            phpPort = prefs.getPhpPort().ifBlank { "80" },
            firstModeSelection = prefs.getWorkMode() == WorkModes.FIRST_SELECT_MODE,
            systemImage = systemImage ?: ImageSource.FromResource(R.drawable.logo_app_default)
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SettingsFormData()
    )

    private val _uiEvents = MutableSharedFlow<SettingsEvents>()
    val uiEvents: SharedFlow<SettingsEvents> = _uiEvents.asSharedFlow()


    fun login(password: String) = viewModelScope.launch {
        if (password.isBlank()) {
            _uiEvents.emit(SettingsEvents.ShowMessage("Ingresa tu contraseña"))
            return@launch
        }
        if (repository.hasConfig() && password.trim() == "230690") {
            _uiEvents.emit(SettingsEvents.ShowMessage(
                "No puedes ingresar con esta contraseña si la app ya está configurada"))
            return@launch
        }
        if (!repository.hasConfig() && password.trim() == "230690") {
            _uiEvents.emit(SettingsEvents.CloseLoginDialog)
            return@launch
        }
        val response = repository.login(password.trim())
        if (response.first) {
            _uiEvents.emit(SettingsEvents.ShowMessage("¡Bienvenid@! ${response.second}"))
            _uiEvents.emit(SettingsEvents.CloseLoginDialog)
            return@launch
        }
        _uiEvents.emit(SettingsEvents.ShowMessage("Contraseña incorrecta"))

    }

    fun onSaveSettings(settings: SettingsFormData) = viewModelScope.launch {
        if (!settings.systemName.isValidText()) {
            _uiHintsState.value = _uiHintsState.value.copy(systemHint = "Dato no válido")
            return@launch
        }
        if (!settings.ktorUrl.isIpAddress()) {
            _uiHintsState.value = _uiHintsState.value.copy(ktorUrlHint = "Dirección no válida")
            return@launch
        }
        if (!settings.ktorPort.isInteger()) {
            _uiHintsState.value = _uiHintsState.value.copy(ktorPortHint = "Puerto inválido")
            return@launch
        }
        if (!settings.phpUrl.isIpAddress()) {
            _uiHintsState.value = _uiHintsState.value.copy(phpUrlHint = "Dirección no válida")
            return@launch
        }
        if (!settings.phpPort.isInteger()) {
            _uiHintsState.value = _uiHintsState.value.copy(phpPortHint = "Puerto inválido")
            return@launch
        }
        prefs.setSystemName(settings.systemName)
        prefs.setKtorURL(settings.ktorUrl)
        prefs.setKtorPort(settings.ktorPort)
        prefs.setPhpURL(settings.phpUrl)
        prefs.setPhpPort(settings.phpPort)
        prefs.setWorkMode(if (settings.firstModeSelection) WorkModes.FIRST_SELECT_MODE else WorkModes.FIRST_COMMAND)
        repository.invalidateNetworkSettings()
        _uiHintsState.value = SettingsUIHints()
        _uiEvents.emit(SettingsEvents.OnFinishSaveSettings)
    }

    fun restoreUIState() {
        _uiHintsState.value = _uiHintsState.value.copy(
            isLoading = false,
            systemHint = null,
            ktorUrlHint = null,
            ktorPortHint = null,
            phpUrlHint = null,
            phpPortHint = null
        )
    }
}