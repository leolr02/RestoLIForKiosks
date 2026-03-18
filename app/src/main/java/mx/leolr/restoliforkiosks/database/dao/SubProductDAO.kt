package mx.leolr.restoliforkiosks.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow
import mx.leolr.restoliforkiosks.database.entities.SubProductEntity

@Dao
interface SubProductDAO {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(subProducts: List<SubProductEntity>)

    @Query("DELETE FROM sub_products WHERE id NOT IN (:ids)")
    suspend fun deleteOrphans(ids: List<Int>)

    @Query("DELETE FROM sub_products")
    suspend fun clear()

    @Query("SELECT * FROM sub_products WHERE groupId = :groupId")
    fun getProductsByGroup(groupId: Int): Flow<List<SubProductEntity>>

    @Query("SELECT * FROM sub_products WHERE groupId IN (:groups) ORDER BY groupId")
    fun getSubProductsForGroups(groups: List<Int>): Flow<List<SubProductEntity>>

    @Transaction
    suspend fun syncSubProducts(subProducts: List<SubProductEntity>, ids: List<Int>) {
        if (subProducts.isEmpty()) {
            clear()
        }
        upsertAll(subProducts)
        deleteOrphans(ids)
    }
}