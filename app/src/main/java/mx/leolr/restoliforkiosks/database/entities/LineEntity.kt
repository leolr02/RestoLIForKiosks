package mx.leolr.restoliforkiosks.database.entities

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "lines")
data class LineEntity (
    @PrimaryKey val id: Int,
    val code: String,
    val name: String,
    val visible: String,
    val status: String,
    val consumeCenter: Int,
    val consumeCenterName: String
)
