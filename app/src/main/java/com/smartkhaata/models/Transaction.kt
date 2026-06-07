package com.smartkhaata.models

data class Transaction(
    val id: String = "",
    val type: String = "",
    val referenceId: String = "",
    val referenceName: String = "",
    val amount: Double = 0.0,
    val date: String = "",
    val deadline: String = "",
    var status: String = "pending"
)
