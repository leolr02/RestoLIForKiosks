package mx.leolr.restoliforkiosks.database.entities

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "users")
data class UserEntity(
    @PrimaryKey val id: Int, val username: String, val password: String, val userType: String
)