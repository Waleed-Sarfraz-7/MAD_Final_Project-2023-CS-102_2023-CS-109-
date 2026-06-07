// app/src/main/java/com/smartkhaata/fragments/ProductFragment.kt
package com.smartkhaata.fragments

import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.*
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import coil.load
import coil.transform.RoundedCornersTransformation
import com.google.android.material.textfield.TextInputEditText
import com.smartkhaata.R
import com.smartkhaata.adapters.ProductAdapter
import com.smartkhaata.databinding.FragmentProductBinding
import com.smartkhaata.room.entities.ProductEntity
import com.smartkhaata.viewmodels.ProductViewModel
import com.smartkhaata.viewmodels.WorkerViewModel
import com.smartkhaata.utils.SharedPrefHelper
import com.smartkhaata.utils.ValidationHelper
import com.google.gson.Gson
import kotlinx.coroutines.launch

class ProductFragment : Fragment() {

    private var _binding: FragmentProductBinding? = null
    private val binding get() = _binding!!

    private val viewModel: ProductViewModel by viewModels()
    private val workerViewModel: WorkerViewModel by viewModels()
    private lateinit var adapter: ProductAdapter
    private var allProductsList = listOf<ProductEntity>()
    private var pendingList = listOf<com.smartkhaata.room.entities.PendingApprovalEntity>()

    // Holds the URI picked for the current add/edit dialog
    private var selectedPhotoUri: Uri? = null

    // ── Photo picker launcher ─────────────────────────────────────────────────

    // Dialog's ImageView reference — needed to preview chosen photo
    private var dialogPhotoPreview: ImageView? = null

