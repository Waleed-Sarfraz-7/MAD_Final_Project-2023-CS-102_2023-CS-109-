// app/src/main/java/com/smartkhaata/room/daos/ProductDao.kt
package com.smartkhaata.room.daos

import androidx.room.*
import com.smartkhaata.room.entities.ProductEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ProductDao {

    // ── Observe ───────────────────────────────────────────────────────────────

    /** All products, alphabetically. Used in ProductFragment list. */
    @Query("SELECT * FROM products ORDER BY name ASC")
    fun getAllProducts(): Flow<List<ProductEntity>>

    /** Products that are in stock — used in the item picker dialogs. */
    @Query("SELECT * FROM products WHERE stock > 0 ORDER BY name ASC")
    fun getInStockProducts(): Flow<List<ProductEntity>>

    /** One-shot version for item picker in dialogs (suspend, not Flow). */
    @Query("SELECT * FROM products WHERE stock > 0 ORDER BY name ASC")
    suspend fun getInStockProductsOnce(): List<ProductEntity>

    @Query("SELECT * FROM products WHERE id = :id")
    suspend fun getProductByIdOnce(id: String): ProductEntity?

    // ── Write ─────────────────────────────────────────────────────────────────

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProduct(product: ProductEntity)

    @Update
    suspend fun updateProduct(product: ProductEntity)

    @Delete
    suspend fun deleteProduct(product: ProductEntity)

    // ── Inventory operations ──────────────────────────────────────────────────

    /**
     * Deducts [quantity] from a product's stock.
     * Stock is allowed to go below 0 (we show a warning in the UI but don't block).
     * Used when a sale or ledger borrow is created.
     */
    @Query("UPDATE products SET stock = stock - :quantity WHERE id = :productId")
    suspend fun deductStock(productId: String, quantity: Double)

    /**
     * Restores [quantity] to a product's stock.
     * Used when a ledger borrow entry is deleted (reversal).
     */
    @Query("UPDATE products SET stock = stock + :quantity WHERE id = :productId")
    suspend fun restoreStock(productId: String, quantity: Double)

    /** Products with stock at or below a threshold — for low-stock alerts. */
    @Query("SELECT * FROM products WHERE stock <= :threshold ORDER BY stock ASC")
    fun getLowStockProducts(threshold: Double = 5.0): Flow<List<ProductEntity>>

    @Query("SELECT * FROM products ORDER BY name ASC")
    suspend fun getAllProductsOnce(): List<ProductEntity>
}