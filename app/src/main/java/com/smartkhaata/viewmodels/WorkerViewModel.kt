package com.smartkhaata.viewmodels

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.smartkhaata.room.AppDatabase
import com.smartkhaata.room.entities.WorkerEntity
import com.smartkhaata.room.entities.PendingApprovalEntity
import com.smartkhaata.room.entities.ProductEntity
import com.smartkhaata.room.entities.CustomerEntity
import com.smartkhaata.room.entities.SupplierEntity
import com.smartkhaata.room.entities.LedgerEntryEntity
import com.smartkhaata.room.entities.TransactionEntity
import com.smartkhaata.utils.JsonHelper
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

class WorkerViewModel(application: Application) : AndroidViewModel(application) {

    private val db = AppDatabase.getInstance(application)
    private val workerDao = db.workerDao()
    private val pendingApprovalDao = db.pendingApprovalDao()

    val allWorkersFlow: Flow<List<WorkerEntity>> = workerDao.getAllWorkersFlow()
    val allPendingApprovalsFlow: Flow<List<PendingApprovalEntity>> = pendingApprovalDao.getAllPendingApprovalsFlow()

    fun addWorker(
        name: String,
        email: String?,
        suffix: String,
        password: String,
        businessName: String,
        ownerUid: String
    ) {
        viewModelScope.launch {
            // Clean suffix and business prefix for system resemblance (e.g. alphastore.john)
            val cleanPrefix = businessName.lowercase().replace("\\s+".toRegex(), "").replace("[^a-z0-9]".toRegex(), "")
            val cleanSuffix = suffix.lowercase().replace("\\s+".toRegex(), "").replace("[^a-z0-9]".toRegex(), "")
            val username = if (cleanPrefix.isEmpty()) cleanSuffix else "$cleanPrefix.$cleanSuffix"

            val worker = WorkerEntity(
                id = JsonHelper.generateId(),
                name = name,
                username = username,
                email = if (email.isNullOrBlank()) null else email.trim(),
                password = password.trim(),
                ownerUid = ownerUid,
                addedDateMillis = System.currentTimeMillis()
            )
            workerDao.insertWorker(worker)
        }
    }

    fun deleteWorker(worker: WorkerEntity) {
        viewModelScope.launch {
            workerDao.deleteWorker(worker)
        }
    }

    fun addApprovalRequest(
        type: String,
        itemName: String,
        description: String,
        itemDataJson: String,
        workerId: String,
        workerName: String
    ) {
        viewModelScope.launch {
            val request = PendingApprovalEntity(
                id = JsonHelper.generateId(),
                type = type,
                itemName = itemName,
                description = description,
                itemDataJson = itemDataJson,
                requestedByWorkerId = workerId,
                requestedByWorkerName = workerName,
                requestDateMillis = System.currentTimeMillis()
            )
            pendingApprovalDao.insertApproval(request)
        }
    }

    fun rejectRequest(approval: PendingApprovalEntity) {
        viewModelScope.launch {
            pendingApprovalDao.deleteApproval(approval)
        }
    }

    fun approveRequest(approval: PendingApprovalEntity) {
        viewModelScope.launch {
            val type = approval.type
            val dataJson = approval.itemDataJson
            val mapType = object : TypeToken<Map<String, Any?>>() {}.type
            val dataMap: Map<String, Any?> = Gson().fromJson(dataJson, mapType)

            when (type) {
                "product" -> {
                    val name = dataMap["name"] as String
                    val pricePerUnit = (dataMap["pricePerUnit"] as Number).toDouble()
                    val stock = (dataMap["stock"] as Number).toDouble()
                    val unit = dataMap["unit"] as String
                    val photoUri = dataMap["photoUri"] as? String
                    val barcode = dataMap["barcode"] as? String ?: ""

                    db.productDao().insertProduct(
                        ProductEntity(
                            id = JsonHelper.generateId(),
                            name = name,
                            pricePerUnit = pricePerUnit,
                            stock = stock,
                            unit = unit,
                            photoUri = photoUri,
                            barcode = barcode
                        )
                    )
                }
                "customer" -> {
                    val name = dataMap["name"] as String
                    val phone = dataMap["phone"] as String
                    val address = dataMap["address"] as String
                    val photoUri = dataMap["photoUri"] as? String
                    val openingBalance = (dataMap["openingBalance"] as? Number)?.toDouble() ?: 0.0

                    val customerId = JsonHelper.generateId()
                    db.customerDao().insertCustomer(
                        CustomerEntity(
                            id = customerId,
                            name = name,
                            phone = phone,
                            address = address,
                            photoUri = photoUri
                        )
                    )
                    db.transactionDao().insertTransaction(
                        TransactionEntity(
                            id = JsonHelper.generateId(),
                            type = "system",
                            description = "New customer: $name",
                            amount = 0.0,
                            dateMillis = System.currentTimeMillis()
                        )
                    )

                    if (openingBalance > 0.0) {
                        db.ledgerDao().insertEntry(
                            LedgerEntryEntity(
                                id = JsonHelper.generateId(),
                                ownerType = "customer",
                                ownerId = customerId,
                                ownerName = name,
                                entryType = "borrow",
                                amount = openingBalance,
                                note = "Opening Balance",
                                dateMillis = System.currentTimeMillis(),
                                status = "pending"
                            )
                        )
                        db.transactionDao().insertTransaction(
                            TransactionEntity(
                                id = JsonHelper.generateId(),
                                type = "customer_ledger",
                                description = "Initial balance for $name",
                                amount = openingBalance,
                                dateMillis = System.currentTimeMillis()
                            )
                        )
                    }
                }
                "supplier" -> {
                    val name = dataMap["name"] as String
                    val phone = dataMap["phone"] as String
                    val address = dataMap["address"] as String
                    val photoUri = dataMap["photoUri"] as? String
                    val openingBalance = (dataMap["openingBalance"] as? Number)?.toDouble() ?: 0.0

                    val supplierId = JsonHelper.generateId()
                    db.supplierDao().insertSupplier(
                        SupplierEntity(
                            id = supplierId,
                            name = name,
                            phone = phone,
                            address = address,
                            photoUri = photoUri
                        )
                    )
                    db.transactionDao().insertTransaction(
                        TransactionEntity(
                            id = JsonHelper.generateId(),
                            type = "system",
                            description = "New supplier: $name",
                            amount = 0.0,
                            dateMillis = System.currentTimeMillis()
                        )
                    )

                    if (openingBalance > 0.0) {
                        db.ledgerDao().insertEntry(
                            LedgerEntryEntity(
                                id = JsonHelper.generateId(),
                                ownerType = "supplier",
                                ownerId = supplierId,
                                ownerName = name,
                                entryType = "borrow",
                                amount = openingBalance,
                                note = "Opening Balance",
                                dateMillis = System.currentTimeMillis(),
                                status = "pending"
                            )
                        )
                        db.transactionDao().insertTransaction(
                            TransactionEntity(
                                id = JsonHelper.generateId(),
                                type = "supplier_ledger",
                                description = "Initial balance for $name",
                                amount = openingBalance,
                                dateMillis = System.currentTimeMillis()
                            )
                        )
                    }
                }
            }

            // Delete the approval request once processed successfully
            pendingApprovalDao.deleteApproval(approval)
        }
    }
}
