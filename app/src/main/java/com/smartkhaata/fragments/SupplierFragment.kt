package com.smartkhaata.fragments

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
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
import com.smartkhaata.activities.SupplierLedgerActivity
import com.smartkhaata.adapters.SupplierAdapter
import com.smartkhaata.databinding.FragmentSupplierBinding
import com.smartkhaata.room.relations.SupplierWithBalance
import com.smartkhaata.room.entities.SupplierEntity
import com.smartkhaata.viewmodels.SupplierViewModel
import com.smartkhaata.utils.FileHelper
import com.smartkhaata.utils.JsonHelper
import com.smartkhaata.utils.SharedPrefHelper
import com.smartkhaata.utils.ValidationHelper
import com.smartkhaata.viewmodels.WorkerViewModel
import com.google.gson.Gson
import kotlinx.coroutines.launch

class SupplierFragment : Fragment() {

    private var _b: FragmentSupplierBinding? = null
    private val b get() = _b!!
    
    private val viewModel: SupplierViewModel by viewModels()
    private val workerViewModel: WorkerViewModel by viewModels()
    private lateinit var adapter: SupplierAdapter
    private var fullList = listOf<SupplierWithBalance>()
    private var pendingList = listOf<com.smartkhaata.room.entities.PendingApprovalEntity>()

    private var selectedPhotoUri: Uri? = null
    private var dialogPhotoPreview: ImageView? = null

    // Holds contact data pre-filled into the dialog while user reviews
    private var pendingContactData: SupplierViewModel.ContactData? = null

