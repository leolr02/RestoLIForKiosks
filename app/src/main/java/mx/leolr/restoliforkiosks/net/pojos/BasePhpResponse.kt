package mx.leolr.restoliforkiosks.net.pojos

import com.google.gson.annotations.SerializedName

data class BasePhpResponse<T> (
    @field:SerializedName("code")
    val code:Int,
    @field:SerializedName("message")
    val message: String,
    @field:SerializedName("data")
    val data: T? = null
)