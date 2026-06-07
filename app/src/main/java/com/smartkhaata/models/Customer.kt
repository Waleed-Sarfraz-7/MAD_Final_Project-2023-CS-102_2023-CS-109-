package com.smartkhaata.models

data class Customer(
    val id: String = "",
    val name: String = "",
    val phone: String = "",
    val address: String = "",
    var balance: Double = 0.0  // positive = customer owes us money
)
