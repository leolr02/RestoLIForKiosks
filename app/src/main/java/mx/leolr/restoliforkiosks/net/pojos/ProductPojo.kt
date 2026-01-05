package mx.leolr.restoliforkiosks.net.pojos

import androidx.annotation.Keep
import com.google.gson.annotations.SerializedName
import mx.leolr.restoliforkiosks.database.entities.BestSellerEntity
import mx.leolr.restoliforkiosks.database.entities.ProductEntity

@Keep
data class ProductResponse(
    @field: SerializedName("id") val id: Int,
    @field: SerializedName("visible") val visible: String,
    @field: SerializedName("visibleKiosk") val visibleKiosk: String,
    @field: SerializedName("productName") val name: String,
    @field: SerializedName("priceId") val priceId: Int,
    @field: SerializedName("price") val price: Double,
    @field: SerializedName("badge") val badge: String,
    @field: SerializedName("additionalAmount") val additionalAmount: Double,
    @field: SerializedName("unity") val unity: String,
    @field: SerializedName("promo") val promo: String,
    @field: SerializedName("productionCenter") val productionCenter:Int,
    @field: SerializedName("consumeCenter") val consumeCenter: Int,
    @field: SerializedName("lineId") val lineId: Int,
    @field: SerializedName("groupExclusion") val groupExclusion: String,
    @field: SerializedName("optionGroups") val optionGroups: String,
    @field: SerializedName("quantity") val quantity: String,
    @field: SerializedName("is86") val is86: String,
    @field: SerializedName("isAssemble") val isAssemble: String,
    @field: SerializedName("image") val image: String
)

fun ProductResponse.toEntity() = ProductEntity(
    id = this.id,
    visible = this.visible,
    visibleKiosk = this.visibleKiosk,
    name = this.name,
    priceId = this.priceId,
    price = this.price,
    badge = this.badge,
    additionalAmount = this.additionalAmount,
    unity = this.unity,
    promo = this.promo,
    productionCenter = this.productionCenter,
    consumeCenter = this.consumeCenter,
    lineId = this.lineId,
    groupExclusion = this.groupExclusion,
    optionGroups = this.optionGroups,
    quantity = this.quantity,
    is86 = this.is86,
    isAssemble = this.isAssemble,
    image = if (this.image.length > 23) { this.image.substring(23) } else { "" }
)


fun ProductResponse.toBestSellerEntity() = BestSellerEntity(
    id = this.id,
    visible = this.visible,
    visibleKiosk = this.visibleKiosk,
    name = this.name,
    priceId = this.priceId,
    price = this.price,
    badge = this.badge,
    additionalAmount = this.additionalAmount,
    unity = this.unity,
    promo = this.promo,
    productionCenter = this.productionCenter,
    consumeCenter = this.consumeCenter,
    lineId = this.lineId,
    groupExclusion = this.groupExclusion,
    optionGroups = this.optionGroups,
    quantity = this.quantity,
    is86 = this.is86,
    isAssemble = this.isAssemble,
    image = if (this.image.length > 23) { this.image.substring(23) } else { "" }
)


fun List<ProductResponse>.toEntityList(): List<ProductEntity> = this.map { it.toEntity() }

fun List<ProductResponse>.toBestSellersEntity(): List<BestSellerEntity> = this.map { it.toBestSellerEntity() }

fun List<ProductResponse>.toImages(): List<String> = this.filter {item ->
    item.image.isNotBlank() && item.image.length > 23
}.map { it.image.substring(23) }