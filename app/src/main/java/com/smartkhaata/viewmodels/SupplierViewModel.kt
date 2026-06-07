package com.smartkhaata.viewmodels

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.smartkhaata.room.AppDatabase
import com.smartkhaata.room.entities.SupplierEntity
import com.smartkhaata.room.entities.LedgerEntryEntity
import com.smartkhaata.room.entities.TransactionEntity
import com.smartkhaata.room.relations.SupplierWithBalance
import com.smartkhaata.utils.JsonHelper
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch

class SupplierViewModel(application: Application) : AndroidViewModel(application) {

    private val db = AppDatabase.getInstance(application)
    private val supplierDao = db.supplierDao()
    private val transactionDao = db.transactionDao()
    private val ledgerDao = db.ledgerDao()

    val allSuppliers: Flow<List<SupplierEntity>> = supplierDao.getAllSuppliers()
    val allSuppliersWithBalance: Flow<List<SupplierWithBalance>> = supplierDao.getAllSuppliersWithBalance()

    fun addSupplier(name: String, phone: String, address: String, photoUri: String? = null, openingBalance: Double = 0.0) {
        viewModelScope.launch {
            val supplierId = JsonHelper.generateId()
            val supplier = SupplierEntity(
                id       = supplierId,
                name     = name,
                phone    = phone,
                address  = address,
                photoUri = photoUri
            )
            supplierDao.insertSupplier(supplier)
            transactionDao.insertTransaction(
                TransactionEntity(JsonHelper.generateId(), "system", "New supplier: $name", 0.0, System.currentTimeMillis())
            )
            
            if (openingBalance > 0.0) {
                ledgerDao.insertEntry(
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
                transactionDao.insertTransaction(
                    TransactionEntity(JsonHelper.generateId(), "supplier_ledger", "Initial balance for $name", openingBalance, System.currentTimeMillis())
                )
            }
        }
    }

    fun updateSupplier(supplier: SupplierEntity) {
        viewModelScope.launch { supplierDao.updateSupplier(supplier) }
    }

    fun deleteSupplier(supplierId: String) {
        viewModelScope.launch {
            val supplier = supplierDao.getSupplierByIdOnce(supplierId)
            if (supplier != null) {
                supplierDao.deleteSupplier(supplier)
            }
        }
    }

    // ── Contact import ────────────────────────────────────────────────────────

    fun readContactData(contactUri: android.net.Uri): ContactData? {
        val context = getApplication<Application>()
        val cursor = context.contentResolver.query(
            contactUri,
            arrayOf(
                android.provider.ContactsContract.Contacts._ID,
                android.provider.ContactsContract.Contacts.DISPLAY_NAME_PRIMARY,
                android.provider.ContactsContract.Contacts.PHOTO_URI
            ),
            null, null, null
        ) ?: return null

        return cursor.use {
            if (!it.moveToFirst()) return null

            val contactId = it.getString(it.getColumnIndexOrThrow(android.provider.ContactsContract.Contacts._ID))
            val name      = it.getString(it.getColumnIndexOrThrow(android.provider.ContactsContract.Contacts.DISPLAY_NAME_PRIMARY)) ?: ""
            val photoUri  = it.getString(it.getColumnIndexOrThrow(android.provider.ContactsContract.Contacts.PHOTO_URI))

            val phone = readPrimaryPhone(contactId)
            ContactData(name = name, phone = phone ?: "", photoUri = photoUri)
        }
    }

    private fun readPrimaryPhone(contactId: String): String? {
        val context = getApplication<Application>()
        val phoneCursor = context.contentResolver.query(
            android.provider.ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
            arrayOf(android.provider.ContactsContract.CommonDataKinds.Phone.NUMBER),
            "${android.provider.ContactsContract.CommonDataKinds.Phone.CONTACT_ID} = ?",
            arrayOf(contactId),
            null
        ) ?: return null

        return phoneCursor.use {
            if (it.moveToFirst())
                it.getString(it.getColumnIndexOrThrow(android.provider.ContactsContract.CommonDataKinds.Phone.NUMBER))
            else null
        }
    }

    data class ContactData(
        val name: String,
        val phone: String,
        val photoUri: String?
    )
}
