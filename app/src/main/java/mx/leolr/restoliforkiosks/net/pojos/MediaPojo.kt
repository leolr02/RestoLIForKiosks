package mx.leolr.restoliforkiosks.net.pojos

import androidx.annotation.Keep
import com.google.gson.annotations.SerializedName
import mx.leolr.restoliforkiosks.database.entities.MediaEntity

@Keep
data class MediaResponse(
    @field:SerializedName("id") val id: Int,
    @field:SerializedName("mediaPath") val mediaPath: String,
    @field:SerializedName("dayVisible") val dayVisible: String,
    @field:SerializedName("type") val type: String
)

fun MediaResponse.toEntity(): MediaEntity = MediaEntity(
    id = this.id,
    mediaPath = try { this.mediaPath.split("/").last() } catch (_: Exception) { "" },
    dayVisible = this.dayVisible.lowercase(),
    type = this.type
)

fun List<MediaResponse>.toEntityList(): List<MediaEntity> = this.map { it.toEntity() }

fun List<MediaResponse>.homeBannerImagesUrl(): List<String>  =
    this.filter { it.type == "home" }.map { it.mediaPath }

fun List<MediaResponse>.bannerMediaUrl(): List<String> =
    this.filter { it.type == "banner" }.map { it.mediaPath }