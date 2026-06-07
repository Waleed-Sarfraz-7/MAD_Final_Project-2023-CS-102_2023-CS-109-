// app/src/main/java/com/smartkhaata/room/daos/SupplierDao.kt
package com.smartkhaata.room.daos

import androidx.room.*
import com.smartkhaata.room.entities.SupplierEntity
import com.smartkhaata.room.relations.SupplierWithBalance
import kotlinx.coroutines.flow.Flow

@Dao
interface SupplierDao {

    @Query("SELECT * FROM suppliers ORDER BY name ASC")
    fun getAllSuppliers(): Flow<List<SupplierEntity>>

    @Query("SELECT * FROM suppliers WHERE id = :id")
    fun getSupplierById(id: String): Flow<SupplierEntity?>

    @Query("SELECT * FROM suppliers WHERE id = :id")
    suspend fun getSupplierByIdOnce(id: String): SupplierEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSupplier(supplier: SupplierEntity)

    @Update
    suspend fun updateSupplier(supplier: SupplierEntity)

    @Delete
    suspend fun deleteSupplier(supplier: SupplierEntity)

    @Query("""
        SELECT MAX(
            COALESCE(SUM(CASE WHEN entryType = 'borrow'  THEN amount ELSE 0 END), 0) -
            COALESCE(SUM(CASE WHEN entryType = 'payment' THEN amount ELSE 0 END), 0),
        0)
        FROM ledger_entries
        WHERE ownerType = 'supplier' AND ownerId = :supplierId
    """)
    suspend fun getBalanceForSupplier(supplierId: String): Double

    @Query("""
        SELECT MAX(
            COALESCE(SUM(CASE WHEN entryType = 'borrow'  THEN amount ELSE 0 END), 0) -
            COALESCE(SUM(CASE WHEN entryType = 'payment' THEN amount ELSE 0 END), 0),
        0)
        FROM ledger_entries
        WHERE ownerType = 'supplier' AND ownerId = :supplierId
    """)
    fun observeBalanceForSupplier(supplierId: String): Flow<Double>

    @Query("""
        SELECT 
            s.id, 
            s.name, 
            s.phone, 
            s.address, 
            s.photoUri,
            MAX(
                TOTAL(CASE WHEN e.entryType = 'borrow' THEN e.amount ELSE 0 END) -
                TOTAL(CASE WHEN e.entryType = 'payment' THEN e.amount ELSE 0 END),
                0.0
            ) AS balance
        FROM suppliers s
        LEFT JOIN ledger_entries e ON e.ownerType = 'supplier' AND e.ownerId = s.id
        GROUP BY s.id
        ORDER BY s.name ASC
    """)
    fun getAllSuppliersWithBalance(): Flow<List<SupplierWithBalance>>

    @Query("SELECT * FROM suppliers ORDER BY name ASC")
    suspend fun getAllSuppliersOnce(): List<SupplierEntity>

    @Query("""
        SELECT 
            s.id, 
            s.name, 
            s.phone, 
            s.address, 
            s.photoUri,
            MAX(
                TOTAL(CASE WHEN e.entryType = 'borrow' THEN e.amount ELSE 0 END) -
                TOTAL(CASE WHEN e.entryType = 'payment' THEN e.amount ELSE 0 END),
                0.0
            ) AS balance
        FROM suppliers s
        LEFT JOIN ledger_entries e ON e.ownerType = 'supplier' AND e.ownerId = s.id
        GROUP BY s.id
        ORDER BY s.name ASC
    """)
    suspend fun getAllSuppliersWithBalanceOnce(): List<SupplierWithBalance>
}