package mx.leolr.restoliforkiosks.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow
import mx.leolr.restoliforkiosks.database.entities.BestSellerEntity

@Dao
interface BestSellerDAO {
    @Query("SELECT * FROM best_sellers ORDER BY name")
    fun list(): Flow<List<BestSellerEntity>>

    @Query("DELETE FROM best_sellers")
    suspend fun clear()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(products: List<BestSellerEntity>)

    @Query("DELETE FROM best_sellers WHERE id NOT IN(:ids)")
    suspend fun deleteOrphans(ids: List<Int>)


    @Transaction
    suspend fun syncBestSellersData(products: List<BestSellerEntity>, ids: List<Int>) {
        if (products.isEmpty()) {
            clear()
        } else {
            upsertAll(products)
            deleteOrphans(ids)
        }
    }
}