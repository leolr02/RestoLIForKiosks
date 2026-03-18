package mx.leolr.restoliforkiosks.net

import com.google.gson.GsonBuilder
import com.google.gson.Strictness
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.logging.DEFAULT
import io.ktor.client.plugins.logging.LogLevel
import io.ktor.client.plugins.logging.Logger
import io.ktor.client.plugins.logging.Logging
import io.ktor.client.plugins.websocket.WebSockets
import mx.leolr.restoliforkiosks.utils.ServiceType
import mx.leolr.restoliforkiosks.utils.SharedPreferencesManager
import okhttp3.ConnectionPool
import okhttp3.Dispatcher
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

class NetworkProvider(private val prefs: SharedPreferencesManager) {
    private var attempts = 0
    @Volatile
    private var ktorRetrofit: Retrofit? = null
    @Volatile
    private var phpRetrofit: Retrofit? = null
    @Volatile
    private var hostingRetrofit: Retrofit? = null


    private var ktorEndpoints: Endpoints? = null
    private var phpEndpoints: Endpoints? = null
   // private var hostingEndpoints: Endpoints? = null


    val okHttpClient: OkHttpClient by lazy {
        val loggingInterceptor = HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BODY
        }

        OkHttpClient.Builder()
            .dispatcher(Dispatcher().apply {
                maxRequests = 5000
                maxRequestsPerHost = 1000
            })
            .addInterceptor(loggingInterceptor)
            .connectionPool(getConnectionPooling())
            .connectTimeout(25, TimeUnit.SECONDS)
            .readTimeout(25, TimeUnit.SECONDS)
            .callTimeout(25, TimeUnit.SECONDS)
            .followRedirects(false)
            .retryOnConnectionFailure(true)
            .build()
    }

    fun checkKtorConfiguration():Boolean {
        val ktorWs = prefs.getKtorURL()
        return ktorWs.trim().isNotEmpty() && ktorWs.trim().length > 5
                && prefs.getPhpURL().trim().isNotEmpty()
    }

    fun checkPHPConfiguration():Boolean {
        val phpWs = prefs.getPhpURL()
        return phpWs.isNotEmpty() && phpWs.trim().length > 5
                && prefs.getPhpPort().trim().isNotEmpty()
    }

    fun getKtorConfig(): Retrofit? = ktorRetrofit ?: try {
        synchronized(this) {
            val baseUrl =
                "http://${prefs.getKtorURL()}:${prefs.getKtorPort()}/appservice/"
            attempts = 0
            ktorRetrofit = buildRetrofitConfig(baseUrl)
            ktorRetrofit
        }
    } catch (_: Exception) {
        ktorRetrofit = null
        if (attempts < 3) {
            attempts ++
            getKtorConfig()
        } else {
            attempts = 0
            null
        }
    }

    fun getPhpConfig(): Retrofit? = phpRetrofit ?: try {
        synchronized(this) {
            val baseUrl =
                "http://${prefs.getPhpURL()}:${prefs.getPhpPort()}/webservice/api/v1/"
            attempts = 0
            phpRetrofit = buildRetrofitConfig(baseUrl)
            phpRetrofit
        }
    } catch (_: Exception) {
        phpRetrofit = null
        if (attempts < 3) {
            attempts ++
            getPhpConfig()
        } else {
            attempts = 0
            null
        }
    }


    fun getHostingWebService(): Retrofit? = hostingRetrofit ?: try {
        synchronized(this) {
            val baseUrl = "https://www.madisongrill.mx/service/v1/"
            hostingRetrofit = buildRetrofitConfig(baseUrl)
            attempts = 0
            hostingRetrofit
        }
    } catch (_: Exception) {
        hostingRetrofit = null
        if (attempts < 3) {
            attempts ++
            getHostingWebService()
        } else {
            attempts = 0
            null
        }
    }

    private fun getGsonBuilder() = GsonBuilder().setStrictness(Strictness.LENIENT).create()

    private fun getConnectionPooling(): ConnectionPool =
        ConnectionPool(20, 50_000, TimeUnit.MILLISECONDS)

    private fun buildRetrofitConfig(baseUrl: String): Retrofit = Retrofit.Builder()
        .baseUrl(baseUrl)
        .addConverterFactory(GsonConverterFactory.create(getGsonBuilder()))
        .client(okHttpClient)
        .build()

    fun getEndpoints(serviceType: ServiceType): Endpoints? {
        if (serviceType == ServiceType.KTOR_TYPE) {
            if (checkKtorConfiguration()) {
                if (ktorEndpoints == null) {
                    ktorEndpoints = getKtorConfig()?.create(Endpoints::class.java)
                }
                return ktorEndpoints!!
            }
        } else if (serviceType == ServiceType.PHP_TYPE) {
            if (checkPHPConfiguration()) {
                if (phpEndpoints == null) {
                    phpEndpoints = getPhpConfig()?.create(Endpoints::class.java)
                }
                return phpEndpoints!!
            }
        }/* else if (serviceType == "hosting") {
            return NetworkProvider
                .getHostingWebService()
                ?.create(Endpoints::class.java)
        } else {
            return null
        }*/
        return null
    }

    fun invalidateConfig() {
        ktorEndpoints = null
        phpEndpoints = null
    }


    val ktorClient: HttpClient by lazy {
        HttpClient(OkHttp.create {
            preconfigured = okHttpClient
        }) {
            install(Logging) {
                logger = Logger.DEFAULT
                level = LogLevel.ALL
            }
            install(WebSockets)
        }
    }
}
