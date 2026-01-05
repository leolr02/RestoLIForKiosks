package mx.leolr.restoliforkiosks.database.entities

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "kiosk_media")
data class MediaEntity(
    @PrimaryKey val id: Int,
    val mediaPath: String,
    val dayVisible: String,
    val type: String
)
