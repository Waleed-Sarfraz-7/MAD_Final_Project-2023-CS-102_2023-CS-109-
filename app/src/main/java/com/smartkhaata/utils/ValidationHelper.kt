package com.smartkhaata.utils

import com.smartkhaata.room.entities.PendingApprovalEntity
import com.smartkhaata.room.entities.ProductEntity
import com.smartkhaata.room.entities.CustomerEntity
import com.smartkhaata.room.entities.SupplierEntity
import com.smartkhaata.room.relations.CustomerWithBalance
import com.smartkhaata.room.relations.SupplierWithBalance
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

object ValidationHelper {

    fun isValidName(name: String): Boolean {
        return name.trim().length >= 3
    }

    fun isValidAddress(address: String): Boolean {
        return address.trim().length >= 5
    }

    fun isValidPhone(phone: String): Boolean {
        return phone.replace(" ", "").matches(Regex("^\\+?\\d{10,13}$"))
    }

    /**
     * Normalizes phone numbers by taking the last 10 digits.
     * Treats +923250340295 and 03250340295 as the same (3250340295).
     */
    fun normalizePhone(phone: String): String {
        val digitsOnly = phone.replace(Regex("[^0-9]"), "")
        return if (digitsOnly.length >= 10) {
            digitsOnly.takeLast(10)
        } else {
            digitsOnly
        }
    }

    fun isPhoneDuplicate(phone: String, existingList: List<Any>, excludeId: String = ""): Boolean {
        val normPhone = normalizePhone(phone)
        return existingList.any { item ->
            val existingPhone = when (item) {
                is CustomerEntity -> item.phone
                is SupplierEntity -> item.phone
                is SupplierWithBalance -> item.phone
                is CustomerWithBalance -> item.phone
                else -> null
            }
            if (existingPhone == null) return@any false
            
            val id = when (item) {
                is CustomerEntity -> item.id
                is SupplierEntity -> item.id
                is SupplierWithBalance -> item.id
                is CustomerWithBalance -> item.id
                else -> ""
            }
            
            normalizePhone(existingPhone) == normPhone && id != excludeId
        }
    }

    fun isProductNameDuplicate(name: String, existingList: List<ProductEntity>, excludeId: String = ""): Boolean {
        val normName = name.trim().lowercase()
        return existingList.any { it.name.trim().lowercase() == normName && it.id != excludeId }
    }

    fun isAlreadyPending(value: String, type: String, pendingList: List<PendingApprovalEntity>): Boolean {
        val normTarget = if (type == "product") value.trim().lowercase() else normalizePhone(value)
        val gson = Gson()
        val mapType = object : TypeToken<Map<String, Any?>>() {}.type

        return pendingList.any { approval ->
            if (approval.type != type) return@any false
            
            if (type == "product") {
                approval.itemName.trim().lowercase() == normTarget
            } else {
                val dataMap: Map<String, Any?> = gson.fromJson(approval.itemDataJson, mapType)
                val phone = dataMap["phone"] as? String ?: ""
                normalizePhone(phone) == normTarget
            }
        }
    }
}
