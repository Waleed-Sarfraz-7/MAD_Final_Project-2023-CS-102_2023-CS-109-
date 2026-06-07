// app/src/main/java/com/smartkhaata/room/entities/CustomerEntity.kt
package com.smartkhaata.room.entities

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Replaces the old Customer data class.
 *
 * NOTE: [balance] is NOT stored here — it is always derived at query time
 * by summing ledger entries. This eliminates the fragile recalculateBalances() hack.
 * Use CustomerDao.getBalanceForCustomer() wherever you need the balance.
 *
 * [photoUri] — nullable string URI. Either a content:// URI from contacts
 * or a file:// URI from a local photo pick. Never store raw contact photos
 * as blobs in the DB — URIs are cheap and performant.
 */
@Entity(tableName = "customers")
data class CustomerEntity(
    @PrimaryKey val id: String,
    val name: String,
    val phone: String,
    val address: String = "",
    val photoUri: String? = null          // optional — from contacts or manual pick
)