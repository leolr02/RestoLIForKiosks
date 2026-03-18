package mx.leolr.restoliforkiosks.repositories

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.withContext
import mx.leolr.restoliforkiosks.constants.ApiConstants
import mx.leolr.restoliforkiosks.database.dao.BestSellerDAO
import mx.leolr.restoliforkiosks.database.dao.GroupDAO
import mx.leolr.restoliforkiosks.database.dao.SubProductDAO
import mx.leolr.restoliforkiosks.database.dao.LineDAO
import mx.leolr.restoliforkiosks.database.dao.MediaDAO
import mx.leolr.restoliforkiosks.database.dao.OptionDAO
import mx.leolr.restoliforkiosks.database.dao.ProductDAO
import mx.leolr.restoliforkiosks.database.dao.UserDAO
import mx.leolr.restoliforkiosks.debug.TAGS
import mx.leolr.restoliforkiosks.net.NetworkProvider
import mx.leolr.restoliforkiosks.net.RealtimeEventsManager
import mx.leolr.restoliforkiosks.net.pojos.bannerMediaUrl
import mx.leolr.restoliforkiosks.net.pojos.homeBannerImagesUrl
import mx.leolr.restoliforkiosks.net.pojos.toBestSellersEntity
import mx.leolr.restoliforkiosks.net.pojos.toEntityList
import mx.leolr.restoliforkiosks.net.pojos.toImages
import mx.leolr.restoliforkiosks.utils.ServiceType
import mx.leolr.restoliforkiosks.utils.log
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream

