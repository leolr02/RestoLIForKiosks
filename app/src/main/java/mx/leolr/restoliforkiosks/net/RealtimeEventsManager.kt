package mx.leolr.restoliforkiosks.net

import android.content.Context
import android.util.Log
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ProcessLifecycleOwner
import io.ktor.client.HttpClient
import io.ktor.client.plugins.websocket.DefaultClientWebSocketSession
import io.ktor.client.plugins.websocket.webSocket
import io.ktor.websocket.Frame
import io.ktor.websocket.readText
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.launch
import mx.leolr.restoliforkiosks.utils.AlertType
import mx.leolr.restoliforkiosks.utils.SharedPreferencesManager
import mx.leolr.restoliforkiosks.utils.SocketEvent
import mx.leolr.restoliforkiosks.utils.log
import org.json.JSONObject

private const val MAX_RECONNECTION_ATTEMPTS = 5
private const val RECONNECTION_DELAY_MS = 5_000L

class RealtimeEventsManager(
    private val applicationContext: Context,
    private val prefs: SharedPreferencesManager,
    private val ktorClient: HttpClient
) {
    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private var socketJob: Job? = null

    @Volatile
    private var activeSession: DefaultClientWebSocketSession? = null

    private val _events = MutableSharedFlow<SocketEvent>()

    val events = _events.asSharedFlow()

    private var reconnectionAttempts = 0

    init {
        ProcessLifecycleOwner.get().lifecycle.addObserver(AppLifecycleObserver())
    }

    fun connect() {
        if (socketJob?.isActive == true) return

        "Iniciando conexión de WebSocket...".log()

        socketJob = scope.launch {
            try {
                val host = prefs.getKtorURL()
                val port = prefs.getKtorPort().toInt()

                if (host.isBlank()) {
                    "Configuración de WebSocket no encontrada.".log()
                    _events.emit(SocketEvent.Error("Servidor no configurado."))
                    return@launch
                }

                ktorClient.webSocket(host = host, port = port, path = "/") {
                    "WebSocket conectado.".log()
                    activeSession = this
                    reconnectionAttempts = 0
                    _events.emit(SocketEvent.Connected)

                    for (frame in incoming) {
                        if (frame is Frame.Text) {
                            val receivedText = frame.readText()
                            "Mensaje recibido: $receivedText".log()
                            _events.emit(SocketEvent.MessageReceived(JSONObject(receivedText)))
                        }
                    }
                }
            } catch (e: Exception) {
                "Error en WebSocket al iniciarlizarse: ${e.message}".log()
                handleDisconnection()
            } finally {
                "Sesión de WebSocket finalizada.".log()
                _events.emit(SocketEvent.Disconnected)
            }
        }
    }

    private fun disconnect() {
        "Desconectando WebSocket...".log()
        socketJob?.cancel()
        socketJob = null
        activeSession = null
    }

    /**
     * Función pública para enviar mensajes.
     * Es 'suspend' para integrarse con corutinas, pero el envío en sí es rápido.
     */
    suspend fun sendMessage(data: Map<String, Any>) {
        val currentSession = activeSession

        if (currentSession == null || socketJob?.isActive != true) {
            "Intento de enviar mensaje sin una conexión activa current session: $currentSession socket job: ${socketJob?.isActive}.".log()
            _events.emit(SocketEvent.Error(
                "No se encontró una conexión activa para comunicarse con el servidor. Reintenta la conexión con el servidor",
                AlertType.SOCKET_RECONNECTION))
            return
        }
        try {
            currentSession.send(Frame.Text(JSONObject(data).toString()))
        } catch (e: Exception) {
            _events.emit(SocketEvent.Error("Ocurrió un error al enviar la " +
                    "información al servidor, causa: ${e.message}"))
            "Error al mandar un mensaje causa: ${e.message}".log()
        }

    }

    /**
     * Lógica para manejar una desconexión inesperada y reintentar.
     */
    private fun handleDisconnection() {
        scope.launch {
            if (reconnectionAttempts < MAX_RECONNECTION_ATTEMPTS) {
                reconnectionAttempts++
                "Reintento de conexión $reconnectionAttempts/$MAX_RECONNECTION_ATTEMPTS en ${RECONNECTION_DELAY_MS}ms...".log()
                delay(RECONNECTION_DELAY_MS)
                connect()
            } else {
                "Máximo de reintentos alcanzado. Se suspende la reconexión automática.".log()
                _events.emit(SocketEvent.Error(
                    "No hay conexión con el servidor, ¿Deseas reintentar la conexión?", AlertType.SOCKET_RECONNECTION))
            }
        }
    }

    private inner class AppLifecycleObserver : DefaultLifecycleObserver {
        // Se llama cuando la app pasa a primer plano.
        override fun onStart(owner: LifecycleOwner) {
            connect()
        }

        // Se llama cuando la app pasa a segundo plano.
        override fun onStop(owner: LifecycleOwner) {
            disconnect()
        }
    }
}