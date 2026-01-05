package mx.leolr.restoliforkiosks.database.entities

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "sub_products")
data class SubProductEntity(
    @PrimaryKey val id: Int,
    val groupId: Int,
    val groupName: String,
    val productId: Int,
    val productName: String,
    val additionalAmount: Double,
    val price: Double,
    val order: Int,
    val subGroup: String,
    val visibleKiosk: String
)