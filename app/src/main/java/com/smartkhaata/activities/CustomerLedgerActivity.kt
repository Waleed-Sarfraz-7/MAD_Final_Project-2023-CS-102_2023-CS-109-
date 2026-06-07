// app/src/main/java/com/smartkhaata/activities/CustomerLedgerActivity.kt
package com.smartkhaata.activities

import android.app.DatePickerDialog
import android.os.Bundle
import android.view.LayoutInflater
import android.view.MenuItem
import android.view.View
import android.widget.*
import androidx.activity.viewModels
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import coil.load
import coil.transform.CircleCropTransformation
import com.google.android.material.textfield.TextInputEditText
import com.smartkhaata.R
import com.smartkhaata.adapters.LedgerEntryAdapter
import com.smartkhaata.adapters.LedgerCartAdapter
import com.smartkhaata.databinding.ActivityLedgerBinding
import com.smartkhaata.room.AppDatabase
import com.smartkhaata.room.entities.LedgerEntryEntity
import com.smartkhaata.room.entities.ProductEntity
import com.smartkhaata.utils.JsonHelper
import com.smartkhaata.utils.NotificationHelper
import com.smartkhaata.utils.SharedPrefHelper
import com.smartkhaata.viewmodels.LedgerViewModel
import com.smartkhaata.viewmodels.ProductViewModel
import kotlinx.coroutines.launch
import java.util.*

class CustomerLedgerActivity : AppCompatActivity() {

    private lateinit var binding: ActivityLedgerBinding
    private val viewModel: LedgerViewModel by viewModels()
    private lateinit var ledgerAdapter: LedgerEntryAdapter
    private var customerId = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityLedgerBinding.inflate(layoutInflater)
        setContentView(binding.root)

