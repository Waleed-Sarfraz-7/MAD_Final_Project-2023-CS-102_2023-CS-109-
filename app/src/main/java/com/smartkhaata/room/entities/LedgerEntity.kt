// app/src/main/java/com/smartkhaata/room/entities/LedgerEntryEntity.kt
package com.smartkhaata.room.entities

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Replaces the old LedgerEntry data class.
 *
 * [ownerType]  — "customer" or "supplier"
 * [ownerId]    — FK reference to customers.id or suppliers.id (not enforced at DB
 *                level because ownerType makes a single FK impossible in SQLite;
 *                integrity is enforced in the DAO/ViewModel layer instead)
 * [entryType]  — "borrow" (goods taken on credit) or "payment" (money received/paid)
 * [amount]     — total amount for this entry. For item-based borrows this equals
 *                the sum of (qty × price) across all LedgerItemEntity rows.
 *                For manual-override entries it is whatever the user typed.
 * [isManualAmount] — true when the user overrode the auto-calculated total.
 *                    Stored so the UI can show a visual indicator.
 * [deadline]   — epoch millis as Long (0 = no deadline). Replaces the old
 *                String deadline field — Long is cleaner for date arithmetic.
 * [status]     — "pending" or "settled"
 */
@Entity(tableName = "ledger_entries")
data class LedgerEntryEntity(
    @PrimaryKey val id: String,
    val ownerType: String,
    val ownerId: String,
    val ownerName: String,                // snapshot
    val entryType: String,
    val amount: Double,
    val paidAmount: Double = 0.0,         // amount already paid towards this specific borrow
    val note: String = "",
    val dateMillis: Long,
    val deadline: Long = 0L,             // epoch millis; 0 = no deadline set
    val status: String = "pending",
    val isManualAmount: Boolean = false  // true if user overrode auto-calc
)

/**
 * One row per product line in a ledger borrow entry.
 * Only created for "borrow" entries — "payment" entries have no items.
 * FK → ledger_entries.id with CASCADE delete.
 *
 * Again, prices/names are SNAPSHOTTED for historical accuracy.
 */
@Entity(
    tableName = "ledger_items",
    foreignKeys = [
        ForeignKey(
            entity = LedgerEntryEntity::class,
            parentColumns = ["id"],
            childColumns = ["ledgerEntryId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("ledgerEntryId")]
)
data class LedgerItemEntity(
    @PrimaryKey val id: String,
    val ledgerEntryId: String,            // FK → ledger_entries.id
    val productId: String,                // reference only (product may be deleted later)
    val productName: String,              // snapshot
    val pricePerUnit: Double,             // snapshot
    val quantity: Double,                 // Double supports kg fractions
    val unit: String                      // "pcs" or "kg" — snapshot
)