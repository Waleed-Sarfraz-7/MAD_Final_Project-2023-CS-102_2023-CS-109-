// app/src/main/java/com/smartkhaata/room/relations/LedgerEntryWithItems.kt
package com.smartkhaata.room.relations

import androidx.room.Embedded
import androidx.room.Relation
import com.smartkhaata.room.entities.LedgerEntryEntity
import com.smartkhaata.room.entities.LedgerItemEntity

/**
 * Used by LedgerDao.getEntriesWithItemsFor() to fetch a ledger entry
 * and all its product line items together.
 *
 * For "payment" entries, [items] will always be an empty list.
 * For "borrow" entries, [items] contains what was taken on credit.
 */
data class LedgerEntryWithItems(
    @Embedded val entry: LedgerEntryEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "ledgerEntryId"
    )
    val items: List<LedgerItemEntity>
)