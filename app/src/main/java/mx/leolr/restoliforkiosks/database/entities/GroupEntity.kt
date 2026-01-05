package mx.leolr.restoliforkiosks.database.entities

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "product_group")
data class GroupEntity(
    @PrimaryKey val id: Int,
    val productId: Int,
    val groupId: Int,
    val groupDescription: String,
    val factor: Double,
    val max: Int,
    val min: Int,
    val additionalSumType: String,
    val order: Int
)
