// app/src/main/java/com/smartkhaata/viewmodels/ProductViewModel.kt
package com.smartkhaata.viewmodels

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.smartkhaata.room.AppDatabase
import com.smartkhaata.room.entities.ProductEntity
import com.smartkhaata.utils.JsonHelper
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch

class ProductViewModel(application: Application) : AndroidViewModel(application) {

    private val db = AppDatabase.getInstance(application)
    private val productDao = db.productDao()

    /** Full product list — observed by ProductFragment. */
    val allProducts: Flow<List<ProductEntity>> = productDao.getAllProducts()

    /** Only in-stock products — used in the item picker in sale/ledger dialogs. */
    val inStockProducts: Flow<List<ProductEntity>> = productDao.getInStockProducts()

    /** Low stock alerts — observed by HomeFragment dashboard. */
    val lowStockProducts: Flow<List<ProductEntity>> = productDao.getLowStockProducts()

    // ── CRUD ──────────────────────────────────────────────────────────────────

    /**
     * Adds a new product to inventory.
     * [unit] must be either "pcs" or "kg".
     * [photoUri] is optional — pass null if user skipped photo selection.
     */
    fun addProduct(
        name: String,
        pricePerUnit: Double,
        stock: Double,
        unit: String,
        photoUri: String? = null,
        barcode: String = ""
    ) {
        viewModelScope.launch {
            productDao.insertProduct(
                ProductEntity(
                    id           = JsonHelper.generateId(),
                    name         = name,
                    pricePerUnit = pricePerUnit,
                    stock        = stock,
                    unit         = unit,
                    photoUri     = photoUri,
                    barcode      = barcode
                )
            )
        }
    }

    fun updateProduct(product: ProductEntity) {
        viewModelScope.launch { productDao.updateProduct(product) }
    }

    fun deleteProduct(product: ProductEntity) {
        viewModelScope.launch { productDao.deleteProduct(product) }
    }

    /**
     * Restock an existing product (top-up inventory).
     * Fetches the product, adds [additionalStock], saves.
     */
    fun restockProduct(productId: String, additionalStock: Double) {
        viewModelScope.launch {
            val product = productDao.getProductByIdOnce(productId) ?: return@launch
            productDao.updateProduct(product.copy(stock = product.stock + additionalStock))
        }
    }

    // ── Formatted display helpers ─────────────────────────────────────────────

    companion object {
        /** Format quantity for display, e.g. "5 pcs" or "2.5 kg" */
        fun formatQuantity(quantity: Double, unit: String): String {
            return if (unit == "kg") {
                if (quantity == quantity.toLong().toDouble())
                    "${quantity.toLong()} kg"
                else
                    "$quantity kg"
            } else {
                "${quantity.toLong()} pcs"
            }
        }

        /** Format a stock value for display in the product card. */
        fun formatStock(stock: Double, unit: String): String = formatQuantity(stock, unit)
    }
}