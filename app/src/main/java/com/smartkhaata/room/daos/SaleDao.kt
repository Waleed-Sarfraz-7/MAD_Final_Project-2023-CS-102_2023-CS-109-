// app/src/main/java/com/smartkhaata/room/daos/SaleDao.kt
package com.smartkhaata.room.daos

import androidx.room.*
import com.smartkhaata.room.entities.SaleEntity
import com.smartkhaata.room.entities.SaleItemEntity
import com.smartkhaata.room.relations.SaleWithItems
import kotlinx.coroutines.flow.Flow

@Dao
interface SaleDao {

    // ── Observe ───────────────────────────────────────────────────────────────

    /** All sales, newest first. Used in SalesFragment. */
    @Query("SELECT * FROM sales ORDER BY dateMillis DESC")
    fun getAllSales(): Flow<List<SaleEntity>>

    @Query("SELECT * FROM sales ORDER BY dateMillis DESC")
    suspend fun getAllSalesOnce(): List<SaleEntity>

    @Query("SELECT * FROM sale_items")
    suspend fun getAllSaleItemsOnce(): List<SaleItemEntity>

    /** All sales with their line items — used for detailed sale cards. */
    @Transaction
    @Query("SELECT * FROM sales ORDER BY dateMillis DESC")
    fun getAllSalesWithItems(): Flow<List<SaleWithItems>>

    /** Sales for a specific customer — used in CustomerLedgerActivity. */
    @Transaction
    @Query("SELECT * FROM sales WHERE customerId = :customerId ORDER BY dateMillis DESC")
    fun getSalesForCustomer(customerId: String): Flow<List<SaleWithItems>>

    // ── Aggregates for dashboard / reports ───────────────────────────────────

    /** Total revenue across all sales. */
    @Query("SELECT COALESCE(SUM(totalAmount), 0) FROM sales")
    fun getTotalRevenue(): Flow<Double>

    /** Total revenue in a date range (for report charts). */
    @Query("SELECT COALESCE(SUM(totalAmount), 0) FROM sales WHERE dateMillis BETWEEN :from AND :to")
    suspend fun getRevenueInRange(from: Long, to: Long): Double

    /** Daily revenue grouped by date — used in MPAndroidChart bar chart. */
    @Query("""
        SELECT strftime('%Y-%m-%d', dateMillis / 1000, 'unixepoch') AS day,
               SUM(totalAmount) AS total
        FROM sales
        WHERE dateMillis BETWEEN :from AND :to
        GROUP BY day
        ORDER BY day ASC
    """)
    suspend fun getDailyRevenue(from: Long, to: Long): List<DailyRevenue>

    // ── Write ─────────────────────────────────────────────────────────────────

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSale(sale: SaleEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSaleItems(items: List<SaleItemEntity>)

    @Query("SELECT * FROM sales WHERE dateMillis BETWEEN :from AND :to")
    suspend fun getSalesInRangeOnce(from: Long, to: Long): List<SaleEntity>

    // ── Helper data class for the daily revenue query ─────────────────────────

    data class DailyRevenue(
        val day: String,     // "2025-06-01"
        val total: Double
    )
}