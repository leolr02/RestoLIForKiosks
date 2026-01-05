package mx.leolr.restoliforkiosks.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow
import mx.leolr.restoliforkiosks.database.entities.LineEntity

@Dao
interface LineDAO {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(lines: List<LineEntity>)

    @Query("DELETE FROM lines WHERE id NOT IN (:ids)")
    suspend fun deleteOrphans(ids: List<Int>)

    @Query("DELETE FROM lines")
    suspend fun clear()

    @Transaction
    suspend fun syncLinesData(lines: List<LineEntity>, ids: List<Int>) {
        if (lines.isEmpty()) {
            clear()
            return
        }
        upsertAll(lines)
        deleteOrphans(ids)
    }

    @Query("SELECT * FROM lines " +
            "WHERE visible = :visible AND status = :visible " +
            "ORDER BY name")
    fun list(visible: String = "A"): Flow<List<LineEntity>>
}