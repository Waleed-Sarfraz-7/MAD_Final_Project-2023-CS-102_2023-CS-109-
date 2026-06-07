package com.smartkhaata.models

data class Supplier(
    val id: String = "",
    val name: String = "",
    val phone: String = "",
    val address: String = "",
    var balance: Double = 0.0  // positive = we owe supplier money
)
