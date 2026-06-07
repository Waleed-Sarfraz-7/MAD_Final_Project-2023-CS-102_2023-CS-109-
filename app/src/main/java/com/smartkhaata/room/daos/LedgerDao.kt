// app/src/main/java/com/smartkhaata/room/daos/LedgerDao.kt
package com.smartkhaata.room.daos

import androidx.room.*
import com.smartkhaata.room.entities.LedgerEntryEntity
import com.smartkhaata.room.entities.LedgerItemEntity
import com.smartkhaata.room.relations.LedgerEntryWithItems
import kotlinx.coroutines.flow.Flow

@Dao
interface LedgerDao {

    // ── Observe entries ───────────────────────────────────────────────────────

    /**
     * Live stream of all entries for a specific owner (customer or supplier),
     * newest first. Used in the ledger screen RecyclerView.
     */
    @Query("""
        SELECT * FROM ledger_entries 
        WHERE ownerType = :ownerType AND ownerId = :ownerId 
        ORDER BY dateMillis DESC
    """)
    fun getEntriesFor(ownerType: String, ownerId: String): Flow<List<LedgerEntryEntity>>

    /**
     * Same but includes the product line items for each borrow entry.
     * Use this when you need to display the full breakdown (what was borrowed).
     */
    @Transaction
    @Query("""
        SELECT * FROM ledger_entries 
        WHERE ownerType = :ownerType AND ownerId = :ownerId 
        ORDER BY dateMillis DESC
    """)
    fun getEntriesWithItemsFor(ownerType: String, ownerId: String): Flow<List<LedgerEntryWithItems>>

    /** All pending (unsettled) borrow entries — used for reminder scheduling. */
    @Query("""
        SELECT * FROM ledger_entries 
        WHERE entryType = 'borrow' AND status = 'pending' AND deadline > 0
        ORDER BY deadline ASC
    """)
    fun getPendingBorrowsWithDeadlines(): Flow<List<LedgerEntryEntity>>

    @Query("SELECT * FROM ledger_entries WHERE id = :id")
    suspend fun getEntryByIdOnce(id: String): LedgerEntryEntity?

    // ── Write entries ─────────────────────────────────────────────────────────

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEntry(entry: LedgerEntryEntity)

    @Delete
    suspend fun deleteEntry(entry: LedgerEntryEntity)

    @Query("UPDATE ledger_entries SET status = 'settled' WHERE id = :entryId")
    suspend fun markAsSettled(entryId: String)

    @Query("UPDATE ledger_entries SET paidAmount = :paidAmount, status = :status WHERE id = :entryId")
    suspend fun updatePaymentProgress(entryId: String, paidAmount: Double, status: String)

    // ── Write items ───────────────────────────────────────────────────────────

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertItems(items: List<LedgerItemEntity>)

    /** Fetch items for a given entry — used when deleting to restore stock. */
    @Query("SELECT * FROM ledger_items WHERE ledgerEntryId = :entryId")
    suspend fun getItemsForEntry(entryId: String): List<LedgerItemEntity>

    // NOTE: Deleting items directly is not needed because of CASCADE delete on the FK.
    // When deleteEntry() is called, all child ledger_items rows are auto-deleted.

    @Transaction
    @Query("SELECT * FROM ledger_entries ORDER BY dateMillis DESC")
    fun getAllEntriesWithItems(): Flow<List<LedgerEntryWithItems>>

    @Query("""
        SELECT * FROM ledger_entries 
        WHERE entryType = 'borrow' AND status = 'pending' AND deadline > 0
        ORDER BY deadline ASC
    """)
    suspend fun getPendingBorrowsWithDeadlinesList(): List<LedgerEntryEntity>

    @Query("SELECT * FROM ledger_entries ORDER BY dateMillis DESC")
    suspend fun getAllEntriesOnce(): List<LedgerEntryEntity>

    @Query("""
        SELECT COALESCE(SUM(balance), 0.0) FROM (
            SELECT COALESCE(SUM(CASE WHEN entryType = 'borrow' THEN amount ELSE 0 END), 0) -
                   COALESCE(SUM(CASE WHEN entryType = 'payment' THEN amount ELSE 0 END), 0) AS balance
            FROM ledger_entries
            WHERE ownerType = 'customer'
            GROUP BY ownerId
        ) WHERE balance > 0
    """)
    suspend fun getTotalReceivable(): Double

    @Query("""
        SELECT COALESCE(SUM(balance), 0.0) FROM (
            SELECT COALESCE(SUM(CASE WHEN entryType = 'borrow' THEN amount ELSE 0 END), 0) -
                   COALESCE(SUM(CASE WHEN entryType = 'payment' THEN amount ELSE 0 END), 0) AS balance
            FROM ledger_entries
            WHERE ownerType = 'supplier'
            GROUP BY ownerId
        ) WHERE balance > 0
    """)
    suspend fun getTotalPayable(): Double
}