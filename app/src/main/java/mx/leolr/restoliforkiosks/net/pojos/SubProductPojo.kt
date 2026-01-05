package mx.leolr.restoliforkiosks.net.pojos

import androidx.annotation.Keep
import com.google.gson.annotations.SerializedName
import mx.leolr.restoliforkiosks.database.entities.SubProductEntity

@Keep
data class SubProductResponse (
    @field:SerializedName("id") val id: Int,
    @field:SerializedName("groupId") val groupId: Int,
    @field:SerializedName("groupName") val groupName: String,
    @field:SerializedName("productId") val productId: Int,
    @field:SerializedName("productName") val productName: String,
    @field:SerializedName("additionalAmount") val additionalAmount: Double,
    @field:SerializedName("price") val price: Double,
    @field:SerializedName("order") val order: Int,
    @field:SerializedName("subGroup") val subGroup: String,
    @field:SerializedName("visibleKiosk") val visibleKiosk: String
)

fun SubProductResponse.toEntity(): SubProductEntity = SubProductEntity(
    id = this.id,
    groupId = this.groupId,
    groupName = this.groupName,
    productId = this.productId,
    productName = this.productName,
    additionalAmount = this.additionalAmount,
    price = this.price,
    order = this.order,
    subGroup = this.subGroup,
    visibleKiosk = this.visibleKiosk
)

fun List<SubProductResponse>.toEntityList(): List<SubProductEntity> = this.map { it.toEntity() }