package mx.leolr.restoliforkiosks.net.pojos

import androidx.annotation.Keep
import com.google.gson.annotations.SerializedName
import mx.leolr.restoliforkiosks.database.entities.OptionEntity

@Keep
data class OptionResponse(
    @field: SerializedName("id") val id: Int,
    @field: SerializedName("option") val option: String
)

fun OptionResponse.toEntity(): OptionEntity = OptionEntity(
    id = this.id,
    option = this.option
)

fun List<OptionResponse>.toEntityList(): List<OptionEntity> = this.map { it.toEntity() }