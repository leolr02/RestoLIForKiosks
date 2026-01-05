package mx.leolr.restoliforkiosks.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.CreationExtras
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.flatMap
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import mx.leolr.restoliforkiosks.KioskApplication
import mx.leolr.restoliforkiosks.constants.WorkModes
import mx.leolr.restoliforkiosks.database.entities.MediaEntity
import mx.leolr.restoliforkiosks.repositories.HomeRepository
import mx.leolr.restoliforkiosks.utils.HomeEvents
import mx.leolr.restoliforkiosks.utils.HomeUIState
import mx.leolr.restoliforkiosks.utils.SharedPreferencesManager

private const val AUTO_SCROLL_DELAY_MS = 5500L
private const val TAP_COUNT_THRESHOLD = 5 // number of taps
class HomeViewModel(private val repository: HomeRepository,
                    private val app: KioskApplication,
                    private val prefs: SharedPreferencesManager): ViewModel() {
    companion object {
        val Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>, extras: CreationExtras): T {
                val app =
                    checkNotNull(extras[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY])
                            as KioskApplication
                return HomeViewModel(repository = app.homeRepository, app = app, prefs = app.prefs) as T
            }
        }
    }

    private val _uiState = MutableStateFlow(HomeUIState())
    val uiState: StateFlow<HomeUIState> = _uiState.asStateFlow()

    private val _uiEvents = MutableSharedFlow<HomeEvents>()
    val uiEvents: SharedFlow<HomeEvents> = _uiEvents.asSharedFlow()

    private var autoScrollJob: Job? = null


    fun getImages(): StateFlow<List<String>> {
        return repository.getHomeImages()
            .distinctUntilChanged()
            .onEach {items ->
                _uiState.value = _uiState.value.copy(
                    imageSize = items.size
                )
                if (items.isNotEmpty()) {
                    startAutoScroll()
                } else {
                    stopAutoScroll()
                }
            }.stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5_000),
                initialValue = emptyList()
            )
    }

    val currentPosition: StateFlow<Int> = _uiState
        .map { state ->  state.currentPosition }
        .distinctUntilChanged()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = 0
        )

    val imageSizes: Flow<Int> = uiState.map { it.imageSize }.distinctUntilChanged()

    fun startAutoScroll() {
        autoScrollJob?.cancel()
        val totalImages = _uiState.value.imageSize
        if (totalImages <= 1) return

        autoScrollJob =  viewModelScope.launch {
            while (true) {
                delay(AUTO_SCROLL_DELAY_MS)
                val currentPosition = _uiState.value.currentPosition
                val nextPosition = (currentPosition + 1) % totalImages
                _uiState.value = _uiState.value.copy(currentPosition = nextPosition)
            }
        }
    }

    fun stopAutoScroll() = viewModelScope.launch {
        autoScrollJob?.cancel()
    }

    fun updateCurrentPosition(position: Int) = viewModelScope.launch {
        _uiState.value = _uiState.value.copy(currentPosition = position)
    }

    fun checkConfig() = viewModelScope.launch {
        if (prefs.getWorkMode() == WorkModes.FIRST_SELECT_MODE || prefs.getWorkMode().isBlank()) {
            _uiEvents.emit(HomeEvents.NavigateToWorkMode)
            return@launch
        }
        if (prefs.getWorkMode() == WorkModes.FIRST_COMMAND) {
            _uiEvents.emit(HomeEvents.NavigateToCommand)
            return@launch
        }
    }

}