class KioskRepository(
    private val network: NetworkProvider,
    private val userDao: UserDAO,
    private val lineDao: LineDAO,
    private val productDao: ProductDAO,
    private val subProductDao: SubProductDAO,
    private val groupDao: GroupDAO,
    private val optionDao: OptionDAO,
    private val mediaDao: MediaDAO,
    private val bestSellerDAO: BestSellerDAO
)
{
    fun isAppConfigured(): Boolean {
        return network.checkPHPConfiguration() && network.checkKtorConfiguration()
    }

    suspend fun syncUsers(): Pair<String, String> {
        val endpoints = network.getEndpoints(ServiceType.KTOR_TYPE)
        if (endpoints == null) {
            return ApiConstants.ERROR_MESSAGE to "No está configurada la conexión al servidor."
        }
        try {
            val response = endpoints.getUsers(2)
            return when (response.message) {
                ApiConstants.SUCCESS_MESSAGE -> {
                    response.data?.let {data ->
                        userDao.syncUsersData(
                            data.toEntityList(),
                            data.map { it.id }
                        )
                        ApiConstants.SUCCESS_MESSAGE to "Usuarios sincronizados"
                    } ?: run {
                        ApiConstants.ERROR_MESSAGE to "No se encontraron usuarios"
                    }
                }
                ApiConstants.EMPTY_MESSAGE -> {
                    userDao.clear()
                    ApiConstants.SUCCESS_MESSAGE to "No hay usuarios registrados!"
                }
                else -> ApiConstants.ERROR_MESSAGE to "No se pudieron obtener los usuarios, no se encontró respuesta del servidor."
            }
        } catch (e: Exception) {
            Log.d("CAROUSEL_TAG", "error en usuarios ${e.message}")
            return ApiConstants.ERROR_MESSAGE to "Ocurrió un error en la red al obtener los usuarios, causa: ${e.message}"
        }
    }

    suspend fun syncLines(): Pair<String, String> {
        val endpoints = network.getEndpoints(ServiceType.KTOR_TYPE)
        if (endpoints == null) {
            return ApiConstants.ERROR_MESSAGE  to "No se encuentra configurada la conexión al servidor."
        }
        return try {
            val response = endpoints.getLines()
            when (response.message) {
                ApiConstants.SUCCESS_MESSAGE -> {
                    response.data?.let { lines ->
                        lineDao.syncLinesData(lines.toEntityList(), lines.map { it.id })
                        ApiConstants.SUCCESS_MESSAGE to "Líneas de productos actualizadas"
                    } ?: run {
                        ApiConstants.ERROR_MESSAGE to "No se encontraron líneas de productos a actualizar!"
                    }
                }
                ApiConstants.EMPTY_MESSAGE -> {
                    lineDao.clear()
                    ApiConstants.SUCCESS_MESSAGE to "No hay líneas de productos registradas"
                }
                else -> ApiConstants.ERROR_MESSAGE to
                        "No se pudieron actualizar las líneas de productos, no se encontró respuesta del servidor."
            }
        } catch (e: Exception) {
            Log.d("CAROUSEL_TAG", "error en líneas ${e.message}")
            ApiConstants.ERROR_MESSAGE to "Ocurrió un error en la red al obtener los productos, causa: ${e.message}"
        }
    }

    suspend fun syncProducts(): Pair<String, String> {
        val endpoints = network.getEndpoints(ServiceType.KTOR_TYPE)
        if (endpoints == null) {
            return ApiConstants.ERROR_MESSAGE to "No se encuentra configurada la conexión al servidor."
        }
        return try {
            val response = endpoints.getProducts()
            "response in products: $response".log()
            when (response.message) {
                ApiConstants.SUCCESS_MESSAGE -> {
                    response.data?.let {data ->
                        images = data.toImages()
                        productDao.syncProductData(data.toEntityList(), data.map { it.id })
                        ApiConstants.SUCCESS_MESSAGE to "Productos actualizados!"
                    } ?: run {
                        ApiConstants.ERROR_MESSAGE to "No se encontraron datos de productos para actualizar!"
                    }
                }
                ApiConstants.EMPTY_MESSAGE -> {
                    productDao.clear()
                    ApiConstants.SUCCESS_MESSAGE to "No hay productos registrados actualmente."
                }
                else -> ApiConstants.ERROR_MESSAGE to "No se pudieron actualizar los productos, no se encontró respuesta del servidor"
            }
        } catch (e: Exception) {
            Log.d("CAROUSEL_TAG", "error en productos ${e.message}")
            ApiConstants.ERROR_MESSAGE to "Ocurrió un problema en la red al obtener los productos, causa: ${e.message}"
        }
    }

    suspend fun syncBestSellerProducts(): Pair<String, String> {
        val endpoints = network.getEndpoints(ServiceType.KTOR_TYPE)
        if (endpoints == null) {
            return ApiConstants.ERROR_MESSAGE to "No se encuentra configurada la conexión al servidor."
        }
        return try {
            val response = endpoints.getBestSellers()
            when (response.message) {
                ApiConstants.SUCCESS_MESSAGE -> {
                    response.data?.let {data ->
                        "data in response best sellers: $data".log()
                        images = data.toImages()
                        bestSellerDAO.syncBestSellersData(
                            data.toBestSellersEntity(),
                            data.map { it.id }
                        )
                        ApiConstants.SUCCESS_MESSAGE to "Productos más vendidos actualizados!"
                    } ?: run {
                        ApiConstants.ERROR_MESSAGE to "No se encontraron datos de productos de productos más vendidos para actualizar!"
                    }
                }
                ApiConstants.EMPTY_MESSAGE -> {
                    productDao.clear()
                    ApiConstants.SUCCESS_MESSAGE to "No hay productos más vendidos registrados actualmente."
                }
                else -> ApiConstants.ERROR_MESSAGE to "No se pudieron actualizar los productos más vendidos, no se encontró respuesta del servidor"
            }
        } catch (e: Exception) {
            Log.d("CAROUSEL_TAG", "error en productos ${e.message}")
            ApiConstants.ERROR_MESSAGE to "Ocurrió un problema en la red al obtener los productos más vendidos, causa: ${e.message}"
        }
    }

    suspend fun syncSubProducts(): Pair<String, String> {
        val endpoints = network.getEndpoints(ServiceType.KTOR_TYPE)
        if (endpoints == null) {
            return ApiConstants.ERROR_MESSAGE to "No se encuentra configurada la conexión al servidor."
        }
        return try {
            val response = endpoints.getSubProducts(2)
            when (response.message) {
                ApiConstants.SUCCESS_MESSAGE -> {
                    response.data?.let {data ->
                        subProductDao.syncSubProducts(data.toEntityList(), data.map { it.id }) // Este es el id de grupo productos
                        ApiConstants.SUCCESS_MESSAGE to "Sub productos actualizados!"
                    } ?: run {
                        ApiConstants.ERROR_MESSAGE to "No se pudieron cargar los sub productos, no se encontraron datos a actualizar."
                    }
                }
                ApiConstants.EMPTY_MESSAGE -> {
                    subProductDao.clear()
                    ApiConstants.ERROR_MESSAGE to "No hay sub productos registrados"
                }
                else -> ApiConstants.ERROR_MESSAGE to "No se pudieron cargar los sub productos productos, no se encontró respuesta del servidor."
            }
        } catch (e: Exception) {
            Log.d(TAGS.CR_TAG, "error en sub productos ${e.message}")
            ApiConstants.ERROR_MESSAGE to "Ocurrió un error en la red al obtener los sub productos, causa: ${e.message}"
        }
    }

    suspend fun syncKioskGroups(): Pair<String, String> {
        val endpoint = network.getEndpoints(ServiceType.KTOR_TYPE)
        if (endpoint == null) {
            return ApiConstants.ERROR_MESSAGE to "No se pueden cargar los grupos de productos, no está configurada la conexión al servidor."
        }
        return try {
            val response = endpoint.getGroups()
            when (response.message) {
                ApiConstants.SUCCESS_MESSAGE -> {
                    response.data?.let {items ->
                        groupDao.syncGroupData(items.toEntityList(), items.map { it.id })
                        ApiConstants.SUCCESS_MESSAGE to "Grupos de productos actualizados."
                    } ?: run {
                        ApiConstants.ERROR_MESSAGE to "No se pudieron registrar los grupos de productos, no se encontraron datos."
                    }
                }
                ApiConstants.EMPTY_MESSAGE -> {
                    groupDao.clear()
                    ApiConstants.ERROR_MESSAGE to "No hay grupos de productos registrados."
                }
                else -> {
                    ApiConstants.ERROR_MESSAGE to "No se pudieron cargar los grupos de productos, no se encontró respuesta del servidor."
                }
            }
        } catch (e: Exception) {
            Log.d("CAROUSEL_TAG", "error en grupos de productos ${e.message}")
            ApiConstants.ERROR_MESSAGE to "Ocurrió un error en la red al obtener los grupos de productos, causa: ${e.message}"
        }
    }

    suspend fun syncKioskOptions(): Pair<String, String> {
        val endpoint = network.getEndpoints(ServiceType.KTOR_TYPE)
        if (endpoint == null) {
            return ApiConstants.ERROR_MESSAGE to "No se encuentra configurada la conexión al servidor."
        }
        return try {
            val response = endpoint.getOptions(2)
            when (response.message) {
                ApiConstants.SUCCESS_MESSAGE -> {
                    response.data?.let {options ->
                        optionDao.syncOptionsData(options.toEntityList(), options.map { it.id })
                        ApiConstants.SUCCESS_MESSAGE to "Grupos de opciones actualizadas!"
                    } ?: run {
                        ApiConstants.ERROR_MESSAGE to "No se pudieron sincronizar las opciones de productos, no se encontraron datos a actualizar."
                    }
                }
                ApiConstants.EMPTY_MESSAGE -> {
                    optionDao.clear()
                    ApiConstants.ERROR_MESSAGE to "No hay opciones de productos registradas!"
                }
                else -> {
                    ApiConstants.ERROR_MESSAGE to "No se pudieron obtener las opciones de productos, no se encontró respuesta del servidor."
                }
            }
        } catch (e: Exception) {
            Log.d("CAROUSEL_TAG", "error en opciones ${e.message}")
            ApiConstants.ERROR_MESSAGE to "Ocurrió un error en la red al obtener las opciones de productos, causa: ${e.message}"
        }
    }

    suspend fun syncKioskMedia(): Triple<String, String, Pair<List<String>, List<String>>> {
        val endpoint = network.getEndpoints(ServiceType.KTOR_TYPE)
        if (endpoint == null) {
            return Triple(ApiConstants.ERROR_MESSAGE, "No se encuentra configurada la conexión al servidor",
                Pair(emptyList(), emptyList()))
        }
        return try {
            val response = endpoint.getMedia()
            when (response.message) {
                ApiConstants.SUCCESS_MESSAGE -> {
                    response.data?.let {data ->
                        mediaDao.syncMediaData(data.toEntityList(), data.map { it.id })
                        val homeImages = data.homeBannerImagesUrl()
                        val bannerMedia = data.bannerMediaUrl()
                        Triple(ApiConstants.SUCCESS_MESSAGE,
                            "Archivos multimedia sincronizados!",
                            Pair(homeImages, bannerMedia))
                    } ?: run {
                        Triple(
                            ApiConstants.ERROR_MESSAGE,
                            "No se pudieron sincronizar los archivos, no se encontró información a actualizar!",
                            Pair(emptyList(), emptyList())
                        )
                    }
                }
                ApiConstants.EMPTY_MESSAGE -> {
                    mediaDao.clear()
                    Triple(
                        ApiConstants.SUCCESS_MESSAGE,
                        "No hay archivos que descargar",
                        Pair(emptyList(), emptyList())
                    )
                }
                else -> {
                    Triple(
                        ApiConstants.ERROR_MESSAGE,
                        "Ocurrió un error al intentar obtener el contenido multimedia, no se encontró respuesta del servidor",
                        Pair(emptyList(), emptyList())
                    )
                }
            }
        } catch (e: Exception) {
            Log.d("CAROUSEL_TAG", "error en archivos multimedia ${e.message}")
            Triple(
                ApiConstants.ALERT_MESSAGE,
                "Ocurrió un error en la red al obtener los archivos, causa: ${e.message}",
                Pair(emptyList(), emptyList())
            )
        }
    }

    suspend fun prepareDownloadFile (
        localDir: String,
        baseUrl: String,
        fileNames: List<String>): List<String> {
        val errors = mutableListOf<String>()

        fileNames.map { fileName ->
            CoroutineScope(Dispatchers.IO).async {
                downloadFile(
                    destinationDirectory = localDir,
                    backendUrl = baseUrl,
                    fileName = fileName
                ) ?:
                errors.add("No se pudo descargar: $fileName")
            }
        }.awaitAll()
        "=================================================================".log()
        return errors
    }

    suspend fun downloadFile (destinationDirectory: String, backendUrl: String, fileName: String): File? =
        withContext(Dispatchers.IO)
        {
            try {
                val localFileName = fileName.split("/").last()
                val request = Request.Builder().url(backendUrl + fileName).build()
                network.okHttpClient.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) return@withContext null
                    val imageFile = File(destinationDirectory, localFileName)
                    val inputStream = response.body.byteStream()
                    val extension = fileName.split(".").lastOrNull()?.lowercase()
                    extension?.let {ext ->
                        val fos = FileOutputStream(imageFile)
                        if (arrayOf("png", "jpg", "jpeg").contains(ext)) {
                            val bitmap = BitmapFactory.decodeStream(inputStream)
                            fos.use { outputStream ->
                                when (ext) {
                                    "png" -> bitmap.compress(Bitmap.CompressFormat.PNG, 80, outputStream)
                                    "jpg", "jpeg" -> bitmap.compress(
                                        Bitmap.CompressFormat.JPEG, 80, outputStream
                                    )
                                }
                            }
                        }
                        fos.flush()
                        fos.close()
                        imageFile
                    }
                }
            } catch (e: Exception) {
                Log.d("CAROUSEL_TAG", "error al descargar el archivo $fileName, causa: ${e.message}")
                null
            }
        }

    companion object {
        var images: List<String> = emptyList()
    }
}