package mx.leolr.restoliforkiosks.database.entities

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity("options")
data class OptionEntity(
    @PrimaryKey val id: Int,
    val option: String
)