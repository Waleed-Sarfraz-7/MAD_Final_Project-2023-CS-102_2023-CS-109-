// app/src/main/java/com/smartkhaata/room/entities/SaleEntity.kt
package com.smartkhaata.room.entities

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Replaces the old SaleRecord data class.
 * The list of items is now in [SaleItemEntity] (separate table).
 *
 * [customerId] — nullable FK. Null for walk-in cash sales with no customer record.
 * [customerName] — snapshot of name at time of sale (in case customer is later renamed).
 */
@Entity(tableName = "sales")
data class SaleEntity(
    @PrimaryKey val id: String,
    val totalAmount: Double,
    val paymentMethod: String,            // "cash" or "credit"
    val customerId: String? = null,       // nullable — not all sales have a customer record
    val customerName: String = "",        // snapshot
    val dateMillis: Long
)

/**
 * One row per product line in a sale.
 * FK → sales.id with CASCADE delete (delete sale → delete its items).
 *
 * Prices and names are SNAPSHOTTED here intentionally:
 * if a product is later edited or deleted, old sale records stay accurate.
 */
@Entity(
    tableName = "sale_items",
    foreignKeys = [
        ForeignKey(
            entity = SaleEntity::class,
            parentColumns = ["id"],
            childColumns = ["saleId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("saleId")]
)
data class SaleItemEntity(
    @PrimaryKey val id: String,
    val saleId: String,                   // FK → sales.id
    val productId: String,                // reference only — not a hard FK (product may be deleted)
    val productName: String,              // snapshot
    val pricePerUnit: Double,             // snapshot
    val quantity: Double,                 // Double to support kg fractions
    val unit: String                      // "pcs" or "kg" — snapshot
)