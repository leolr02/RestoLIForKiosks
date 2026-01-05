package mx.leolr.restoliforkiosks.net.pojos

import androidx.annotation.Keep
import com.google.gson.annotations.SerializedName
import mx.leolr.restoliforkiosks.database.entities.LineEntity

@Keep
data class LineResponse (
    @field: SerializedName("id") val id: Int,
    @field: SerializedName("code") val code: String,
    @field: SerializedName("name") val name: String,
    @field: SerializedName("visible") val visible: String,
    @field: SerializedName("status") val status: String,
    @field: SerializedName("consumeCenter") val consumeCenter: Int,
    @field: SerializedName("consumeCenterName") val consumeCenterName: String
)

fun LineResponse.toEntity(): LineEntity  = LineEntity(
    id = this.id,
    code = this.code,
    name = this.name,
    visible = this.visible,
    status = this.status,
    consumeCenter = this.consumeCenter,
    consumeCenterName = this.consumeCenterName
)

fun List<LineResponse>.toEntityList(): List<LineEntity> = this.map {
    it.toEntity()
}