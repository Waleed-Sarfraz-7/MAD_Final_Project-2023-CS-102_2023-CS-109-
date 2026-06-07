// app/src/main/java/com/smartkhaata/viewmodels/CustomerViewModel.kt
package com.smartkhaata.viewmodels

import android.app.Application
import android.content.ContentUris
import android.net.Uri
import android.provider.ContactsContract
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.smartkhaata.room.AppDatabase
import com.smartkhaata.room.entities.CustomerEntity
import com.smartkhaata.room.entities.LedgerEntryEntity
import com.smartkhaata.room.entities.TransactionEntity
import com.smartkhaata.room.relations.CustomerWithBalance
import com.smartkhaata.utils.JsonHelper
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch

class CustomerViewModel(application: Application) : AndroidViewModel(application) {

    private val db = AppDatabase.getInstance(application)
    private val customerDao = db.customerDao()
    private val transactionDao = db.transactionDao()
    private val ledgerDao = db.ledgerDao()

    /** Observed by CustomerFragment's RecyclerView. */
    val allCustomers: Flow<List<CustomerEntity>> = customerDao.getAllCustomers()

    val allCustomersWithBalance: Flow<List<CustomerWithBalance>> = 
        customerDao.getAllCustomersWithBalance()

    // ── CRUD ──────────────────────────────────────────────────────────────────

    fun addCustomer(name: String, phone: String, address: String, photoUri: String? = null, openingBalance: Double = 0.0) {
        viewModelScope.launch {
            val customerId = JsonHelper.generateId()
            val customer = CustomerEntity(
                id       = customerId,
                name     = name,
                phone    = phone,
                address  = address,
                photoUri = photoUri
            )
            customerDao.insertCustomer(customer)
            transactionDao.insertTransaction(
                TransactionEntity(JsonHelper.generateId(), "system", "New customer: $name", 0.0, System.currentTimeMillis())
            )

            if (openingBalance > 0.0) {
                ledgerDao.insertEntry(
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
                transactionDao.insertTransaction(
                    TransactionEntity(JsonHelper.generateId(), "customer_ledger", "Initial balance for $name", openingBalance, System.currentTimeMillis())
                )
            }
        }
    }

    fun updateCustomer(customer: CustomerEntity) {
        viewModelScope.launch { customerDao.updateCustomer(customer) }
    }

    fun deleteCustomer(customer: CustomerEntity) {
        viewModelScope.launch {
            customerDao.deleteCustomer(customer)
            // NOTE: Ledger entries for this customer are NOT auto-deleted.
            // They remain in the DB as a historical record.
            // If you want cascade delete, add a FK from ledger_entries → customers.
            // For now, orphaned entries are simply filtered out of the UI.
        }
    }

    // ── Balance ───────────────────────────────────────────────────────────────

    fun observeBalance(customerId: String): Flow<Double> =
        customerDao.observeBalanceForCustomer(customerId)

    // ── Contact import ────────────────────────────────────────────────────────

    /**
     * Reads name, phone, and photo from a contact URI returned by the
     * system contact picker (ACTION_PICK intent result).
     *
     * Call this in the Activity after receiving the contact URI from
     * registerForActivityResult / onActivityResult.
     *
     * Returns null if the URI is invalid or permission was denied.
     *
     * The returned [ContactData] is NOT saved yet — pass it to [addCustomer]
     * after the user confirms (so they can edit name/phone before saving).
     */
    fun readContactData(contactUri: Uri): ContactData? {
        val context = getApplication<Application>()
        val cursor = context.contentResolver.query(
            contactUri,
            arrayOf(
                ContactsContract.Contacts._ID,
                ContactsContract.Contacts.DISPLAY_NAME_PRIMARY,
                ContactsContract.Contacts.PHOTO_URI
            ),
            null, null, null
        ) ?: return null

        return cursor.use {
            if (!it.moveToFirst()) return null

            val contactId = it.getString(it.getColumnIndexOrThrow(ContactsContract.Contacts._ID))
            val name      = it.getString(it.getColumnIndexOrThrow(ContactsContract.Contacts.DISPLAY_NAME_PRIMARY)) ?: ""
            val photoUri  = it.getString(it.getColumnIndexOrThrow(ContactsContract.Contacts.PHOTO_URI))

            // Read primary phone number
            val phone = readPrimaryPhone(contactId)

            ContactData(name = name, phone = phone ?: "", photoUri = photoUri)
        }
    }

    private fun readPrimaryPhone(contactId: String): String? {
        val context = getApplication<Application>()
        val phoneCursor = context.contentResolver.query(
            ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
            arrayOf(ContactsContract.CommonDataKinds.Phone.NUMBER),
            "${ContactsContract.CommonDataKinds.Phone.CONTACT_ID} = ?",
            arrayOf(contactId),
            null
        ) ?: return null

        return phoneCursor.use {
            if (it.moveToFirst())
                it.getString(it.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.NUMBER))
            else null
        }
    }

    data class ContactData(
        val name: String,
        val phone: String,
        val photoUri: String?
    )
}