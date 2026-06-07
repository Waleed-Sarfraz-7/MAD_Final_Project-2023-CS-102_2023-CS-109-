// app/src/main/java/com/smartkhaata/viewmodels/SalesViewModel.kt
package com.smartkhaata.viewmodels

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.smartkhaata.room.AppDatabase
import com.smartkhaata.room.entities.*
import com.smartkhaata.room.relations.SaleWithItems
import com.smartkhaata.utils.JsonHelper
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch

class SalesViewModel(application: Application) : AndroidViewModel(application) {

    private val db            = AppDatabase.getInstance(application)
    private val saleDao       = db.saleDao()
    private val productDao    = db.productDao()
    private val ledgerDao     = db.ledgerDao()
    private val transactionDao = db.transactionDao()

    /** Observed by SalesFragment list. */
    val allSalesWithItems: Flow<List<SaleWithItems>> = saleDao.getAllSalesWithItems()

    val totalRevenue: Flow<Double> = saleDao.getTotalRevenue()

    // ── Place a sale ──────────────────────────────────────────────────────────

    /**
     * Records a completed sale.
     *
     * Steps (all in one coroutine):
     *   1. Insert SaleEntity header
     *   2. Insert SaleItemEntity rows
     *   3. Deduct stock for each product
     *   4. Log a TransactionEntity
     *   5. If credit sale + customerId provided → auto-create a ledger borrow entry
     *
     * [cartItems]    — what was sold
     * [paymentMethod] — "cash" or "credit"
     * [customerId]   — nullable; required if paymentMethod == "credit"
     */
    fun placeSale(
        cartItems: List<CartItem>,
        paymentMethod: String,
        customerId: String? = null,
        customerName: String = "",
        dateMillis: Long = System.currentTimeMillis()
    ) {
        viewModelScope.launch {
            val saleId = JsonHelper.generateId()
            val total  = cartItems.sumOf { it.quantity * it.pricePerUnit }

            // 1. Insert sale header
            saleDao.insertSale(
                SaleEntity(
                    id            = saleId,
                    totalAmount   = total,
                    paymentMethod = paymentMethod,
                    customerId    = customerId,
                    customerName  = customerName,
                    dateMillis    = dateMillis
                )
            )

            // 2. Insert sale line items
            saleDao.insertSaleItems(
                cartItems.map { item ->
                    SaleItemEntity(
                        id           = JsonHelper.generateId(),
                        saleId       = saleId,
                        productId    = item.productId,
                        productName  = item.productName,
                        pricePerUnit = item.pricePerUnit,
                        quantity     = item.quantity,
                        unit         = item.unit
                    )
                }
            )

            // 3. Deduct stock for every item sold
            for (item in cartItems) {
                productDao.deductStock(item.productId, item.quantity)
            }

            // 4. Log transaction
            transactionDao.insertTransaction(
                TransactionEntity(
                    id          = JsonHelper.generateId(),
                    type        = "sale",
                    description = "Sale #${saleId.takeLast(4)} ($paymentMethod)",
                    amount      = total,
                    dateMillis  = dateMillis
                )
            )

            // 5. Credit sale → auto-create a ledger borrow entry for the customer
            if (paymentMethod == "credit" && !customerId.isNullOrEmpty()) {
                val entryId = JsonHelper.generateId()

                ledgerDao.insertEntry(
                    LedgerEntryEntity(
                        id        = entryId,
                        ownerType = "customer",
                        ownerId   = customerId,
                        ownerName = customerName,
                        entryType = "borrow",
                        amount    = total,
                        note      = "Auto-billed from Sale #${saleId.takeLast(4)}",
                        dateMillis = dateMillis
                    )
                )

                // Also insert item breakdown into ledger_items for full transparency
                ledgerDao.insertItems(
                    cartItems.map { item ->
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
                )
                // NOTE: Stock was already deducted in step 3.
                // We do NOT deduct again here — the sale already handled it.
            }
        }
    }

    // ── Cart model ────────────────────────────────────────────────────────────

    data class CartItem(
        val productId: String,
        val productName: String,
        val pricePerUnit: Double,
        val quantity: Double,
        val unit: String
    )
}