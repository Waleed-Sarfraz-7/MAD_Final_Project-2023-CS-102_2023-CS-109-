package com.smartkhaata.room.relations

data class SupplierWithBalance(
    val id: String,
    val name: String,
    val phone: String,
    val address: String = "",
    val photoUri: String? = null,
    val balance: Double
)
