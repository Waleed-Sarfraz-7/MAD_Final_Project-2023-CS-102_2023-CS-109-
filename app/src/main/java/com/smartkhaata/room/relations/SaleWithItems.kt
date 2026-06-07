// app/src/main/java/com/smartkhaata/room/relations/SaleWithItems.kt
package com.smartkhaata.room.relations

import androidx.room.Embedded
import androidx.room.Relation
import com.smartkhaata.room.entities.SaleEntity
import com.smartkhaata.room.entities.SaleItemEntity

/**
 * Used by SaleDao.getSalesWithItems() to fetch a sale and all its line items
 * in a single query. Room handles the join automatically.
 */
data class SaleWithItems(
    @Embedded val sale: SaleEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "saleId"
    )
    val items: List<SaleItemEntity>
)