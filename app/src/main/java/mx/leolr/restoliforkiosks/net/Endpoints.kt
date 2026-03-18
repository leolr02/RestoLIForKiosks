package mx.leolr.restoliforkiosks.net

import androidx.annotation.Keep
import mx.leolr.restoliforkiosks.constants.ApiConstants
import mx.leolr.restoliforkiosks.constants.Routes
import mx.leolr.restoliforkiosks.net.pojos.BaseKtorResponse
import mx.leolr.restoliforkiosks.net.pojos.BasePhpResponse
import mx.leolr.restoliforkiosks.net.pojos.GroupResponse
import mx.leolr.restoliforkiosks.net.pojos.SubProductResponse
import mx.leolr.restoliforkiosks.net.pojos.LineResponse
import mx.leolr.restoliforkiosks.net.pojos.MediaResponse
import mx.leolr.restoliforkiosks.net.pojos.OptionResponse
import mx.leolr.restoliforkiosks.net.pojos.ProductResponse
import mx.leolr.restoliforkiosks.net.pojos.UserResponse
import retrofit2.http.Field
import retrofit2.http.FormUrlEncoded
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path

@Keep
interface Endpoints {
    @GET(Routes.GET_USERS_ROUTE + "{all}")
    suspend fun getUsers(@Path("all") all: Int = 2): BaseKtorResponse<List<UserResponse>>

    @GET(Routes.GET_LINES_ROUTE + "{all}")
    suspend fun getLines(@Path("all") all: Int = 2): BaseKtorResponse<List<LineResponse>>

    @GET(Routes.GET_PRODUCTS_ROUTE + "{all}")
    suspend fun getProducts(@Path("all") all: Int = 2): BaseKtorResponse<List<ProductResponse>>

    @GET(Routes.GET_BEST_SELLERS_ROUTE + "{all}")
    suspend fun getBestSellers(@Path("all") all: Int = 2): BaseKtorResponse<List<ProductResponse>>

    @GET(Routes.GET_SUBPRODUCTS_ROUTE + "{all}")
    suspend fun getSubProducts(@Path("all") all: Int = 2): BaseKtorResponse<List<SubProductResponse>>

    @GET(Routes.GET_GROUPS_ROUTE + "{all}")
    suspend fun getGroups(@Path("all") all:Int = 2): BaseKtorResponse<List<GroupResponse>>

    @GET(Routes.GET_OPTIONS_ROUTE + "{all}")
    suspend fun getOptions(@Path("all") all: Int = 2): BaseKtorResponse<List<OptionResponse>>

    @GET(Routes.GET_MEDIA_KIOSK_ROUTE + "{all}")
    suspend fun getMedia(@Path("all") all: Int = 2): BaseKtorResponse<List<MediaResponse>>

    @FormUrlEncoded
    @POST(Routes.PUT_URL)
    suspend fun sendOrder(@Field("data") data: String,
                          @Field("kioskSell") kioskSell: String,
                          @Field("orders") orders: String
    ): BasePhpResponse<String>
}