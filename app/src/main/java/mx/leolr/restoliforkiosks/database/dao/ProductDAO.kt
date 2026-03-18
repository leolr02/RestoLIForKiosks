package mx.leolr.restoliforkiosks.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow
import mx.leolr.restoliforkiosks.database.entities.ProductEntity
import mx.leolr.restoliforkiosks.utils.log

@Dao
interface ProductDAO {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(products: List<ProductEntity>)

    @Query("DELETE FROM products WHERE id NOT IN (:ids)")
    suspend fun deleteOrphans(ids: List<Int>)

    @Query("DELETE FROM products")
    suspend fun clear()

    @Transaction
    suspend fun syncProductData(products: List<ProductEntity>, ids: List<Int>) {
        if (products.isEmpty()) {
            "products is empty".log()
            clear()
            return
        }
        upsertAll(products)
        deleteOrphans(ids)
    }

    @Query("SELECT * FROM products WHERE lineId = :lineId AND visible = :visible ORDER BY name")
    fun listByLine(lineId: Int, visible: String = "A"): Flow<List<ProductEntity>>

    @Query("SELECT * FROM products WHERE visible = :visible ORDER BY name")
    fun listAll(visible: String = "A"): Flow<List<ProductEntity>>
}