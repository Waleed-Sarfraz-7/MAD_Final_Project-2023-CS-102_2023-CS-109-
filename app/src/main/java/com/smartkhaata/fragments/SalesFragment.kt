// app/src/main/java/com/smartkhaata/fragments/SalesFragment.kt
package com.smartkhaata.fragments

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.*
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.material.textfield.TextInputEditText
import com.smartkhaata.R
import com.smartkhaata.adapters.SaleAdapter
import com.smartkhaata.adapters.SaleCartAdapter
import com.smartkhaata.databinding.FragmentSalesBinding
import com.smartkhaata.room.AppDatabase
import com.smartkhaata.room.entities.CustomerEntity
import com.smartkhaata.room.entities.ProductEntity
import com.smartkhaata.utils.SharedPrefHelper
import com.smartkhaata.viewmodels.ProductViewModel
import com.smartkhaata.viewmodels.SalesViewModel
import androidx.core.content.ContextCompat
import java.util.*
import kotlinx.coroutines.launch

class SalesFragment : Fragment() {

    private var _binding: FragmentSalesBinding? = null
    private val binding get() = _binding!!

    private val viewModel: SalesViewModel by viewModels()
    private lateinit var saleListAdapter: SaleAdapter

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View {
        _binding = FragmentSalesBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        setupSaleList()
        observeSales()
        observeRevenue()
        setupFilters()

        binding.fabNewSale.setOnClickListener { showSaleCartDialog() }
    }

    private fun setupSaleList() {
        saleListAdapter = SaleAdapter(
            currency = SharedPrefHelper.getCurrencySymbol(requireContext())
        )
        binding.rvSales.layoutManager = LinearLayoutManager(requireContext())
        binding.rvSales.adapter = saleListAdapter
    }

    private var allSalesList = listOf<com.smartkhaata.room.relations.SaleWithItems>()
    private var currentFilter = "today"

