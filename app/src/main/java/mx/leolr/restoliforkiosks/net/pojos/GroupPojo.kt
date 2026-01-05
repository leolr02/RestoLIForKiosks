package mx.leolr.restoliforkiosks.net.pojos

import androidx.annotation.Keep
import com.google.gson.annotations.SerializedName
import mx.leolr.restoliforkiosks.database.entities.GroupEntity

@Keep
data class GroupResponse (
    @field:SerializedName("id") val id: Int,
    @field:SerializedName("product") val productId: Int,
    @field:SerializedName("group") val groupId: Int,
    @field:SerializedName("description") val groupDescription: String,
    @field:SerializedName("factor") val factor: Double,
    @field:SerializedName("max") val max: Int,
    @field:SerializedName("min") val min: Int,
    @field:SerializedName("additionalImporting") val additionalSumType: String,
    @field:SerializedName("order") val order: Int
)

fun GroupResponse.toEntity(): GroupEntity = GroupEntity(
    this.id,
    this.productId,
    this.groupId,
    this.groupDescription,
    this.factor,
    this.max,
    this.min,
    this.additionalSumType,
    this.order
)

fun List<GroupResponse>.toEntityList(): List<GroupEntity> = this.map { it.toEntity() }