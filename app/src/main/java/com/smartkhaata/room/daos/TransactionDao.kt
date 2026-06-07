// app/src/main/java/com/smartkhaata/room/daos/TransactionDao.kt
package com.smartkhaata.room.daos

import androidx.room.*
import com.smartkhaata.room.entities.TransactionEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface TransactionDao {

    /** All transactions, newest first. Used in TransactionFragment. */
    @Query("SELECT * FROM transactions ORDER BY dateMillis DESC")
    fun getAllTransactions(): Flow<List<TransactionEntity>>

    /** Transactions for a date range — for filtered views / reports. */
    @Query("""
        SELECT * FROM transactions 
        WHERE dateMillis BETWEEN :from AND :to 
        ORDER BY dateMillis DESC
    """)
    suspend fun getTransactionsInRange(from: Long, to: Long): List<TransactionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTransaction(transaction: TransactionEntity)

    /** Clear all — only called from SettingsFragment when user clears all data. */
    @Query("DELETE FROM transactions")
    suspend fun clearAll()
}