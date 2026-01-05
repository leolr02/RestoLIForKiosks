package mx.leolr.restoliforkiosks.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow
import mx.leolr.restoliforkiosks.database.entities.MediaEntity

@Dao
interface MediaDAO {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<MediaEntity>)

    @Query("DELETE FROM kiosk_media WHERE id NOT IN (:ids)")
    suspend fun deleteOrphans(ids: List<Int>)

    @Query("DELETE FROM kiosk_media")
    suspend fun clear()

    @Transaction
    suspend fun syncMediaData(items: List<MediaEntity>, ids: List<Int>) {
        if (items.isEmpty()) {
            clear()
        }
        upsertAll(items)
        deleteOrphans(ids)
    }

    @Query("SELECT mediaPath FROM kiosk_media WHERE (dayVisible = :day OR dayVisible = :allDayVisible) AND type = :type ORDER BY id")
    fun getCurrentHomeImages(day: String, allDayVisible: String = "todos los días", type: String = "home"): Flow<List<String>>

    @Query("SELECT * FROM kiosk_media WHERE (dayVisible = :day OR dayVisible = :allDayVisible) AND type = :type ORDER BY id")
    fun getCurrentBannerMedia(day: String, allDayVisible: String = "todos los días", type: String = "banner"): Flow<List<MediaEntity>>
}