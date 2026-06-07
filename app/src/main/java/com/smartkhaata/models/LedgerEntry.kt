package com.smartkhaata.models

/**
 * Represents a single entry in a customer or supplier account book (khata).
 *
 * entryType:
 *   "borrow"   – customer took goods on credit  → increases customer balance (they owe more)
 *   "payment"  – customer paid money (full/partial) → decreases customer balance
 *   "sale"     – cash sale (no credit involved, just daily sales log)
 *   "purchase" – supplier supplied goods on credit → increases supplier balance (we owe more)
 *   "pay_supplier" – we paid supplier (full/partial) → decreases supplier balance
 *
 * ownerType: "customer" or "supplier"
 * ownerId:   id of the Customer or Supplier this entry belongs to
 * amount:    always positive; entryType determines direction
 * deadline:  millis string, only for "borrow"/"purchase" entries; triggers notification
 * note:      optional description (e.g. "Rice 5kg, Sugar 2kg")
 */
data class LedgerEntry(
    val id: String = "",
    val ownerType: String = "",       // "customer" | "supplier"
    val ownerId: String = "",
    val ownerName: String = "",
    val entryType: String = "",       // "borrow" | "payment" | "sale" | "purchase" | "pay_supplier"
    val amount: Double = 0.0,
    val note: String = "",
    val dateMillis: Long = 0L,
    val deadline: String = "",        // millis as string, empty if none
    val status: String = "pending"    // "pending" | "settled" — only relevant for borrow/purchase
)
