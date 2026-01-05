package mx.leolr.restoliforkiosks.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL
import mx.leolr.restoliforkiosks.database.dao.BestSellerDAO
import mx.leolr.restoliforkiosks.database.dao.GroupDAO
import mx.leolr.restoliforkiosks.database.dao.SubProductDAO
import mx.leolr.restoliforkiosks.database.dao.LineDAO
import mx.leolr.restoliforkiosks.database.dao.MediaDAO
import mx.leolr.restoliforkiosks.database.dao.OptionDAO
import mx.leolr.restoliforkiosks.database.dao.ProductDAO
import mx.leolr.restoliforkiosks.database.dao.UserDAO
import mx.leolr.restoliforkiosks.database.entities.BestSellerEntity
import mx.leolr.restoliforkiosks.database.entities.GroupEntity
import mx.leolr.restoliforkiosks.database.entities.LineEntity
import mx.leolr.restoliforkiosks.database.entities.MediaEntity
import mx.leolr.restoliforkiosks.database.entities.OptionEntity
import mx.leolr.restoliforkiosks.database.entities.ProductEntity
import mx.leolr.restoliforkiosks.database.entities.SubProductEntity
import mx.leolr.restoliforkiosks.database.entities.UserEntity

@Database(
    entities = [
        UserEntity::class,
        LineEntity::class,
        ProductEntity::class,
        SubProductEntity::class,
        GroupEntity::class,
        OptionEntity::class,
        MediaEntity::class,
        BestSellerEntity::class
    ],
    version = 4,
    exportSchema = true
)
abstract class AppDatabase: RoomDatabase() {

    abstract fun userDao(): UserDAO
    abstract fun lineDao(): LineDAO
    abstract fun productDao(): ProductDAO
    abstract fun subProductDao(): SubProductDAO
    abstract fun groupDao(): GroupDAO
    abstract fun optionDao(): OptionDAO
    abstract fun mediaDao(): MediaDAO

    abstract fun bestSellerDao(): BestSellerDAO

    companion object {
        private var INSTANCE: AppDatabase? = null
        val MIGRATION_1_2: Migration = object: Migration(1, 2) {
            override fun migrate(connection: SQLiteConnection) {
                connection.execSQL("""
            CREATE TABLE sub_products_new (
                id INTEGER NOT NULL,
                groupId INTEGER NOT NULL,
                groupName TEXT NOT NULL,
                productId INTEGER NOT NULL,
                productName TEXT NOT NULL,
                additionalAmount REAL NOT NULL,
                price REAL NOT NULL,
                "order" INTEGER NOT NULL,
                subGroup TEXT NOT NULL, -- ¡Aquí subGroup es TEXT!
                visibleKiosk TEXT NOT NULL,
                PRIMARY KEY(id)
            )
        """.trimIndent())

                connection.execSQL("""
            INSERT INTO sub_products_new (id, groupId, groupName, productId, productName, additionalAmount, price, "order", subGroup, visibleKiosk)
            SELECT id, groupId, groupName, productId, productName, additionalAmount, price, "order", CAST(subGroup AS TEXT), visibleKiosk
            FROM sub_products
        """.trimIndent())
                connection.execSQL("DROP TABLE sub_products")
                connection.execSQL("ALTER TABLE sub_products_new RENAME TO sub_products")
            }
        }

        val MIGRATION_2_3: Migration = object: Migration(2, 3) {
            override fun migrate(connection: SQLiteConnection) {
                connection.execSQL("""
                    ALTER TABLE products ADD COLUMN image TEXT NOT NULL DEFAULT ''
                """.trimIndent())
            }
        }

        val MIGRATION_3_4: Migration = object: Migration(3, 4) {
            override fun migrate(connection: SQLiteConnection) {
                connection.execSQL("""
                    CREATE TABLE `best_sellers` (
                        `id` INTEGER NOT NULL, 
                        `visible` TEXT NOT NULL, 
                        `visibleKiosk` TEXT NOT NULL, 
                        `name` TEXT NOT NULL, 
                        `priceId` INTEGER NOT NULL, 
                        `price` REAL NOT NULL, 
                        `badge` TEXT NOT NULL, 
                        `additionalAmount` REAL NOT NULL, 
                        `unity` TEXT NOT NULL, 
                        `promo` TEXT NOT NULL, 
                        `productionCenter` INTEGER NOT NULL, 
                        `consumeCenter` INTEGER NOT NULL, 
                        `lineId` INTEGER NOT NULL, 
                        `groupExclusion` TEXT NOT NULL, 
                        `optionGroups` TEXT NOT NULL, 
                        `quantity` TEXT NOT NULL, 
                        `is86` TEXT NOT NULL, 
                        `isAssemble` TEXT NOT NULL, 
                        `image` TEXT NOT NULL, 
                        PRIMARY KEY(`id`)
                    ) 
                """.trimIndent())
            }
        }

        fun getDatabase(ctx: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    ctx.applicationContext,
                    AppDatabase::class.java,
                    "restoli_kiosk")
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)
                    .build()
                INSTANCE = instance
                INSTANCE!!
            }

        }
    }

}