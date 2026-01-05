package mx.leolr.restoliforkiosks.repositories

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import mx.leolr.restoliforkiosks.database.dao.BestSellerDAO
import mx.leolr.restoliforkiosks.database.dao.GroupDAO
import mx.leolr.restoliforkiosks.database.dao.LineDAO
import mx.leolr.restoliforkiosks.database.dao.MediaDAO
import mx.leolr.restoliforkiosks.database.dao.ProductDAO
import mx.leolr.restoliforkiosks.database.dao.SubProductDAO
import mx.leolr.restoliforkiosks.database.entities.LineEntity
import mx.leolr.restoliforkiosks.database.entities.ProductEntity
import mx.leolr.restoliforkiosks.net.Endpoints
import mx.leolr.restoliforkiosks.net.NetworkProvider
import mx.leolr.restoliforkiosks.utils.ProductUI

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

    suspend fun hasGroups(productId: Int): Boolean {
        return groupDAO.countProductGroups(productId) > 0
    }

}