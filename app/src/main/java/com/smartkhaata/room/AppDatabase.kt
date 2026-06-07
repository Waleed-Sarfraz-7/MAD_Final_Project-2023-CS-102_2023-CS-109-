// app/src/main/java/com/smartkhaata/room/AppDatabase.kt
package com.smartkhaata.room

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.smartkhaata.room.daos.*
import com.smartkhaata.room.entities.*

/**
 * Single source of truth for all local data in SmartKhaata.
 *
 * Version history:
 *   1 — initial Room migration (replaces SharedPreferences + Gson)
 *
 * To add a migration in the future:
 *   val MIGRATION_1_2 = object : Migration(1, 2) {
 *       override fun migrate(database: SupportSQLiteDatabase) {
 *           database.execSQL("ALTER TABLE products ADD COLUMN description TEXT NOT NULL DEFAULT ''")
 *       }
 *   }
 *   Then pass it to .addMigrations(MIGRATION_1_2) in getInstance().
 */
@Database(
    entities = [
        CustomerEntity::class,
        SupplierEntity::class,
        ProductEntity::class,
        SaleEntity::class,
        SaleItemEntity::class,
        LedgerEntryEntity::class,
        LedgerItemEntity::class,
        TransactionEntity::class,
        WorkerEntity::class,
        PendingApprovalEntity::class
    ],
    version = 3,
    exportSchema = true   // generates schema JSON for version tracking — commit to source control
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun customerDao(): CustomerDao
    abstract fun supplierDao(): SupplierDao
    abstract fun productDao(): ProductDao
    abstract fun saleDao(): SaleDao
    abstract fun ledgerDao(): LedgerDao
    abstract fun transactionDao(): TransactionDao
    abstract fun workerDao(): WorkerDao
    abstract fun pendingApprovalDao(): PendingApprovalDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        /**
         * Returns the singleton database instance.
         * Thread-safe via double-checked locking.
         *
         * Usage anywhere in the app:
         *   val db = AppDatabase.getInstance(context)
         *   val customers = db.customerDao().getAllCustomersOnce()
         *
         * In ViewModels, prefer injecting via the repository pattern (see ViewModels).
         */
        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "smart_khaata_db"
                )
                    .fallbackToDestructiveMigration() // safe for v1; replace with proper migrations later
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}