    private fun setupFilters() {
        binding.etSearch.addTextChangedListener(object : android.text.TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                applyFilters()
            }
            override fun afterTextChanged(s: android.text.Editable?) {}
        })

        binding.chipToday.setOnClickListener {
            currentFilter = "today"
            updateChipStyles()
            applyFilters()
        }
        binding.chipAll.setOnClickListener {
            currentFilter = "all"
            updateChipStyles()
            applyFilters()
        }
    }

    private fun updateChipStyles() {
        val white = ContextCompat.getColor(requireContext(), android.R.color.white)
        val gray = ContextCompat.getColor(requireContext(), R.color.colorTextSecondary)

        binding.chipToday.setChipBackgroundColorResource(if (currentFilter == "today") R.color.colorPrimary else android.R.color.transparent)
        binding.chipToday.setTextColor(if (currentFilter == "today") white else gray)
        
        binding.chipAll.setChipBackgroundColorResource(if (currentFilter == "all") R.color.colorPrimary else android.R.color.transparent)
        binding.chipAll.setTextColor(if (currentFilter == "all") white else gray)
    }

    private fun applyFilters() {
        val query = binding.etSearch.text.toString().lowercase().trim()
        val todayStart = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        val filtered = allSalesList.filter { saleWithItems ->
            val matchesDate = if (currentFilter == "today") {
                saleWithItems.sale.dateMillis >= todayStart
            } else {
                true
            }
            
            val matchesSearch = saleWithItems.sale.customerName.lowercase().contains(query) ||
                                saleWithItems.items.any { it.productName.lowercase().contains(query) }
            
            matchesDate && matchesSearch
        }

        saleListAdapter.submitList(filtered)
        binding.tvEmpty.visibility = if (filtered.isEmpty()) View.VISIBLE else View.GONE
        
        val total = filtered.sumOf { it.sale.totalAmount }
        val currency = SharedPrefHelper.getCurrencySymbol(requireContext())
        binding.tvTotalRevenue.text = "${if (currentFilter == "today") "Today's" else "Total"} Sales: $currency ${String.format("%,.2f", total)}"
    }

    private fun observeSales() {
        viewLifecycleOwner.lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.allSalesWithItems.collect { sales ->
                    allSalesList = sales
                    applyFilters()
                }
            }
        }
    }

    private fun observeRevenue() {
        viewLifecycleOwner.lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.totalRevenue.collect { total ->
                    val currency = SharedPrefHelper.getCurrencySymbol(requireContext())
                    binding.tvTotalRevenue.text = "Total Revenue: $currency ${String.format("%,.2f", total)}"
                }
            }
        }
    }

    // ── New Sale dialog ───────────────────────────────────────────────────────

    /**
     * This is the main sale flow.
     *
     * The dialog has:
     *  - A cart RecyclerView (items the user is selling)
     *  - "Add Item" button → opens [showProductPickerDialog]
     *  - Running total display
     *  - Payment method toggle (Cash / Credit)
     *  - Customer selector (shown only when Credit is selected)
     *  - "Checkout" button → calls viewModel.placeSale(...)
     */
    private fun showSaleCartDialog() {
        val dialogView = LayoutInflater.from(requireContext())
            .inflate(R.layout.dialog_new_sale, null)

        val rvCart           = dialogView.findViewById<androidx.recyclerview.widget.RecyclerView>(R.id.rv_sale_cart)
        val btnAddItem       = dialogView.findViewById<View>(R.id.btn_add_item)
        val tvTotal          = dialogView.findViewById<TextView>(R.id.tv_sale_total)
        val rgPayment        = dialogView.findViewById<RadioGroup>(R.id.rg_payment_method)
        val rbCash           = dialogView.findViewById<RadioButton>(R.id.rb_cash)
        val rbCredit         = dialogView.findViewById<RadioButton>(R.id.rb_credit)
        val layoutCustomer   = dialogView.findViewById<View>(R.id.layout_customer_selector)
        val spinnerCustomer  = dialogView.findViewById<Spinner>(R.id.spinner_customer)
        val tvNoCustomer     = dialogView.findViewById<TextView>(R.id.tv_no_customer_warning)

        // Cart list
        val cartItems = mutableListOf<SalesViewModel.CartItem>()
        lateinit var cartAdapter: SaleCartAdapter
        cartAdapter = SaleCartAdapter(cartItems) { position ->
            cartItems.removeAt(position)
            cartAdapter.notifyItemRemoved(position)
            cartAdapter.notifyItemRangeChanged(position, cartItems.size - position)
            refreshTotal(cartItems, tvTotal)
        }
        rvCart.layoutManager = LinearLayoutManager(requireContext())
        rvCart.adapter = cartAdapter

        // Payment method toggle — show customer picker only for credit
        var customers = listOf<CustomerEntity>()
        rgPayment.setOnCheckedChangeListener { _, checkedId ->
            val isCredit = checkedId == R.id.rb_credit
            layoutCustomer.visibility = if (isCredit) View.VISIBLE else View.GONE
            tvNoCustomer.visibility   = View.GONE
        }

        // Load customers into spinner (needed if credit is selected)
        viewLifecycleOwner.lifecycleScope.launch {
            customers = AppDatabase.getInstance(requireContext())
                .customerDao().getAllCustomersOnce()

            val customerLabels = listOf("— Walk-in / No customer —") +
                    customers.map { "${it.name} (${it.phone})" }
            spinnerCustomer.adapter = ArrayAdapter(
                requireContext(),
                android.R.layout.simple_spinner_dropdown_item,
                customerLabels
            )
        }

        btnAddItem.setOnClickListener {
            showProductPickerDialog(cartItems, cartAdapter, tvTotal)
        }

        // Build the dialog with a custom positive button (to prevent auto-dismiss on error)
        val dialog = AlertDialog.Builder(requireContext(), R.style.CustomDialogTheme)
            .setTitle("New Sale")
            .setView(dialogView)
            .setPositiveButton("Checkout", null)
            .setNegativeButton("Cancel", null)
            .create()

        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {

                // ── Validation ──────────────────────────────────────────────

                if (cartItems.isEmpty()) {
                    Toast.makeText(requireContext(), "Add at least one item to the cart",
                        Toast.LENGTH_SHORT).show()
                    return@setOnClickListener
                }

                val isCredit       = rbCredit.isChecked
                val selectedIndex  = spinnerCustomer.selectedItemPosition  // 0 = walk-in

                // Credit sale must have a customer selected (index 0 = walk-in placeholder)
                if (isCredit && selectedIndex == 0) {
                    tvNoCustomer.visibility = View.VISIBLE
                    tvNoCustomer.text = "⚠️ Select a customer for a credit sale"
                    return@setOnClickListener
                }

                // ── Resolve customer ─────────────────────────────────────────

                // selectedIndex - 1 because index 0 is the "walk-in" placeholder
                val customer: CustomerEntity? =
                    if (isCredit && customers.isNotEmpty())
                        customers.getOrNull(selectedIndex - 1)
                    else null

                val paymentMethod = if (isCredit) "credit" else "cash"

                // ── Place the sale ────────────────────────────────────────────
                //
                // This single call does everything:
                //   1. Inserts SaleEntity into DB
                //   2. Inserts SaleItemEntity rows (line items)
                //   3. Deducts stock for every product sold
                //   4. Logs a TransactionEntity in the audit trail
                //   5. If credit + customer → auto-creates a LedgerEntry borrow
                //      (so it shows up in the customer's khaata automatically)
                //
                viewModel.placeSale(
                    cartItems     = cartItems.toList(),
                    paymentMethod = paymentMethod,
                    customerId    = customer?.id,
                    customerName  = customer?.name ?: ""
                )

                val msg = if (isCredit)
                    "Credit sale saved & added to ${customer?.name}'s khaata"
                else
                    "Sale recorded ✓"
                Toast.makeText(requireContext(), msg, Toast.LENGTH_SHORT).show()
                dialog.dismiss()
            }
        }

        dialog.show()
    }

    // ── Product picker (called from inside the sale dialog) ───────────────────

    /**
     * Shows a product selection sheet.
     * On confirm, adds the chosen product + quantity to [cartItems].
     */
    private fun showProductPickerDialog(
        cartItems: MutableList<SalesViewModel.CartItem>,
        cartAdapter: SaleCartAdapter,
        tvTotal: TextView
    ) {
        viewLifecycleOwner.lifecycleScope.launch {
            val products = AppDatabase.getInstance(requireContext())
                .productDao().getInStockProductsOnce()

            if (products.isEmpty()) {
                Toast.makeText(requireContext(),
                    "No products in inventory. Add products first.",
                    Toast.LENGTH_SHORT).show()
                return@launch
            }

            val pickerView = LayoutInflater.from(requireContext())
                .inflate(R.layout.dialog_pick_product, null)
            val spinner    = pickerView.findViewById<Spinner>(R.id.spinner_products)
            val etQty      = pickerView.findViewById<TextInputEditText>(R.id.et_quantity)
            val tvUnitHint = pickerView.findViewById<TextView>(R.id.tv_unit_hint)
            val tvPricePreview = pickerView.findViewById<TextView>(R.id.tv_price_preview)

            val currency = SharedPrefHelper.getCurrencySymbol(requireContext())

            // Build spinner labels: "Rice — Rs 120/kg [50 kg left]"
            val labels = products.map { p ->
                "${p.name}  —  $currency ${p.pricePerUnit}/${p.unit}  " +
                        "[${ProductViewModel.formatStock(p.stock, p.unit)} left]"
            }
            spinner.adapter = ArrayAdapter(
                requireContext(),
                android.R.layout.simple_spinner_dropdown_item,
                labels
            )

            // When product changes, update the unit hint and input type
            fun onProductSelected(product: ProductEntity) {
                tvUnitHint.text = if (product.unit == "kg")
                    "Quantity in kg  (e.g. 0.5 = 500 g)"
                else
                    "Quantity (number of pieces)"

                etQty.inputType = if (product.unit == "kg")
                    android.text.InputType.TYPE_CLASS_NUMBER or
                            android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL
                else
                    android.text.InputType.TYPE_CLASS_NUMBER

                // Clear old quantity and reset price preview
                etQty.text?.clear()
                tvPricePreview.text = ""
            }

            spinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
                override fun onItemSelected(p: AdapterView<*>?, v: View?, pos: Int, id: Long) {
                    onProductSelected(products[pos])
                }
                override fun onNothingSelected(p: AdapterView<*>?) {}
            }

            // Live price preview as user types quantity
            etQty.addTextChangedListener(object : android.text.TextWatcher {
                override fun afterTextChanged(s: android.text.Editable?) {
                    val product = products[spinner.selectedItemPosition]
                    val qty = s.toString().toDoubleOrNull() ?: return
                    val subtotal = qty * product.pricePerUnit
                    tvPricePreview.text = "$currency ${String.format("%,.2f", subtotal)}"
                }
                override fun beforeTextChanged(s: CharSequence?, st: Int, c: Int, a: Int) {}
                override fun onTextChanged(s: CharSequence?, st: Int, b: Int, c: Int) {}
            })

            onProductSelected(products[0])  // set initial state

            AlertDialog.Builder(requireContext(), R.style.CustomDialogTheme)
                .setTitle("Add Item to Cart")
                .setView(pickerView)
                .setPositiveButton("Add to Cart") { _, _ ->
                    val product = products[spinner.selectedItemPosition]
                    val qty     = etQty.text.toString().toDoubleOrNull()

                    if (qty == null || qty <= 0) {
                        Toast.makeText(requireContext(), "Enter a valid quantity",
                            Toast.LENGTH_SHORT).show()
                        return@setPositiveButton
                    }

                    // Warn if selling more than in stock (but allow it)
                    if (qty > product.stock) {
                        Toast.makeText(
                            requireContext(),
                            "⚠️ Only ${ProductViewModel.formatStock(product.stock, product.unit)} " +
                                    "in stock — proceeding anyway",
                            Toast.LENGTH_LONG
                        ).show()
                    }

                    // Check if this product is already in the cart → merge quantities
                    val existingIndex = cartItems.indexOfFirst { it.productId == product.id }
                    if (existingIndex != -1) {
                        val existing = cartItems[existingIndex]
                        cartItems[existingIndex] = existing.copy(
                            quantity = existing.quantity + qty
                        )
                        cartAdapter.notifyItemChanged(existingIndex)
                    } else {
                        cartItems.add(
                            SalesViewModel.CartItem(
                                productId    = product.id,
                                productName  = product.name,
                                pricePerUnit = product.pricePerUnit,
                                quantity     = qty,
                                unit         = product.unit
                            )
                        )
                        cartAdapter.notifyItemInserted(cartItems.size - 1)
                    }

                    refreshTotal(cartItems, tvTotal)
                }
                .setNegativeButton("Cancel", null)
                .show()
        }
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private fun refreshTotal(items: List<SalesViewModel.CartItem>, tvTotal: TextView) {
        val total    = items.sumOf { it.quantity * it.pricePerUnit }
        val currency = SharedPrefHelper.getCurrencySymbol(requireContext())
        tvTotal.text = "Total: $currency ${String.format("%,.2f", total)}"
    }
}