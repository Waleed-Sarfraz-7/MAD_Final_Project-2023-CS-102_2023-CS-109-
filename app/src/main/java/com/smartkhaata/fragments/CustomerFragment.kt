// app/src/main/java/com/smartkhaata/fragments/CustomerFragment.kt
package com.smartkhaata.fragments

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.provider.ContactsContract
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import coil.load
import coil.transform.CircleCropTransformation
import com.google.android.material.textfield.TextInputEditText
import com.smartkhaata.R
import com.smartkhaata.activities.CustomerLedgerActivity
import com.smartkhaata.adapters.CustomerAdapter
import com.smartkhaata.databinding.FragmentCustomerBinding
import com.smartkhaata.room.entities.CustomerEntity
import com.smartkhaata.room.relations.CustomerWithBalance
import com.smartkhaata.utils.FileHelper
import com.smartkhaata.utils.SharedPrefHelper
import com.smartkhaata.utils.ValidationHelper
import com.smartkhaata.viewmodels.CustomerViewModel
import com.smartkhaata.viewmodels.WorkerViewModel
import com.google.gson.Gson
import kotlinx.coroutines.launch

class CustomerFragment : Fragment() {

    private var _binding: FragmentCustomerBinding? = null
    private val binding get() = _binding!!

    private val viewModel: CustomerViewModel by viewModels()
    private val workerViewModel: WorkerViewModel by viewModels()
    private lateinit var adapter: CustomerAdapter
    private var fullList = listOf<CustomerWithBalance>()
    private var pendingList = listOf<com.smartkhaata.room.entities.PendingApprovalEntity>()

    // Holds contact data pre-filled into the dialog while user reviews
    private var pendingContactData: CustomerViewModel.ContactData? = null

    // Members to handle active dialog pre-fill from contacts
    private var activeDialog: AlertDialog? = null
    private var activeEtName: TextInputEditText? = null
    private var activeEtPhone: TextInputEditText? = null
    private var activeIvPhoto: ImageView? = null

    private var selectedPhotoUri: Uri? = null
    private var dialogPhotoPreview: ImageView? = null

    // ── Activity result launchers ─────────────────────────────────────────────

    /** Launches the system contact picker. */
    private val contactPickerLauncher =
        registerForActivityResult(ActivityResultContracts.PickContact()) { uri ->
            uri ?: return@registerForActivityResult
            val contactData = viewModel.readContactData(uri)
            if (contactData != null) {
                pendingContactData = contactData
                if (activeDialog != null && activeDialog!!.isShowing) {
                    activeEtName?.setText(contactData.name)
                    activeEtPhone?.setText(contactData.phone)
                    contactData.photoUri?.let { uriStr ->
                        selectedPhotoUri = Uri.parse(uriStr)
                        activeIvPhoto?.load(uriStr) {
                            transformations(CircleCropTransformation())
                        }
                    }
                } else {
                    showAddCustomerDialog(prefill = contactData)
                }
            } else {
                Toast.makeText(requireContext(), "Could not read contact", Toast.LENGTH_SHORT).show()
            }
        }

