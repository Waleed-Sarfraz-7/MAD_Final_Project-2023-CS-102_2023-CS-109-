// app/src/main/java/com/smartkhaata/viewmodels/LedgerViewModel.kt
package com.smartkhaata.viewmodels

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.smartkhaata.room.AppDatabase
import com.smartkhaata.room.entities.LedgerEntryEntity
import com.smartkhaata.room.entities.LedgerItemEntity
import com.smartkhaata.room.entities.TransactionEntity
import com.smartkhaata.room.relations.LedgerEntryWithItems
import com.smartkhaata.utils.JsonHelper
import com.smartkhaata.utils.NotificationHelper
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch

class LedgerViewModel(application: Application) : AndroidViewModel(application) {

    private val db            = AppDatabase.getInstance(application)
    private val ledgerDao     = db.ledgerDao()
    private val productDao    = db.productDao()
    private val transactionDao = db.transactionDao()
    private val customerDao   = db.customerDao()
    private val supplierDao   = db.supplierDao()

    // ── Observe ───────────────────────────────────────────────────────────────

    val allEntriesWithItems: Flow<List<LedgerEntryWithItems>> = ledgerDao.getAllEntriesWithItems()

    fun getEntriesWithItems(ownerType: String, ownerId: String): Flow<List<LedgerEntryWithItems>> =
        ledgerDao.getEntriesWithItemsFor(ownerType, ownerId)

    fun observeBalance(ownerType: String, ownerId: String): Flow<Double> =
        if (ownerType == "customer")
            customerDao.observeBalanceForCustomer(ownerId)
        else
            supplierDao.observeBalanceForSupplier(ownerId)

    // ── Add borrow entry (item-based) ─────────────────────────────────────────

    fun addBorrowEntry(
        ownerType: String,
        ownerId: String,
        ownerName: String,
        cartItems: List<CartItem>,
        note: String = "",
        dateMillis: Long = System.currentTimeMillis(),
        deadline: Long = 0L,
        manualAmount: Double? = null
    ) {
        viewModelScope.launch {
            val autoTotal = cartItems.sumOf { it.quantity * it.pricePerUnit }
            val finalAmount = manualAmount ?: autoTotal
            val isManual = manualAmount != null && manualAmount != autoTotal
            val entryId = JsonHelper.generateId()

            val entry = LedgerEntryEntity(
                id             = entryId,
                ownerType      = ownerType,
                ownerId        = ownerId,
                ownerName      = ownerName,
                entryType      = "borrow",
                amount         = finalAmount,
                note           = note,
                dateMillis     = dateMillis,
                deadline       = deadline,
                status         = "pending",
                isManualAmount = isManual
            )
            ledgerDao.insertEntry(entry)

            val ledgerItems = cartItems.map { item ->
                LedgerItemEntity(
                    id             = JsonHelper.generateId(),
                    ledgerEntryId  = entryId,
                    productId      = item.productId,
                    productName    = item.productName,
                    pricePerUnit   = item.pricePerUnit,
                    quantity       = item.quantity,
                    unit           = item.unit
                )
            }
            ledgerDao.insertItems(ledgerItems)

            for (item in cartItems) {
                if (ownerType == "supplier") {
                    productDao.restoreStock(item.productId, item.quantity)
                } else {
                    productDao.deductStock(item.productId, item.quantity)
                }
            }

            val desc = if (ownerType == "customer")
                "Credit to $ownerName" else "Credit from $ownerName"
            transactionDao.insertTransaction(
                TransactionEntity(
                    JsonHelper.generateId(), "${ownerType}_ledger", desc, finalAmount, dateMillis
                )
            )

            // Schedule reminders if deadline set
            if (deadline > System.currentTimeMillis()) {
                NotificationHelper.scheduleReminder(getApplication(), entry)
            }
        }
    }

    // ── Add payment entry ─────────────────────────────────────────────────────

    fun addPaymentEntry(
        ownerType: String,
        ownerId: String,
        ownerName: String,
        amount: Double,
        note: String = "",
        dateMillis: Long = System.currentTimeMillis()
    ) {
        viewModelScope.launch {
            ledgerDao.insertEntry(
                LedgerEntryEntity(
                    id        = JsonHelper.generateId(),
                    ownerType = ownerType,
                    ownerId   = ownerId,
                    ownerName = ownerName,
                    entryType = "payment",
                    amount    = amount,
                    note      = note,
                    dateMillis = dateMillis,
                    status    = "settled"
                )
            )

            val desc = if (ownerType == "customer")
                "Received from $ownerName" else "Paid to $ownerName"
            transactionDao.insertTransaction(
                TransactionEntity(
                    JsonHelper.generateId(), "${ownerType}_ledger", desc, amount, dateMillis
                )
            )
        }
    }

    fun payTowardsEntry(entry: LedgerEntryEntity, amountPaid: Double) {
        viewModelScope.launch {
            val newPaidAmount = entry.paidAmount + amountPaid
            val isFullPayment = newPaidAmount >= entry.amount
            val newStatus = if (isFullPayment) "settled" else "pending"
            
            ledgerDao.updatePaymentProgress(entry.id, newPaidAmount, newStatus)
            
            // Also record a general payment entry
            addPaymentEntry(
                ownerType = entry.ownerType,
                ownerId = entry.ownerId,
                ownerName = entry.ownerName,
                amount = amountPaid,
                note = "Partial payment for borrow on ${JsonHelper.formatDate(entry.dateMillis)}"
            )

            if (isFullPayment) {
                NotificationHelper.cancelReminder(getApplication(), entry.id)
            } else {
                // Reschedule with updated remaining amount in message
                val updatedEntry = entry.copy(paidAmount = newPaidAmount)
                NotificationHelper.scheduleReminder(getApplication(), updatedEntry)
            }
        }
    }

    // ── Delete entry ──────────────────────────────────────────────────────────

    fun deleteEntry(entry: LedgerEntryEntity) {
        viewModelScope.launch {
            if (entry.entryType == "borrow") {
                val items = ledgerDao.getItemsForEntry(entry.id)
                for (item in items) {
                    if (entry.ownerType == "supplier") {
                        productDao.deductStock(item.productId, item.quantity)
                    } else {
                        productDao.restoreStock(item.productId, item.quantity)
                    }
                }
            }

            ledgerDao.deleteEntry(entry)
            NotificationHelper.cancelReminder(getApplication(), entry.id)

            transactionDao.insertTransaction(
                TransactionEntity(
                    JsonHelper.generateId(),
                    "system",
                    "Deleted entry for ${entry.ownerName}",
                    -entry.amount,
                    System.currentTimeMillis()
                )
            )
        }
    }

    fun markEntrySettled(entryId: String) {
        viewModelScope.launch { 
            ledgerDao.markAsSettled(entryId)
            NotificationHelper.cancelReminder(getApplication(), entryId)
        }
    }

    data class CartItem(
        val productId: String,
        val productName: String,
        val pricePerUnit: Double,
        val quantity: Double,
        val unit: String
    )
}
