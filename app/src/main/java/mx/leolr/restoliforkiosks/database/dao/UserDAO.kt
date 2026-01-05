package mx.leolr.restoliforkiosks.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import mx.leolr.restoliforkiosks.database.entities.UserEntity

@Dao
interface UserDAO {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(users: List<UserEntity>)

    @Query("DELETE FROM users WHERE id NOT IN (:ids)")
    suspend fun deleteOrphans(ids: List<Int>)

    @Query("DELETE FROM users")
    suspend fun clear()

    @Query("SELECT * FROM users WHERE password LIKE :password LIMIT 1")
    suspend fun login(password: String): UserEntity?

    @Transaction
    suspend fun syncUsersData(serverData: List<UserEntity>, remoteIds: List<Int>) {
        upsertAll(serverData)
        if (serverData.isEmpty() && remoteIds.isEmpty()) {
            clear()
        } else {
            deleteOrphans(remoteIds)
        }
    }
}