    private val photoPickerLauncher =
        registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
            uri ?: return@registerForActivityResult
            selectedPhotoUri = uri
            dialogPhotoPreview?.load(uri) {
                transformations(RoundedCornersTransformation(12f))
                placeholder(R.drawable.ic_inventory)
            }
        }

    // ── Lifecycle ─────────────────────────────────────────────────────────────

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentProductBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        setupRecyclerView()
        observeProducts()
        setupSearchAndSort()

        binding.fabAddProduct.setOnClickListener {
            selectedPhotoUri = null
            showAddProductDialog()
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
        popup.menu.add(0, 3, 2, "Stock (High to Low)")
        popup.menu.add(0, 4, 3, "Stock (Low to High)")
        popup.menu.add(0, 5, 4, "Price (High to Low)")
        popup.menu.add(0, 6, 5, "Price (Low to High)")

        popup.setOnMenuItemClickListener { item ->
            currentSort = when (item.itemId) {
                1 -> "name_asc"
                2 -> "name_desc"
                3 -> "stock_desc"
                4 -> "stock_asc"
                5 -> "price_desc"
                6 -> "price_asc"
                else -> "name_asc"
            }
            applyFilters()
            true
        }
        popup.show()
    }

    private fun applyFilters() {
        val query = binding.etSearch.text.toString().lowercase().trim()
        var filtered = allProductsList.filter { 
            it.name.lowercase().contains(query) || it.barcode.contains(query)
        }

        filtered = when (currentSort) {
            "name_asc"   -> filtered.sortedBy { it.name.lowercase() }
            "name_desc"  -> filtered.sortedByDescending { it.name.lowercase() }
            "stock_desc" -> filtered.sortedByDescending { it.stock }
            "stock_asc"  -> filtered.sortedBy { it.stock }
            "price_desc" -> filtered.sortedByDescending { it.pricePerUnit }
            "price_asc"  -> filtered.sortedBy { it.pricePerUnit }
            else -> filtered
        }

        adapter.submitList(filtered)
        binding.tvEmpty.visibility = if (filtered.isEmpty()) View.VISIBLE else View.GONE
    }

    override fun onDestroyView() { super.onDestroyView(); _binding = null }

    // ── RecyclerView ──────────────────────────────────────────────────────────

    private fun setupRecyclerView() {
        val isWorker = SharedPrefHelper.getUserRole(requireContext()) == "worker"
        adapter = ProductAdapter(
            onEditClick   = { product -> showEditProductDialog(product) },
            onDeleteClick = { product -> confirmDelete(product) },
            onRestockClick = { product -> showRestockDialog(product) },
            isWorker = isWorker
        )
        binding.rvProducts.layoutManager = LinearLayoutManager(requireContext())
        binding.rvProducts.adapter = adapter
    }

    private fun observeProducts() {
        viewLifecycleOwner.lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.allProducts.collect { products ->
                    allProductsList = products
                    adapter.submitList(products)
                    binding.tvEmpty.visibility = if (products.isEmpty()) View.VISIBLE else View.GONE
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

    // ── Add product dialog ────────────────────────────────────────────────────

    private fun showAddProductDialog() {
        val dialogView = LayoutInflater.from(requireContext())
            .inflate(R.layout.dialog_add_product, null)

        val ivPhoto       = dialogView.findViewById<ImageView>(R.id.iv_product_photo)
        val btnPickPhoto  = dialogView.findViewById<View>(R.id.btn_pick_photo)
        val etName        = dialogView.findViewById<TextInputEditText>(R.id.et_product_name)
        val tilPrice      = dialogView.findViewById<com.google.android.material.textfield.TextInputLayout>(R.id.til_product_price)
        val etPrice       = dialogView.findViewById<TextInputEditText>(R.id.et_product_price)
        val tilStock      = dialogView.findViewById<com.google.android.material.textfield.TextInputLayout>(R.id.til_product_stock)
        val etStock       = dialogView.findViewById<TextInputEditText>(R.id.et_product_stock)
        val spinnerUnit   = dialogView.findViewById<Spinner>(R.id.spinner_unit)
        val etBarcode     = dialogView.findViewById<TextInputEditText>(R.id.et_barcode)

        // Unit spinner: "pcs" and "kg"
        val units = listOf("pcs", "kg")
        spinnerUnit.adapter = ArrayAdapter(requireContext(),
            android.R.layout.simple_spinner_dropdown_item, units)

        // Update hint based on selected unit
        spinnerUnit.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(p: AdapterView<*>?, v: View?, pos: Int, id: Long) {
                tilPrice.hint = if (units[pos] == "kg") "Price per kg" else "Price per piece"
                tilStock.hint = if (units[pos] == "kg") "Stock (kg)" else "Stock (units)"
            }
            override fun onNothingSelected(p: AdapterView<*>?) {}
        }

        // Photo picker
        dialogPhotoPreview = ivPhoto
        btnPickPhoto.setOnClickListener {
            photoPickerLauncher.launch("image/*")
        }

        AlertDialog.Builder(requireContext(), R.style.CustomDialogTheme)
            .setTitle("Add Product")
            .setView(dialogView)
            .setPositiveButton("Save") { _, _ ->
                val name    = etName.text.toString().trim()
                val priceStr = etPrice.text.toString().trim()
                val stockStr = etStock.text.toString().trim()
                val unit    = units[spinnerUnit.selectedItemPosition]
                val barcode = etBarcode.text?.toString()?.trim() ?: ""

                if (name.isEmpty()) {
                    Toast.makeText(requireContext(), "Product name is required", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }

                // ✅ DUPLICATE NAME VALIDATION (In system)
                if (ValidationHelper.isProductNameDuplicate(name, allProductsList)) {
                    Toast.makeText(requireContext(), "A product with this name already exists", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }

                // ✅ PENDING APPROVAL VALIDATION
                if (ValidationHelper.isAlreadyPending(name, "product", pendingList)) {
                    Toast.makeText(requireContext(), "A request for this product is already pending approval", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }
                val price = priceStr.toDoubleOrNull()
                if (price == null || price <= 0) {
                    Toast.makeText(requireContext(), "Enter a valid price", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }
                val stock = stockStr.toDoubleOrNull() ?: 0.0

                if (SharedPrefHelper.getUserRole(requireContext()) == "worker") {
                    val data = mapOf(
                        "name" to name,
                        "pricePerUnit" to price,
                        "stock" to stock,
                        "unit" to unit,
                        "photoUri" to selectedPhotoUri?.toString(),
                        "barcode" to barcode
                    )
                    workerViewModel.addApprovalRequest(
                        type = "product",
                        itemName = name,
                        description = "Add new product: $name ($price per $unit)",
                        itemDataJson = Gson().toJson(data),
                        workerId = SharedPrefHelper.getLoggedInWorkerId(requireContext()) ?: "",
                        workerName = SharedPrefHelper.getLoggedInWorkerName(requireContext()) ?: "Worker"
                    )
                    Toast.makeText(requireContext(), "Sent for approval", Toast.LENGTH_SHORT).show()
                } else {
                    viewModel.addProduct(
                        name         = name,
                        pricePerUnit = price,
                        stock        = stock,
                        unit         = unit,
                        photoUri     = selectedPhotoUri?.toString(),
                        barcode      = barcode
                    )
                    Toast.makeText(requireContext(), "Product added", Toast.LENGTH_SHORT).show()
                }
                selectedPhotoUri = null
                dialogPhotoPreview = null
            }
            .setNegativeButton("Cancel") { _, _ ->
                selectedPhotoUri = null
                dialogPhotoPreview = null
            }
            .show()
    }

    // ── Edit product dialog ───────────────────────────────────────────────────

    private fun showEditProductDialog(product: ProductEntity) {
        val dialogView = LayoutInflater.from(requireContext())
            .inflate(R.layout.dialog_add_product, null)

        val ivPhoto      = dialogView.findViewById<ImageView>(R.id.iv_product_photo)
        val btnPickPhoto = dialogView.findViewById<View>(R.id.btn_pick_photo)
        val etName       = dialogView.findViewById<TextInputEditText>(R.id.et_product_name)
        val tilPrice     = dialogView.findViewById<com.google.android.material.textfield.TextInputLayout>(R.id.til_product_price)
        val etPrice      = dialogView.findViewById<TextInputEditText>(R.id.et_product_price)
        val tilStock     = dialogView.findViewById<com.google.android.material.textfield.TextInputLayout>(R.id.til_product_stock)
        val etStock      = dialogView.findViewById<TextInputEditText>(R.id.et_product_stock)
        val spinnerUnit  = dialogView.findViewById<Spinner>(R.id.spinner_unit)
        val etBarcode    = dialogView.findViewById<TextInputEditText>(R.id.et_barcode)

        val units = listOf("pcs", "kg")
        spinnerUnit.adapter = ArrayAdapter(requireContext(),
            android.R.layout.simple_spinner_dropdown_item, units)

        spinnerUnit.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(p: AdapterView<*>?, v: View?, pos: Int, id: Long) {
                tilPrice.hint = if (units[pos] == "kg") "Price per kg" else "Price per piece"
                tilStock.hint = if (units[pos] == "kg") "Stock (kg)" else "Stock (units)"
            }
            override fun onNothingSelected(p: AdapterView<*>?) {}
        }

        // Pre-fill with current values
        etName.setText(product.name)
        etPrice.setText(product.pricePerUnit.toString())
        etStock.setText(product.stock.toString())
        spinnerUnit.setSelection(units.indexOf(product.unit).coerceAtLeast(0))
        etBarcode.setText(product.barcode)
        selectedPhotoUri = product.photoUri?.let { Uri.parse(it) }
        product.photoUri?.let { ivPhoto.load(it) { transformations(RoundedCornersTransformation(12f)) } }

        dialogPhotoPreview = ivPhoto
        btnPickPhoto.setOnClickListener { photoPickerLauncher.launch("image/*") }

        AlertDialog.Builder(requireContext(), R.style.CustomDialogTheme)
            .setTitle("Edit Product")
            .setView(dialogView)
            .setPositiveButton("Update") { _, _ ->
                val name    = etName.text.toString().trim()
                val price   = etPrice.text.toString().toDoubleOrNull()
                val stock   = etStock.text.toString().toDoubleOrNull()
                val unit    = units[spinnerUnit.selectedItemPosition]
                val barcode = etBarcode.text?.toString()?.trim() ?: ""

                if (name.isEmpty() || price == null || stock == null) {
                    Toast.makeText(requireContext(), "Please fill all required fields", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }

                viewModel.updateProduct(
                    product.copy(
                        name         = name,
                        pricePerUnit = price,
                        stock        = stock,
                        unit         = unit,
                        photoUri     = selectedPhotoUri?.toString() ?: product.photoUri,
                        barcode      = barcode
                    )
                )
                selectedPhotoUri = null
                dialogPhotoPreview = null
                Toast.makeText(requireContext(), "Product updated", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("Cancel") { _, _ ->
                selectedPhotoUri = null
                dialogPhotoPreview = null
            }
            .show()
    }

    // ── Restock dialog ────────────────────────────────────────────────────────

    private fun showRestockDialog(product: ProductEntity) {
        val dialogView = LayoutInflater.from(requireContext())
            .inflate(android.R.layout.select_dialog_item, null)
        val input = TextInputEditText(requireContext())
        input.hint = "Amount to add (${product.unit})"
        input.inputType = android.text.InputType.TYPE_CLASS_NUMBER or
                android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL

        AlertDialog.Builder(requireContext(), R.style.CustomDialogTheme)
            .setTitle("Restock: ${product.name}")
            .setView(input)
            .setPositiveButton("Add Stock") { _, _ ->
                val amount = input.text.toString().toDoubleOrNull()
                if (amount == null || amount <= 0) {
                    Toast.makeText(requireContext(), "Enter a valid amount", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }
                viewModel.restockProduct(product.id, amount)
                Toast.makeText(requireContext(), "Stock updated", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    // ── Delete ────────────────────────────────────────────────────────────────

    private fun confirmDelete(product: ProductEntity) {
        AlertDialog.Builder(requireContext(), R.style.CustomDialogTheme)
            .setTitle("Delete Product")
            .setMessage("Delete ${product.name}? This cannot be undone.")
            .setPositiveButton("Delete") { _, _ ->
                viewModel.deleteProduct(product)
                Toast.makeText(requireContext(), "Product deleted", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }
}