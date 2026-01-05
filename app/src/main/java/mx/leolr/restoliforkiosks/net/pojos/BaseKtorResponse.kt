package mx.leolr.restoliforkiosks.net.pojos

import com.google.gson.annotations.SerializedName

data class BaseKtorResponse<T> (
    @field: SerializedName("message")
    val message: String? = null,
    @field: SerializedName("exception")
    val exception: String? = null,
    @field: SerializedName("data")
    val data: T? = null
)