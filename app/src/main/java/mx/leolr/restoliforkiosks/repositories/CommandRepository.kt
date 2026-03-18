package mx.leolr.restoliforkiosks.repositories

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import mx.leolr.restoliforkiosks.constants.ApiConstants
import mx.leolr.restoliforkiosks.database.dao.BestSellerDAO
import mx.leolr.restoliforkiosks.database.dao.GroupDAO
import mx.leolr.restoliforkiosks.database.dao.LineDAO
import mx.leolr.restoliforkiosks.database.dao.MediaDAO
import mx.leolr.restoliforkiosks.database.dao.ProductDAO
import mx.leolr.restoliforkiosks.database.entities.LineEntity
import mx.leolr.restoliforkiosks.database.entities.ProductEntity
import mx.leolr.restoliforkiosks.net.NetworkProvider
import mx.leolr.restoliforkiosks.utils.SelectedProductUI
import mx.leolr.restoliforkiosks.utils.ServiceType
import mx.leolr.restoliforkiosks.utils.UserData
import mx.leolr.restoliforkiosks.utils.log
import org.json.JSONArray
import org.json.JSONObject

class CommandRepository(
    private val network: NetworkProvider,
    private val lineDao: LineDAO,
    private val productDAO: ProductDAO,
    private val mediaDAO: MediaDAO,
    private val bestSellerDAO: BestSellerDAO,
    private val groupDAO: GroupDAO) {

    val lines: Flow<List<LineEntity>> = lineDao.list("A")

    val allProducts: Flow<List<ProductEntity>> = productDAO.listAll()

    fun getProductsByLine(lineId: Int): Flow<List<ProductEntity>> {
        if (lineId < 1) {
            return bestSellerDAO.list().map { it ->
                it.map {product ->
                    ProductEntity(
                        id = product.id,
                        visible = product.visible,
                        visibleKiosk = product.visibleKiosk,
                        name = product.name,
                        priceId = product.priceId,
                        price = product.price,
                        badge = product.badge,
                        additionalAmount = product.additionalAmount,
                        unity = product.unity,
                        promo = product.promo,
                        productionCenter = product.productionCenter,
                        consumeCenter = product.consumeCenter,
                        lineId = product.lineId,
                        groupExclusion = product.groupExclusion,
                        optionGroups = product.optionGroups,
                        quantity = product.quantity,
                        is86 = product.is86,
                        isAssemble = product.isAssemble,
                        image = product.image
                    )
                }
            }
        }
        return productDAO.listByLine(lineId)
    }

    suspend fun countProductGroups(productId: Int): Int {
        return groupDAO.countProductGroups(productId)
    }

    suspend fun sendKioskOrder(orderType: String,
                               products: List<SelectedProductUI>,
                               userData: UserData):
            Pair<String, String>
    {
        return try {
            val endpoints = network.getEndpoints(ServiceType.PHP_TYPE)
            val parseProducts = products.map {product ->
                val additionalInfo = product.additionalInfo
                val notes = additionalInfo.notes
                val subProducts = additionalInfo.subRecipes

                val subRecipes = subProducts.map {sr ->
                    mapOf(
                        "id" to sr.entity.productId,
                        "description" to sr.entity.productName,
                        "quantity" to sr.selected,
                        "total" to sr.additionalImport,
                        "group" to sr.entity.groupId,
                        "groupName" to sr.entity.groupName,
                        "subGroup" to sr.entity.subGroup,
                        "productionCenter" to -1
                    )
                }

                mapOf(
                    "id" to product.productId,
                    "unity" to product.unity,
                    "quantity" to product.quantity,
                    "price" to product.price,
                    "subtotal" to product.subTotal,
                    "productionCenter" to product.productionCenter,
                    "notes" to product.additionalInfo.notes,
                    "productDetails" to mapOf(
                        "t" to "",
                        "n" to notes,
                        "sR" to subRecipes,
                        "o" to emptyList<String>()
                    )
                )
            }
            val total = products.sumOf { it.subTotal }
            val kioskSell = mapOf(
                "accountName" to userData.name,
                "serviceType" to orderType,
                "phone" to userData.phone,
                "payWay" to userData.payWay,
                "subtotal" to total,
                "products" to parseProducts
            )
            val rawOrders = products.groupBy { it.productionCenter }
            val orders: List<Map<String, Any>> = rawOrders.map { (key, value) ->
                val products = value
                mapOf(
                    "p" to products.map { "${it.productId} R"},
                    "pC" to key.toString().toInt()
                )
            }
            val jsonSell = JSONObject(kioskSell)
            val jsonOrders = JSONArray(orders)
            "json sell in kiosk order: $jsonSell".log()
            "json orders in kiosk order: $jsonOrders".log()
            val response = endpoints?.sendOrder(
                data = "kioskOrder",
                kioskSell = jsonSell.toString(),
                orders = jsonOrders.toString())
            response?.code?.let {code ->
                when (code) {
                    ApiConstants.SUCCESS_CODE -> {
                        ApiConstants.SUCCESS_MESSAGE to response.message
                    }
                    ApiConstants.PRINTER_ERROR_CODE -> {
                        ApiConstants.ALERT_MESSAGE to response.message
                    }
                    ApiConstants.ERROR_CODE -> {
                        ApiConstants.ERROR_MESSAGE to response.message
                    }
                    else -> {
                        ApiConstants.ERROR_MESSAGE to "Ocurrió un error al registrar tu orden, el servidor respondió: ${response.message}"
                    }
                }
            } ?: run {
                ApiConstants.ERROR_MESSAGE to "No se pudo encontrar la respuesta del servidor al enviar tú orden"
            }
        } catch (e: Exception) {
            e.printStackTrace()
            "Error al generar la orden: ${e.message}".log()
            ApiConstants.ERROR_MESSAGE to (e.message ?: "")
        }
    }

}