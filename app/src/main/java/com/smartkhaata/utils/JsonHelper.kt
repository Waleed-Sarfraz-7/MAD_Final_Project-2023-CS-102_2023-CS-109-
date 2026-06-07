package com.smartkhaata.utils

import java.text.SimpleDateFormat
import java.util.*

object JsonHelper {

    fun generateId(): String =
        System.currentTimeMillis().toString() + (100..999).random().toString()

    fun formatCurrency(amount: Double, symbol: String = "Rs."): String =
        "$symbol ${String.format("%,.2f", amount)}"

    fun formatDate(millis: Long): String {
        val sdf = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())
        return sdf.format(Date(millis))
    }

    fun formatDateOnly(millis: Long): String {
        val sdf = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
        return sdf.format(Date(millis))
    }
}
