package mx.leolr.restoliforkiosks.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import mx.leolr.restoliforkiosks.database.entities.OptionEntity

@Dao
interface OptionDAO {
    @Insert
    suspend fun upsertAll(options: List<OptionEntity>)

    @Query("DELETE FROM options WHERE id NOT IN (:ids)")
    suspend fun deleteOrphans(ids: List<Int>)

    @Query("DELETE FROM options")
    suspend fun clear()

    @Transaction
    suspend fun syncOptionsData(options: List<OptionEntity>, ids: List<Int>) {
        if (options.isEmpty()) {
            clear()
            return
        }
        upsertAll(options)
        deleteOrphans(ids)
     }
}