    /** Requests READ_CONTACTS permission. On grant → opens contact picker. */
    private val contactPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted) contactPickerLauncher.launch(null)
            else Toast.makeText(requireContext(), "Contacts permission denied", Toast.LENGTH_SHORT).show()
        }

    private val photoPickerLauncher =
        registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
            uri ?: return@registerForActivityResult
            selectedPhotoUri = uri
            dialogPhotoPreview?.load(uri) {
                transformations(CircleCropTransformation())
                placeholder(R.drawable.ic_person)
            }
        }

    // ── Lifecycle ─────────────────────────────────────────────────────────────

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentCustomerBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        setupRecyclerView()
        observeCustomers()
        setupSearchAndSort()

        binding.fabAddCustomer.setOnClickListener { 
            selectedPhotoUri = null
            showAddCustomerDialog() 
        }
    }

    private fun setupSearchAndSort() {
        binding.etSearch.addTextChangedListener(object : android.text.TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                applyFilters()
            }
            override fun afterTextChanged(s: android.text.Editable?) {}
        })

        binding.tilSearch.setEndIconOnClickListener {
            showSortPopup()
        }
    }

    private var currentSort = "name_asc"

    private fun showSortPopup() {
        val popup = androidx.appcompat.widget.PopupMenu(requireContext(), binding.tilSearch)
        popup.menu.add(0, 1, 0, "Name (A-Z)")
        popup.menu.add(0, 2, 1, "Name (Z-A)")
        popup.menu.add(0, 3, 2, "Balance (High to Low)")
        popup.menu.add(0, 4, 3, "Balance (Low to High)")

        popup.setOnMenuItemClickListener { item ->
            currentSort = when (item.itemId) {
                1 -> "name_asc"
                2 -> "name_desc"
                3 -> "bal_desc"
                4 -> "bal_asc"
                else -> "name_asc"
            }
            applyFilters()
            true
        }
        popup.show()
    }

    private fun applyFilters() {
        val query = binding.etSearch.text.toString().lowercase().trim()
        var filtered = fullList.filter { 
            it.name.lowercase().contains(query) || it.phone.contains(query) 
        }

        filtered = when (currentSort) {
            "name_asc"  -> filtered.sortedBy { it.name.lowercase() }
            "name_desc" -> filtered.sortedByDescending { it.name.lowercase() }
            "bal_desc"  -> filtered.sortedByDescending { it.balance }
            "bal_asc"   -> filtered.sortedBy { it.balance }
            else -> filtered
        }

        adapter.submitList(filtered)
        binding.tvEmpty.visibility = if (filtered.isEmpty()) View.VISIBLE else View.GONE
    }

    override fun onDestroyView() { super.onDestroyView(); _binding = null }

    // ── RecyclerView ──────────────────────────────────────────────────────────

    private fun setupRecyclerView() {
        val isWorker = SharedPrefHelper.getUserRole(requireContext()) == "worker"
        adapter = CustomerAdapter(
            onItemClick = { customer ->
                val intent = Intent(requireContext(), CustomerLedgerActivity::class.java)
                intent.putExtra("customer_id", customer.id)
                startActivity(intent)
            },
            onEditClick = { customer -> showEditCustomerDialog(customer) },
            onDeleteClick = { customer -> confirmDelete(customer) },
            currencySymbol = SharedPrefHelper.getCurrencySymbol(requireContext()),
            isWorker = isWorker
        )
        binding.rvCustomers.layoutManager = LinearLayoutManager(requireContext())
        binding.rvCustomers.adapter = adapter
    }

    private fun observeCustomers() {
        viewLifecycleOwner.lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.allCustomersWithBalance.collect { customers ->
                    fullList = customers
                    adapter.submitList(customers)
                    binding.tvEmpty.visibility = if (customers.isEmpty()) View.VISIBLE else View.GONE
                }
            }
        }
        viewLifecycleOwner.lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                workerViewModel.allPendingApprovalsFlow.collect { pending ->
                    pendingList = pending
                }
            }
        }
    }

    // ── Add customer dialog ───────────────────────────────────────────────────

    private fun showAddCustomerDialog(prefill: CustomerViewModel.ContactData? = null) {
        val dialogView = LayoutInflater.from(requireContext())
            .inflate(R.layout.dialog_add_customer, null)

        val etName    = dialogView.findViewById<TextInputEditText>(R.id.et_name)
        val etPhone   = dialogView.findViewById<TextInputEditText>(R.id.et_phone)
        val etAddress = dialogView.findViewById<TextInputEditText>(R.id.et_address)
        val etBalance = dialogView.findViewById<TextInputEditText>(R.id.et_balance)
        val ivPhoto   = dialogView.findViewById<ImageView>(R.id.iv_customer_photo)
        val btnPickPhoto = dialogView.findViewById<View>(R.id.btn_pick_photo)
        val btnImport = dialogView.findViewById<View>(R.id.btn_import_from_contacts)

        selectedPhotoUri = null
        dialogPhotoPreview = ivPhoto

        // Pre-fill if coming from contacts
        prefill?.let {
            etName.setText(it.name)
            etPhone.setText(it.phone)
            it.photoUri?.let { uriStr ->
                selectedPhotoUri = Uri.parse(uriStr)
                ivPhoto.load(uriStr) {
                    transformations(CircleCropTransformation())
                }
            }
        }

        btnPickPhoto.setOnClickListener {
            photoPickerLauncher.launch("image/*")
        }

        btnImport.setOnClickListener { requestContactsPermissionAndPick() }

        val dialog = AlertDialog.Builder(requireContext(), R.style.CustomDialogTheme)
            .setTitle("Add Customer")
            .setView(dialogView)
            .setPositiveButton("Save") { _, _ ->
                val name    = etName.text.toString().trim()
                val phone   = etPhone.text.toString().trim()
                val address = etAddress.text.toString().trim()
                val balance = etBalance.text.toString().trim().toDoubleOrNull() ?: 0.0

                if (name.isEmpty()) {
                    Toast.makeText(requireContext(), "Name is required", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }

                if (!ValidationHelper.isValidPhone(phone)) {
                    etPhone.error = "Enter a valid phone number (10-13 digits)"
                    return@setPositiveButton
                }

                // ✅ DUPLICATE PHONE VALIDATION (In system)
                if (ValidationHelper.isPhoneDuplicate(phone, fullList)) {
                    etPhone.error = "A customer/supplier with this phone number already exists"
                    return@setPositiveButton
                }

                // ✅ PENDING APPROVAL VALIDATION
                if (ValidationHelper.isAlreadyPending(phone, "customer", pendingList)) {
                    etPhone.error = "A request for this customer is already pending approval"
                    return@setPositiveButton
                }

                // Copy photo to internal storage for persistence
                val persistedUri = selectedPhotoUri?.let { FileHelper.copyToInternal(requireContext(), it) }

                if (SharedPrefHelper.getUserRole(requireContext()) == "worker") {
                    val data = mapOf(
                        "name" to name,
                        "phone" to phone,
                        "address" to address,
                        "photoUri" to (persistedUri?.toString() ?: pendingContactData?.photoUri),
                        "openingBalance" to balance
                    )
                    workerViewModel.addApprovalRequest(
                        type = "customer",
                        itemName = name,
                        description = "Add new customer: $name",
                        itemDataJson = Gson().toJson(data),
                        workerId = SharedPrefHelper.getLoggedInWorkerId(requireContext()) ?: "",
                        workerName = SharedPrefHelper.getLoggedInWorkerName(requireContext()) ?: "Worker"
                    )
                    Toast.makeText(requireContext(), "Sent for approval", Toast.LENGTH_SHORT).show()
                } else {
                    viewModel.addCustomer(
                        name     = name,
                        phone    = phone,
                        address  = address,
                        photoUri = persistedUri?.toString() ?: pendingContactData?.photoUri,
                        openingBalance = balance
                    )
                    Toast.makeText(requireContext(), "Customer added", Toast.LENGTH_SHORT).show()
                }
                pendingContactData = null
            }
            .setNegativeButton("Cancel") { _, _ -> 
                pendingContactData = null
                activeDialog = null
                activeEtName = null
                activeEtPhone = null
                activeIvPhoto = null
            }
            .create()

        activeDialog = dialog
        activeEtName = etName
        activeEtPhone = etPhone
        activeIvPhoto = ivPhoto
        dialog.show()
    }

    private fun showEditCustomerDialog(customer: CustomerWithBalance) {
        val dialogView = LayoutInflater.from(requireContext())
            .inflate(R.layout.dialog_add_customer, null)

        val etName    = dialogView.findViewById<TextInputEditText>(R.id.et_name)
        val etPhone   = dialogView.findViewById<TextInputEditText>(R.id.et_phone)
        val etAddress = dialogView.findViewById<TextInputEditText>(R.id.et_address)
        val etBalance = dialogView.findViewById<TextInputEditText>(R.id.et_balance)
        val ivPhoto   = dialogView.findViewById<ImageView>(R.id.iv_customer_photo)
        val btnPickPhoto = dialogView.findViewById<View>(R.id.btn_pick_photo)

        // Hide non-editable fields for existing customer
        etBalance.visibility = View.GONE
        dialogView.findViewById<View>(R.id.btn_import_from_contacts).visibility = View.GONE

        // Pre-fill
        etName.setText(customer.name)
        etPhone.setText(customer.phone)
        etAddress.setText(customer.address)
        selectedPhotoUri = customer.photoUri?.let { Uri.parse(it) }
        dialogPhotoPreview = ivPhoto
        
        ivPhoto.load(customer.photoUri) {
            transformations(CircleCropTransformation())
            placeholder(R.drawable.ic_person)
            error(R.drawable.ic_person)
        }

        btnPickPhoto.setOnClickListener {
            photoPickerLauncher.launch("image/*")
        }

        AlertDialog.Builder(requireContext(), R.style.CustomDialogTheme)
            .setTitle("Edit Customer")
            .setView(dialogView)
            .setPositiveButton("Update") { _, _ ->
                val name    = etName.text.toString().trim()
                val phone   = etPhone.text.toString().trim()
                val address = etAddress.text.toString().trim()

                if (name.isEmpty()) {
                    Toast.makeText(requireContext(), "Name is required", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }

                if (!ValidationHelper.isValidPhone(phone)) {
                    etPhone.error = "Enter a valid phone number (10-13 digits)"
                    return@setPositiveButton
                }

                // ✅ DUPLICATE PHONE VALIDATION (In system)
                if (ValidationHelper.isPhoneDuplicate(phone, fullList)) {
                    etPhone.error = "A customer/supplier with this phone number already exists"
                    return@setPositiveButton
                }

                // ✅ PENDING APPROVAL VALIDATION
                if (ValidationHelper.isAlreadyPending(phone, "customer", pendingList)) {
                    etPhone.error = "A request for this customer is already pending approval"
                    return@setPositiveButton
                }

                // Copy new photo if changed
                val finalPhotoUri = if (selectedPhotoUri.toString() != (customer.photoUri ?: "")) {
                    selectedPhotoUri?.let { FileHelper.copyToInternal(requireContext(), it) }?.toString()
                } else {
                    customer.photoUri
                }

                viewModel.updateCustomer(CustomerEntity(
                    id = customer.id,
                    name = name,
                    phone = phone,
                    address = address,
                    photoUri = finalPhotoUri
                ))
                Toast.makeText(requireContext(), "Customer updated", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun requestContactsPermissionAndPick() {
        when {
            ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.READ_CONTACTS)
                    == PackageManager.PERMISSION_GRANTED -> {
                contactPickerLauncher.launch(null)
            }
            shouldShowRequestPermissionRationale(Manifest.permission.READ_CONTACTS) -> {
                AlertDialog.Builder(requireContext())
                    .setTitle("Contacts Permission")
                    .setMessage("SmartKhaata needs access to your contacts to import customer details quickly.")
                    .setPositiveButton("Grant") { _, _ ->
                        contactPermissionLauncher.launch(Manifest.permission.READ_CONTACTS)
                    }
                    .setNegativeButton("Cancel", null)
                    .show()
            }
            else -> contactPermissionLauncher.launch(Manifest.permission.READ_CONTACTS)
        }
    }

    // ── Delete ────────────────────────────────────────────────────────────────

    private fun confirmDelete(customer: CustomerWithBalance) {
        if (customer.balance > 0) {
            AlertDialog.Builder(requireContext(), R.style.CustomDialogTheme)
                .setTitle("Cannot Delete")
                .setMessage("This customer has an outstanding balance of ${SharedPrefHelper.getCurrencySymbol(requireContext())} ${String.format("%.2f", customer.balance)}. Please clear all dues before deleting.")
                .setPositiveButton("OK", null)
                .show()
            return
        }

        AlertDialog.Builder(requireContext(), R.style.CustomDialogTheme)
            .setTitle("Delete Customer")
            .setMessage("Delete ${customer.name}? Their ledger history will be preserved.")
            .setPositiveButton("Delete") { _, _ ->
                viewModel.deleteCustomer(CustomerEntity(customer.id, customer.name, customer.phone, customer.address, customer.photoUri))
                Toast.makeText(requireContext(), "Customer deleted", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }
}