        customerId = intent.getStringExtra("customer_id") ?: run { finish(); return }

        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)

        setupRecyclerView()
        observeData()

        binding.fabCredit.setOnClickListener { showPaymentDialog() }
        binding.fabDebit.setOnClickListener  { showBorrowDialog() }
    }

    // ── Observe ───────────────────────────────────────────────────────────────

    private fun setupRecyclerView() {
        ledgerAdapter = LedgerEntryAdapter(
            currency = SharedPrefHelper.getCurrencySymbol(this),
            onDelete = { entry -> confirmDelete(entry) },
            onPay = { entry -> showPartialPaymentDialog(entry) },
            onSettle = { entry -> viewModel.markEntrySettled(entry.id) }
        )
        binding.rvEntries.layoutManager = LinearLayoutManager(this)
        binding.rvEntries.adapter = ledgerAdapter
    }

    private fun observeData() {
        val currency = SharedPrefHelper.getCurrencySymbol(this)

        // Observe customer info
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                AppDatabase.getInstance(this@CustomerLedgerActivity)
                    .customerDao()
                    .getCustomerById(customerId)
                    .collect { customer ->
                        customer ?: return@collect
                        supportActionBar?.title = customer.name
                        binding.tvName.text    = customer.name
                        binding.tvPhone.text   = "📞 ${customer.phone}"
                        binding.tvAddress.text = customer.address
                        binding.tvAddress.visibility =
                            if (customer.address.isEmpty()) View.GONE else View.VISIBLE
                        
                        if (customer.photoUri != null) {
                            binding.ivCustomerPhoto.visibility = View.VISIBLE
                            binding.ivCustomerPhoto.load(customer.photoUri) {
                                transformations(CircleCropTransformation())
                                placeholder(R.drawable.ic_person)
                                error(R.drawable.ic_person)
                            }
                        } else {
                            binding.ivCustomerPhoto.visibility = View.GONE
                        }
                    }
            }
        }

        // Observe balance (auto-updates when ledger changes)
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.observeBalance("customer", customerId).collect { balance ->
                    binding.tvBalance.text = "$currency ${String.format("%,.2f", balance)}"
                    if (balance <= 0.0) {
                        binding.tvBalanceLabel.text = "✅ All Clear"
                        binding.tvBalance.setTextColor(getColor(R.color.colorSuccess))
                        binding.cardBalance.setCardBackgroundColor(getColor(R.color.colorCustomerBg))
                    } else {
                        binding.tvBalanceLabel.text = "Outstanding Balance"
                        binding.tvBalance.setTextColor(getColor(R.color.colorError))
                        binding.cardBalance.setCardBackgroundColor(getColor(R.color.colorSupplierBg))
                    }
                }
            }
        }

        // Observe ledger entries (with item breakdown)
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.getEntriesWithItems("customer", customerId).collect { entries ->
                    ledgerAdapter.submitEntriesWithItems(entries)
                    binding.tvEmptyLedger.visibility =
                        if (entries.isEmpty()) View.VISIBLE else View.GONE
                }
            }
        }
    }

    // ── Borrow dialog (item-based) ────────────────────────────────────────────

    private fun showBorrowDialog() {
        val dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_borrow_items, null)
        val rvCart       = dialogView.findViewById<androidx.recyclerview.widget.RecyclerView>(R.id.rv_cart)
        val btnAddItem   = dialogView.findViewById<View>(R.id.btn_add_item)
        val tvTotal      = dialogView.findViewById<TextView>(R.id.tv_cart_total)
        val etManual     = dialogView.findViewById<TextInputEditText>(R.id.et_manual_amount)
        val cbManual     = dialogView.findViewById<android.widget.CheckBox>(R.id.cb_override_amount)
        val etNote       = dialogView.findViewById<TextInputEditText>(R.id.et_note)
        val tvDate       = dialogView.findViewById<TextView>(R.id.tv_date)
        val btnPickDate  = dialogView.findViewById<Button>(R.id.btn_pick_date)
        val tvDeadline   = dialogView.findViewById<TextView>(R.id.tv_deadline)
        val btnDeadline  = dialogView.findViewById<Button>(R.id.btn_pick_deadline)

        val cartItems = mutableListOf<LedgerViewModel.CartItem>()
        lateinit var cartAdapter: LedgerCartAdapter
        cartAdapter = LedgerCartAdapter(cartItems) { position ->
            cartItems.removeAt(position)
            cartAdapter.notifyItemRemoved(position)
            cartAdapter.notifyItemRangeChanged(position, cartItems.size - position)
            updateCartTotal(cartItems, tvTotal, cbManual, etManual)
        }

        rvCart.layoutManager = LinearLayoutManager(this)
        rvCart.adapter = cartAdapter

        var dateMs    = System.currentTimeMillis()
        var deadlineMs = 0L
        tvDate.text = JsonHelper.formatDate(dateMs)

        btnPickDate.setOnClickListener {
            val c = Calendar.getInstance()
            DatePickerDialog(this, { _, y, m, d ->
                c.set(y, m, d); dateMs = c.timeInMillis; tvDate.text = JsonHelper.formatDate(dateMs)
            }, c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH)).show()
        }

        btnDeadline.setOnClickListener {
            val c = Calendar.getInstance()
            DatePickerDialog(this, { _, y, m, d ->
                c.set(y, m, d); deadlineMs = c.timeInMillis; tvDeadline.text = JsonHelper.formatDate(deadlineMs)
            }, c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH)).show()
        }

        // Manual override toggle
        cbManual.setOnCheckedChangeListener { _, checked ->
            etManual.visibility = if (checked) View.VISIBLE else View.GONE
        }

        // "Add item" opens the product picker
        btnAddItem.setOnClickListener {
            showProductPickerDialog(cartItems, cartAdapter, tvTotal, cbManual, etManual)
        }

        val dialog = AlertDialog.Builder(this, R.style.CustomDialogTheme)
            .setTitle("Record Borrow (Khaata)")
            .setView(dialogView)
            .setPositiveButton("Save", null)  // override below to prevent auto-dismiss on error
            .setNegativeButton("Cancel", null)
            .create()

        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                if (cartItems.isEmpty()) {
                    Toast.makeText(this, "Add at least one item", Toast.LENGTH_SHORT).show()
                    return@setOnClickListener
                }

                val autoTotal  = cartItems.sumOf { it.quantity * it.pricePerUnit }
                val manualAmt  = if (cbManual.isChecked) etManual.text.toString().toDoubleOrNull() else null
                val finalAmt   = manualAmt ?: autoTotal
                val note       = etNote.text.toString().trim()
                val ownerName  = supportActionBar?.title?.toString() ?: ""

                if (manualAmt != null && manualAmt <= 0) {
                    Toast.makeText(this, "Enter a valid amount", Toast.LENGTH_SHORT).show()
                    return@setOnClickListener
                }

                viewModel.addBorrowEntry(
                    ownerType  = "customer",
                    ownerId    = customerId,
                    ownerName  = ownerName,
                    cartItems  = cartItems.toList(),
                    note       = note,
                    dateMillis = dateMs,
                    deadline   = deadlineMs,
                    manualAmount = manualAmt
                )

                Toast.makeText(this, "Borrow entry saved", Toast.LENGTH_SHORT).show()
                dialog.dismiss()
            }
        }

        dialog.show()
    }

    /** Opens a product picker sheet; on confirm adds the item to [cartItems]. */
    private fun showProductPickerDialog(
        cartItems: MutableList<LedgerViewModel.CartItem>,
        cartAdapter: LedgerCartAdapter,
        tvTotal: TextView,
        cbManual: android.widget.CheckBox,
        etManual: TextInputEditText
    ) {
        lifecycleScope.launch {
            val products = AppDatabase.getInstance(this@CustomerLedgerActivity)
                .productDao().getInStockProductsOnce()

            if (products.isEmpty()) {
                Toast.makeText(this@CustomerLedgerActivity,
                    "No products in inventory", Toast.LENGTH_SHORT).show()
                return@launch
            }

            val pickerView = LayoutInflater.from(this@CustomerLedgerActivity)
                .inflate(R.layout.dialog_pick_product, null)
            val spinner   = pickerView.findViewById<Spinner>(R.id.spinner_products)
            val etQty     = pickerView.findViewById<TextInputEditText>(R.id.et_quantity)
            val tvUnitHint = pickerView.findViewById<TextView>(R.id.tv_unit_hint)

            val labels = products.map { "${it.name} — ${SharedPrefHelper.getCurrencySymbol(this@CustomerLedgerActivity)} ${it.pricePerUnit}/${it.unit} [${ProductViewModel.formatStock(it.stock, it.unit)} left]" }
            spinner.adapter = ArrayAdapter(this@CustomerLedgerActivity,
                android.R.layout.simple_spinner_dropdown_item, labels)

            spinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
                override fun onItemSelected(p: AdapterView<*>?, v: View?, pos: Int, id: Long) {
                    val p = products[pos]
                    tvUnitHint.text = if (p.unit == "kg") "Quantity in kg (e.g. 0.5 = 500g)" else "Quantity (pieces)"
                    etQty.inputType = if (p.unit == "kg")
                        android.text.InputType.TYPE_CLASS_NUMBER or android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL
                    else
                        android.text.InputType.TYPE_CLASS_NUMBER
                }
                override fun onNothingSelected(p: AdapterView<*>?) {}
            }

            AlertDialog.Builder(this@CustomerLedgerActivity, R.style.CustomDialogTheme)
                .setTitle("Pick Product")
                .setView(pickerView)
                .setPositiveButton("Add to Cart") { _, _ ->
                    val product = products[spinner.selectedItemPosition]
                    val qty     = etQty.text.toString().toDoubleOrNull()
                    if (qty == null || qty <= 0) {
                        Toast.makeText(this@CustomerLedgerActivity, "Enter valid quantity", Toast.LENGTH_SHORT).show()
                        return@setPositiveButton
                    }
                    if (qty > product.stock) {
                        Toast.makeText(this@CustomerLedgerActivity,
                            "⚠️ Only ${ProductViewModel.formatStock(product.stock, product.unit)} in stock",
                            Toast.LENGTH_SHORT).show()
                        // We show a warning but still allow it (per the spec)
                    }
                    cartItems.add(LedgerViewModel.CartItem(
                        productId    = product.id,
                        productName  = product.name,
                        pricePerUnit = product.pricePerUnit,
                        quantity     = qty,
                        unit         = product.unit
                    ))
                    cartAdapter.notifyItemInserted(cartItems.size - 1)
                    updateCartTotal(cartItems, tvTotal, cbManual, etManual)
                }
                .setNegativeButton("Cancel", null)
                .show()
        }
    }

    private fun updateCartTotal(
        items: List<LedgerViewModel.CartItem>,
        tvTotal: TextView,
        cbManual: android.widget.CheckBox,
        etManual: TextInputEditText
    ) {
        val total = items.sumOf { it.quantity * it.pricePerUnit }
        val currency = SharedPrefHelper.getCurrencySymbol(this)
        tvTotal.text = "Auto total: $currency ${String.format("%,.2f", total)}"
        if (!cbManual.isChecked) etManual.setText(String.format("%.2f", total))
    }

    // ── Payment dialog ────────────────────────────────────────────────────────

    private fun showPartialPaymentDialog(entry: LedgerEntryEntity) {
        val dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_ledger_entry, null)
        val tilAmount = dialogView.findViewById<com.google.android.material.textfield.TextInputLayout>(R.id.til_amount)
        val etAmount = dialogView.findViewById<TextInputEditText>(R.id.et_amount)
        val etNote   = dialogView.findViewById<TextInputEditText>(R.id.et_note)
        
        // Setup UI for partial payment
        dialogView.findViewById<View>(R.id.spinner_entry_type)?.visibility = View.GONE
        dialogView.findViewById<View>(R.id.layout_deadline)?.visibility    = View.GONE
        dialogView.findViewById<View>(R.id.btn_pick_date)?.visibility      = View.GONE
        dialogView.findViewById<TextView>(R.id.tv_date)?.visibility        = View.GONE
        
        val remaining = entry.amount - entry.paidAmount
        tilAmount.hint = "Amount (Max ${String.format("%.2f", remaining)})"
        etNote.setText("Payment for order on ${com.smartkhaata.utils.JsonHelper.formatDateOnly(entry.dateMillis)}")

        AlertDialog.Builder(this, R.style.CustomDialogTheme)
            .setTitle("Pay towards this order")
            .setView(dialogView)
            .setPositiveButton("Pay") { _, _ ->
                val amount = etAmount.text.toString().toDoubleOrNull()
                if (amount == null || amount <= 0 || amount > remaining) {
                    Toast.makeText(this, "Enter a valid amount (up to ${String.format("%.2f", remaining)})", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }
                viewModel.payTowardsEntry(entry, amount)
                Toast.makeText(this, "Payment applied to order", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun showPaymentDialog() {
        val dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_ledger_entry, null)
        val etAmount = dialogView.findViewById<TextInputEditText>(R.id.et_amount)
        val etNote   = dialogView.findViewById<TextInputEditText>(R.id.et_note)
        val tvDate   = dialogView.findViewById<TextView>(R.id.tv_date)
        val btnDate  = dialogView.findViewById<Button>(R.id.btn_pick_date)

        // Hide borrow-specific fields
        dialogView.findViewById<View>(R.id.spinner_entry_type)?.visibility = View.GONE
        dialogView.findViewById<View>(R.id.layout_deadline)?.visibility    = View.GONE

        var dateMs = System.currentTimeMillis()
        tvDate.text = JsonHelper.formatDate(dateMs)
        btnDate.setOnClickListener {
            val c = Calendar.getInstance()
            DatePickerDialog(this, { _, y, m, d ->
                c.set(y, m, d); dateMs = c.timeInMillis; tvDate.text = JsonHelper.formatDate(dateMs)
            }, c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH)).show()
        }

        AlertDialog.Builder(this, R.style.CustomDialogTheme)
            .setTitle("Record Payment Received")
            .setView(dialogView)
            .setPositiveButton("Save") { _, _ ->
                val amount = etAmount.text.toString().toDoubleOrNull()
                if (amount == null || amount <= 0) {
                    Toast.makeText(this, "Enter a valid amount", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }
                val ownerName = supportActionBar?.title?.toString() ?: ""
                viewModel.addPaymentEntry("customer", customerId, ownerName, amount,
                    etNote.text.toString().trim(), dateMs)
                Toast.makeText(this, "Payment recorded", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    // ── Delete ────────────────────────────────────────────────────────────────

    private fun confirmDelete(entry: LedgerEntryEntity) {
        if (entry.entryType == "borrow" && entry.status == "pending") {
            AlertDialog.Builder(this, R.style.CustomDialogTheme)
                .setTitle("Cannot Delete")
                .setMessage("This borrowing entry is still pending. It must be settled before it can be deleted.")
                .setPositiveButton("OK", null)
                .show()
            return
        }

        val warningMsg = if (entry.entryType == "borrow")
            "Stock will be restored for all items in this entry."
        else
            "This payment record will be removed."

        AlertDialog.Builder(this, R.style.CustomDialogTheme)
            .setTitle("Delete Entry")
            .setMessage("$warningMsg Balance will be recalculated.")
            .setPositiveButton("Delete") { _, _ ->
                NotificationHelper.cancelReminder(this, entry.id)
                viewModel.deleteEntry(entry)
                Toast.makeText(this, "Entry deleted", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("Cancel", null).show()
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        if (item.itemId == android.R.id.home) { finish(); return true }
        return super.onOptionsItemSelected(item)
    }
}