    // Members to handle active dialog pre-fill from contacts
    private var activeDialog: AlertDialog? = null
    private var activeEtName: TextInputEditText? = null
    private var activeEtPhone: TextInputEditText? = null
    private var activeIvPhoto: ImageView? = null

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
                    showAddEditDialog(prefill = contactData)
                }
            } else {
                Toast.makeText(requireContext(), "Could not read contact", Toast.LENGTH_SHORT).show()
            }
        }

    /** Requests READ_CONTACTS permission. */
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

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, s: Bundle?): View {
        _b = FragmentSupplierBinding.inflate(inflater, container, false)
        return b.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        setupRecyclerView()
        observeSuppliers()
        setupSearchAndSort()
        b.fabAddSupplier.setOnClickListener { 
            selectedPhotoUri = null
            showAddEditDialog(null) 
        }
    }

    private fun setupRecyclerView() {
        val isWorker = SharedPrefHelper.getUserRole(requireContext()) == "worker"
        adapter = SupplierAdapter(
            onEdit   = { showAddEditDialog(it) },
            onDelete = { showDeleteDialog(it) },
            onOpen   = { openLedger(it) },
            currencySymbol = SharedPrefHelper.getCurrencySymbol(requireContext()),
            isWorker = isWorker
        )
        b.rvSuppliers.layoutManager = LinearLayoutManager(requireContext())
        b.rvSuppliers.adapter = adapter
    }

    private fun observeSuppliers() {
        viewLifecycleOwner.lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.allSuppliersWithBalance.collect { suppliers ->
                    fullList = suppliers
                    applyFilters()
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

    private fun setupSearchAndSort() {
        b.etSearch.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, st: Int, c: Int, a: Int) {}
            override fun onTextChanged(s: CharSequence?, st: Int, be: Int, c: Int) {
                applyFilters()
            }
            override fun afterTextChanged(s: Editable?) {}
        })

        b.tilSearch.setEndIconOnClickListener {
            showSortPopup()
        }
    }

    private var currentSort = "name_asc"

    private fun showSortPopup() {
        val popup = androidx.appcompat.widget.PopupMenu(requireContext(), b.tilSearch)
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
        val q = b.etSearch.text.toString().lowercase().trim()
        var filtered = fullList.filter { it.name.lowercase().contains(q) || it.phone.contains(q) }

        filtered = when (currentSort) {
            "name_asc"  -> filtered.sortedBy { it.name.lowercase() }
            "name_desc" -> filtered.sortedByDescending { it.name.lowercase() }
            "bal_desc"  -> filtered.sortedByDescending { it.balance }
            "bal_asc"   -> filtered.sortedBy { it.balance }
            else -> filtered
        }

        adapter.submitList(filtered)
        updateEmpty(filtered.isEmpty())
    }

    private fun updateEmpty(isEmpty: Boolean = fullList.isEmpty()) {
        b.tvEmpty.visibility     = if (isEmpty) View.VISIBLE else View.GONE
        b.rvSuppliers.visibility = if (isEmpty) View.GONE    else View.VISIBLE
    }

    private fun openLedger(supplier: SupplierWithBalance) {
        val intent = Intent(requireContext(), SupplierLedgerActivity::class.java)
        intent.putExtra("supplier_id", supplier.id)
        startActivity(intent)
    }

    private fun showAddEditDialog(supplier: SupplierWithBalance? = null, prefill: SupplierViewModel.ContactData? = null) {

        val dv = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_add_supplier, null)

        val etName  = dv.findViewById<TextInputEditText>(R.id.et_name)
        val etPhone = dv.findViewById<TextInputEditText>(R.id.et_phone)
        val etAddr  = dv.findViewById<TextInputEditText>(R.id.et_address)
        val etBal   = dv.findViewById<TextInputEditText>(R.id.et_balance)
        val ivPhoto = dv.findViewById<ImageView>(R.id.iv_supplier_photo)
        val btnPickPhoto = dv.findViewById<View>(R.id.btn_pick_photo)
        val btnImport = dv.findViewById<View>(R.id.btn_import_from_contacts)

        selectedPhotoUri = null
        dialogPhotoPreview = ivPhoto

        supplier?.let {
            etName.setText(it.name)
            etPhone.setText(it.phone)
            etAddr.setText(it.address)
            etBal.setText(it.balance.toString())
            etBal.isEnabled = false
            it.photoUri?.let { uriStr ->
                selectedPhotoUri = Uri.parse(uriStr)
                ivPhoto.load(uriStr) {
                    transformations(CircleCropTransformation())
                }
            }
        }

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
            .setTitle(if (supplier == null) "Add Supplier" else "Edit Supplier")
            .setView(dv)
            .setPositiveButton("Save", null) // IMPORTANT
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

        val btnSave = dialog.getButton(AlertDialog.BUTTON_POSITIVE)

        btnSave.setOnClickListener {

            val name  = etName.text.toString().trim()
            val phone = etPhone.text.toString().trim()
            val addr  = etAddr.text.toString().trim()
            val bal   = etBal.text.toString().trim().toDoubleOrNull() ?: 0.0

            // ✅ NAME VALIDATION
            if (name.isEmpty()) {
                etName.error = "Name is required"
                return@setOnClickListener
            }

            // ✅ PHONE VALIDATION
            if (!ValidationHelper.isValidPhone(phone)) {
                etPhone.error = "Enter a valid phone number (10-13 digits)"
                return@setOnClickListener
            }
            // ✅ DUPLICATE PHONE VALIDATION (In system)
            val excludeId = supplier?.id ?: ""
            if (ValidationHelper.isPhoneDuplicate(phone, fullList, excludeId)) {
                etPhone.error = "A supplier/customer with this phone number already exists"
                return@setOnClickListener
            }

            // ✅ PENDING APPROVAL VALIDATION
            if (supplier == null && ValidationHelper.isAlreadyPending(phone, "supplier", pendingList)) {
                etPhone.error = "A request for this supplier is already pending approval"
                return@setOnClickListener
            }

            // ADDRESS VALIDATION (Optional - no length check needed if empty)
            if (addr.isNotEmpty() && addr.length < 5) {
                etAddr.error = "Address must be at least 5 characters"
                return@setOnClickListener
            }

            // Copy photo to internal storage for persistence
            val finalPhotoUri = if (selectedPhotoUri != null && selectedPhotoUri.toString() != (supplier?.photoUri ?: "")) {
                FileHelper.copyToInternal(requireContext(), selectedPhotoUri!!)?.toString()
            } else {
                supplier?.photoUri ?: pendingContactData?.photoUri
            }

            if (supplier == null) {
                if (SharedPrefHelper.getUserRole(requireContext()) == "worker") {
                    val data = mapOf(
                        "name" to name,
                        "phone" to phone,
                        "address" to addr,
                        "photoUri" to finalPhotoUri,
                        "openingBalance" to bal
                    )
                    workerViewModel.addApprovalRequest(
                        type = "supplier",
                        itemName = name,
                        description = "Add new supplier: $name",
                        itemDataJson = Gson().toJson(data),
                        workerId = SharedPrefHelper.getLoggedInWorkerId(requireContext()) ?: "",
                        workerName = SharedPrefHelper.getLoggedInWorkerName(requireContext()) ?: "Worker"
                    )
                    Toast.makeText(requireContext(), "Sent for approval", Toast.LENGTH_SHORT).show()
                } else {
                    viewModel.addSupplier(name, phone, addr, finalPhotoUri, bal)
                    Toast.makeText(requireContext(), "Supplier added", Toast.LENGTH_SHORT).show()
                }
            } else {
                viewModel.updateSupplier(
                    SupplierEntity(supplier.id, name, phone, addr, finalPhotoUri)
                )
                Toast.makeText(requireContext(), "Supplier updated", Toast.LENGTH_SHORT).show()
            }

            pendingContactData = null
            activeDialog = null
            activeEtName = null
            activeEtPhone = null
            activeIvPhoto = null
            dialog.dismiss() // ✅ only closes if valid
        }
    }

    private fun requestContactsPermissionAndPick() {
        if (androidx.core.content.ContextCompat.checkSelfPermission(requireContext(), android.Manifest.permission.READ_CONTACTS)
            == android.content.pm.PackageManager.PERMISSION_GRANTED) {
            contactPickerLauncher.launch(null)
        } else {
            contactPermissionLauncher.launch(android.Manifest.permission.READ_CONTACTS)
        }
    }

    private fun showDeleteDialog(supplier: SupplierWithBalance) {
        if (supplier.balance > 0) {
            AlertDialog.Builder(requireContext(), R.style.CustomDialogTheme)
                .setTitle("Cannot Delete")
                .setMessage("This supplier has an outstanding balance of ${SharedPrefHelper.getCurrencySymbol(requireContext())} ${String.format("%.2f", supplier.balance)}. Please clear all dues before deleting.")
                .setPositiveButton("OK", null)
                .show()
            return
        }

        AlertDialog.Builder(requireContext(), R.style.CustomDialogTheme)
            .setTitle("Delete Supplier")
            .setMessage("Delete ${supplier.name}?")
            .setPositiveButton("Delete") { _, _ ->
                viewModel.deleteSupplier(supplier.id)
                Toast.makeText(requireContext(), "${supplier.name} deleted", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("Cancel", null).show()
    }

    override fun onDestroyView() { super.onDestroyView(); _b = null }
}
