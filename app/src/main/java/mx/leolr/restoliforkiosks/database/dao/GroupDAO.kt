package mx.leolr.restoliforkiosks.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow
import mx.leolr.restoliforkiosks.database.entities.GroupEntity

@Dao
interface GroupDAO {

    @Query("SELECT COUNT(groupId) FROM product_group WHERE productId = :productId")
    suspend fun countProductGroups(productId: Int): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(groups: List<GroupEntity>)

    @Query("DELETE FROM product_group WHERE id NOT IN (:ids)")
    suspend fun deleteOrphans(ids: List<Int>)

    @Query("DELETE FROM product_group")
    suspend fun clear()

    @Query("SELECT * FROM product_group WHERE productId = :product ORDER BY groupId")
    fun getProductGroups(product: Int): Flow<List<GroupEntity>>

    @Transaction
    suspend fun syncGroupData(groups: List<GroupEntity>, ids: List<Int>) {
        if (groups.isEmpty()) {
            clear()
            return
        }
        upsertAll(groups)
        deleteOrphans(ids)
    }
}