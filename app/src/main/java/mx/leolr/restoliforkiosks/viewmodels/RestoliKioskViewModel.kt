package mx.leolr.restoliforkiosks.viewmodels

import android.icu.text.SimpleDateFormat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.CreationExtras
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import mx.leolr.restoliforkiosks.KioskApplication
import mx.leolr.restoliforkiosks.R
import mx.leolr.restoliforkiosks.constants.ApiConstants
import mx.leolr.restoliforkiosks.constants.ApiStaticEndpoints
import mx.leolr.restoliforkiosks.constants.DirectoryConstants
import mx.leolr.restoliforkiosks.repositories.KioskRepository
import mx.leolr.restoliforkiosks.utils.ActivityUIState
import mx.leolr.restoliforkiosks.utils.KioskEvents
import mx.leolr.restoliforkiosks.utils.SharedPreferencesManager
import mx.leolr.restoliforkiosks.utils.log
import java.io.File
import java.util.Date
import java.util.Locale

class RestoliKioskViewModel(
    private val repository: KioskRepository,
    private val prefs: SharedPreferencesManager,
    val app: KioskApplication): ViewModel() {

    companion object {
        val Factory = object: ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>, extras: CreationExtras): T {
                val app = checkNotNull(extras[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY])
                        as KioskApplication
                return RestoliKioskViewModel(app.kioskRepository, app.prefs, app) as T
            }
        }
    }


    private val _uiState = MutableStateFlow(ActivityUIState())
    val uiState: StateFlow<ActivityUIState> = _uiState.asStateFlow()

    private val _uiEvents = MutableSharedFlow<KioskEvents>()
    val uiEvents: SharedFlow<KioskEvents> = _uiEvents.asSharedFlow()


    fun checkConfiguration() = viewModelScope.launch {
        if (!repository.isAppConfigured() && prefs.getSystemName().isBlank()) {
            _uiEvents.emit(KioskEvents.NavigateToSettings(
                app.getString(R.string.initial_configuration_legend)))
        } else {
            _uiEvents.emit(KioskEvents.NavigateToHome)
            checkLastUpdateForBestSellers()
        }
    }

    fun checkLastUpdateForBestSellers() = viewModelScope.launch {
        val currentDate = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
        "check best sellers data: $currentDate".log()
        if (prefs.getLastBestSellersSync().isBlank() || prefs.getLastBestSellersSync() != currentDate) {
            prefs.setLastBestSellersSync(currentDate)
            val response = repository.syncBestSellerProducts()
            _uiEvents.emit(KioskEvents.ShowMessage(
                response.second,
                response.first == ApiConstants.ERROR_MESSAGE
            ))
        }
    }

    fun syncAll(goToHome: Boolean) = viewModelScope.launch {
        if (_uiState.value.isLoading) {
            return@launch
        }
        if (!repository.isAppConfigured()) {
            _uiEvents.emit(KioskEvents.ShowMessage("No está configurada la app"))
            return@launch
        }
        _uiState.value = _uiState.value.copy(isLoading = true)
        val asyncUsers = async { syncKioskUsers() }
        val asyncLines = async { syncKioskLines() }
        val asyncProducts = async { syncKioskProducts() }
        val asyncSubProducts = async { syncKioskSubProducts() }
        val asyncGroups = async { syncKioskGroups() }
        val asyncOptions = async { syncKioskOptions() }
        val asyncMedia = async { syncKioskMedia() }
        listOf(asyncUsers, asyncLines, asyncProducts, asyncSubProducts, asyncGroups, asyncOptions)
            .awaitAll()
        _uiState.value = _uiState.value.copy(isLoading = false)
        if (goToHome) {
            _uiEvents.emit(KioskEvents.NavigateToHome)
        }

        if (KioskRepository.images.isNotEmpty()) {
            launch {
                val homeImagesDir = File(app.filesDir.path + DirectoryConstants.RECIPE_IMAGE_PATH)
                if (!homeImagesDir.exists()) {
                    homeImagesDir.mkdirs()
                }
                val baseUrl = "http://${prefs.getPhpURL()}:${prefs.getPhpPort()}/${prefs.getSystemName()}"
                repository.prepareDownloadFile(
                    localDir = homeImagesDir.path,
                    baseUrl = baseUrl,
                    imageUrl = ApiStaticEndpoints.RECIPES_IMAGE_URL,
                    fileNames = KioskRepository.images
                )
            }
        }

        val kioskMedia = asyncMedia.await()
        /**
         * First home kiosk images, second kiosk media banner
         * the files will get with only file name, for example: home_1_lunes.jpg not with full path
        */
        if (kioskMedia.first.filter { it.isNotBlank() }.isNotEmpty()) {
            launch {
                val homeKioskDir = File(app.filesDir.path + DirectoryConstants.HOME_KIOSK_GALLERY)

                if (!homeKioskDir.exists()) {
                    homeKioskDir.mkdirs()
                }
                val baseUrl = "http://${prefs.getPhpURL()}:${prefs.getPhpPort()}/${prefs.getSystemName()}/"
                repository.prepareDownloadFile(
                    localDir = homeKioskDir.path,
                    baseUrl = baseUrl,
                    imageUrl = ApiStaticEndpoints.HOME_IMAGES_URL,
                    fileNames = kioskMedia.first.filter { it.isNotBlank() })
            }
        }
        if (kioskMedia.second.filter { it.isNotBlank() }.isNotEmpty()) {
            launch {
                val bannerKioskDir = File(app.filesDir.path + DirectoryConstants.BANNER_KIOSK_MEDIA)
                if (!bannerKioskDir.exists()) {
                    bannerKioskDir.mkdirs()
                }
                val baseUrl = "http://${prefs.getPhpURL()}:${prefs.getPhpPort()}/${prefs.getSystemName()}/"
                repository.prepareDownloadFile(
                    localDir = bannerKioskDir.path,
                    baseUrl = baseUrl,
                    imageUrl = ApiStaticEndpoints.HOME_BANNER_MULTIMEDIA_URL,
                    fileNames = kioskMedia.second.filter { it.isNotBlank() })
            }
        }
    }

    private suspend fun syncKioskUsers() {
       val response = repository.syncUsers()
        _uiEvents.emit(KioskEvents.ShowMessage(
            response.second,
            response.first == ApiConstants.ERROR_MESSAGE)
        )
    }

    private suspend fun syncKioskLines() {
        val response = repository.syncLines()
        _uiEvents.emit(KioskEvents.ShowMessage(
            response.second,
            response.first == ApiConstants.ERROR_MESSAGE
        ))
    }

    private suspend fun syncKioskProducts() {
        val response = repository.syncProducts()
        _uiEvents.emit(KioskEvents.ShowMessage(
            response.second,
            response.first == ApiConstants.ERROR_MESSAGE
        ))
    }

    private suspend fun syncKioskSubProducts() {
        val response = repository.syncSubProducts()
        _uiEvents.emit(KioskEvents.ShowMessage(
            response.second,

            response.first == ApiConstants.ERROR_MESSAGE
        ))
    }

    private suspend fun syncKioskGroups() {
        val response = repository.syncKioskGroups()
        _uiEvents.emit(KioskEvents.ShowMessage(
            response.second,
            response.first == ApiConstants.ERROR_MESSAGE))

    }

    private suspend fun syncKioskOptions() {
        val response = repository.syncKioskOptions()
        _uiEvents.emit(KioskEvents.ShowMessage(
            response.second,
            response.first == ApiConstants.ERROR_MESSAGE
            ))
    }

    private suspend fun syncKioskMedia(): Pair<List<String>, List<String>> {
        val response = repository.syncKioskMedia()
        _uiEvents.emit(KioskEvents.ShowMessage(
            response.second,
            response.first == ApiConstants.ERROR_MESSAGE
        ))
        return response.third
    }

}