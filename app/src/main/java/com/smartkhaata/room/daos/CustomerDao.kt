// app/src/main/java/com/smartkhaata/room/daos/CustomerDao.kt
package com.smartkhaata.room.daos

import androidx.room.*
import com.smartkhaata.room.entities.CustomerEntity
import com.smartkhaata.room.relations.CustomerWithBalance
import kotlinx.coroutines.flow.Flow

@Dao
interface CustomerDao {

    // ── Observe ──────────────────────────────────────────────────────────────

    /** Live stream of all customers, alphabetically sorted. */
    @Query("SELECT * FROM customers ORDER BY name ASC")
    fun getAllCustomers(): Flow<List<CustomerEntity>>

    /** Live stream of a single customer (for the ledger screen header). */
    @Query("SELECT * FROM customers WHERE id = :id")
    fun getCustomerById(id: String): Flow<CustomerEntity?>

    // ── One-shot reads (for ViewModels that need suspend, not Flow) ───────────

    @Query("SELECT * FROM customers WHERE id = :id")
    suspend fun getCustomerByIdOnce(id: String): CustomerEntity?

    @Query("SELECT * FROM customers ORDER BY name ASC")
    suspend fun getAllCustomersOnce(): List<CustomerEntity>

    // ── Write ─────────────────────────────────────────────────────────────────

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCustomer(customer: CustomerEntity)

    @Update
    suspend fun updateCustomer(customer: CustomerEntity)

    @Delete
    suspend fun deleteCustomer(customer: CustomerEntity)

    // ── Computed balance ──────────────────────────────────────────────────────

    /**
     * Returns the outstanding balance for a customer.
     * balance = SUM(borrow entries) - SUM(payment entries), clamped to 0.
     *
     * This replaces the old recalculateBalances() approach entirely.
     * Room recomputes this on demand — no stale cached values possible.
     */
    @Query("""
        SELECT MAX(
            COALESCE(SUM(CASE WHEN entryType = 'borrow'  THEN amount ELSE 0 END), 0) -
            COALESCE(SUM(CASE WHEN entryType = 'payment' THEN amount ELSE 0 END), 0),
        0)
        FROM ledger_entries
        WHERE ownerType = 'customer' AND ownerId = :customerId
    """)
    suspend fun getBalanceForCustomer(customerId: String): Double

    /**
     * Live-streaming version — use this to keep the balance card updated
     * in real-time on the ledger screen without manual refresh.
     */
    @Query("""
        SELECT MAX(
            COALESCE(SUM(CASE WHEN entryType = 'borrow'  THEN amount ELSE 0 END), 0) -
            COALESCE(SUM(CASE WHEN entryType = 'payment' THEN amount ELSE 0 END), 0),
        0)
        FROM ledger_entries
        WHERE ownerType = 'customer' AND ownerId = :customerId
    """)
    fun observeBalanceForCustomer(customerId: String): Flow<Double>

    @Query("""
        SELECT 
            c.id, 
            c.name, 
            c.phone, 
            c.address, 
            c.photoUri,
            MAX(
                TOTAL(CASE WHEN e.entryType = 'borrow' THEN e.amount ELSE 0 END) -
                TOTAL(CASE WHEN e.entryType = 'payment' THEN e.amount ELSE 0 END),
                0.0
            ) AS balance
        FROM customers c
        LEFT JOIN ledger_entries e ON e.ownerType = 'customer' AND e.ownerId = c.id
        GROUP BY c.id
        ORDER BY c.name ASC
    """)
    fun getAllCustomersWithBalance(): Flow<List<CustomerWithBalance>>

    @Query("""
        SELECT 
            c.id, 
            c.name, 
            c.phone, 
            c.address, 
            c.photoUri,
            MAX(
                TOTAL(CASE WHEN e.entryType = 'borrow' THEN e.amount ELSE 0 END) -
                TOTAL(CASE WHEN e.entryType = 'payment' THEN e.amount ELSE 0 END),
                0.0
            ) AS balance
        FROM customers c
        LEFT JOIN ledger_entries e ON e.ownerType = 'customer' AND e.ownerId = c.id
        GROUP BY c.id
        ORDER BY c.name ASC
    """)
    suspend fun getAllCustomersWithBalanceOnce(): List<CustomerWithBalance>
}