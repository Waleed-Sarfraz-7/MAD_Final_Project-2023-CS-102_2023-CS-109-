// app/src/main/java/com/smartkhaata/room/entities/TransactionEntity.kt
package com.smartkhaata.room.entities

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Replaces the old Transaction data class.
 * This is an append-only audit log — records are never updated or deleted.
 *
 * [type] — "sale", "customer_ledger", "supplier_ledger", "system"
 */
@Entity(tableName = "transactions")
data class TransactionEntity(
    @PrimaryKey val id: String,
    val type: String,
    val description: String,
    val amount: Double,
    val dateMillis: Long
)