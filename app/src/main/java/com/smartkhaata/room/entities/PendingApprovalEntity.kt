package com.smartkhaata.room.entities

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "pending_approvals")
data class PendingApprovalEntity(
    @PrimaryKey val id: String,
    val type: String,               // "product", "customer", "supplier"
    val itemName: String,           // Name to display in approvals list
    val description: String,        // Details summary to display in UI
    val itemDataJson: String,       // JSON payload of the details
    val requestedByWorkerId: String,
    val requestedByWorkerName: String,
    val requestDateMillis: Long,
    val status: String = "pending"  // "pending", "approved", "rejected"
)
