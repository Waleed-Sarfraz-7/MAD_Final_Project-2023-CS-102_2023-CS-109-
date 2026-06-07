package com.smartkhaata.room.entities

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "workers")
data class WorkerEntity(
    @PrimaryKey val id: String,
    val name: String,
    val username: String,
    val email: String? = null,
    val password: String,
    val ownerUid: String,
    val addedDateMillis: Long
)
