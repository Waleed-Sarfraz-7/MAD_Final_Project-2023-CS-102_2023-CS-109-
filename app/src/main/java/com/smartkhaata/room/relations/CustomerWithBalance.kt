package com.smartkhaata.room.relations

data class CustomerWithBalance(
    val id: String,
    val name: String,
    val phone: String,
    val address: String = "",
    val photoUri: String? = null,
    val balance: Double
)
