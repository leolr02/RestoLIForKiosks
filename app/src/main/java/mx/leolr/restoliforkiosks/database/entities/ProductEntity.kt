package mx.leolr.restoliforkiosks.database.entities

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.google.gson.annotations.SerializedName

@Entity(tableName = "products")
data class ProductEntity(
    @PrimaryKey val id: Int,
    val visible: String,
    val visibleKiosk: String,
    val name: String,
    val priceId: Int,
    val price: Double,
    val badge: String,
    val additionalAmount: Double,
    val unity: String,
    val promo: String,
    val productionCenter:Int,
    val consumeCenter: Int,
    val lineId: Int,
    val groupExclusion: String,
    val optionGroups: String,
    val quantity: String,
    val is86: String,
    val isAssemble: String,
    val image: String
)