package mx.leolr.restoliforkiosks.net.pojos

import androidx.annotation.Keep
import com.google.gson.annotations.SerializedName
import mx.leolr.restoliforkiosks.database.entities.UserEntity

@Keep
data class UserResponse (
    @field:SerializedName("id") val id: Int,

    @field:SerializedName("username") val username: String,

    @field:SerializedName("password") val password: String,

    @field:SerializedName("userType") val userType: String
)

fun UserResponse.toEntity(): UserEntity = UserEntity(
    this.id,
    this.username,
    this.password,
    this.userType
)

fun List<UserResponse>.toEntityList(): List<UserEntity> = this.map { it.toEntity() }

fun List<UserResponse>.toListIds(): List<Int> = this.map { it.id }