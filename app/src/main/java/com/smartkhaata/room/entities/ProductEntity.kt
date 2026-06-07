// app/src/main/java/com/smartkhaata/room/entities/ProductEntity.kt
package com.smartkhaata.room.entities

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Replaces the old Product data class.
 *
 * [unit] — "pcs" or "kg". This controls how the UI displays quantity
 * and what input type to show (integer for pcs, decimal for kg).
 *
 * [stock] — stored as Double to handle fractional kg values.
 * For "pcs" items this will always be a whole number in practice.
 *
 * [pricePerUnit] — price per 1 piece OR price per 1 kg.
 *
 * [photoUri] — optional product image. content:// or file:// URI.
 * Use Coil to load: imageView.load(photoUri)
 *
 * [barcode] — kept for future barcode scanner integration.
 */
@Entity(tableName = "products")
data class ProductEntity(
    @PrimaryKey val id: String,
    val name: String,
    val pricePerUnit: Double,             // price per 1 pcs OR per 1 kg
    val stock: Double,                    // current stock (pcs count OR kg amount)
    val unit: String,                     // "pcs" or "kg"
    val photoUri: String? = null,
    val barcode: String = ""
)