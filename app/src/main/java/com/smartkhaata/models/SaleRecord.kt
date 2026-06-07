package com.smartkhaata.models

/**
 * A daily cash sale entry — not linked to any customer credit.
 * Used for the Sales fragment (daily sales log).
 */
data class SaleRecord(
    val id: String = "",
    val itemName: String = "",
    val quantity: Double = 0.0,
    val unitPrice: Double = 0.0,
    val totalAmount: Double = 0.0,
    val note: String = "",
    val dateMillis: Long = 0L
)
