// app/src/main/java/com/smartkhaata/room/entities/SupplierEntity.kt
package com.smartkhaata.room.entities

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Replaces the old Supplier data class.
 * Balance is computed from ledger entries — not stored here.
 */
@Entity(tableName = "suppliers")
data class SupplierEntity(
    @PrimaryKey val id: String,
    val name: String,
    val phone: String,
    val address: String = "",
    val photoUri: String? = null
)