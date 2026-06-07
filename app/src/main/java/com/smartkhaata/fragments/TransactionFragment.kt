package com.smartkhaata.fragments

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import com.smartkhaata.adapters.LedgerEntryAdapter
import com.smartkhaata.databinding.FragmentTransactionBinding
import com.smartkhaata.room.relations.LedgerEntryWithItems
import com.smartkhaata.utils.SharedPrefHelper
import com.smartkhaata.viewmodels.LedgerViewModel
import kotlinx.coroutines.launch

/**
 * TransactionFragment now shows ALL ledger entries (borrows + payments)
 * across all customers and suppliers — a global activity feed.
 * Adding new entries is done from within each individual Khata screen.
 */
class TransactionFragment : Fragment() {

    private var _b: FragmentTransactionBinding? = null
    private val b get() = _b!!
    
    private val viewModel: LedgerViewModel by viewModels()
    private lateinit var adapter: LedgerEntryAdapter
    private var currentFilter = "all"
    private var allEntries = listOf<LedgerEntryWithItems>()

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View {
        _b = FragmentTransactionBinding.inflate(inflater, container, false)
        return b.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        setupRecyclerView()
        setupFilters()
        observeTransactions()
        // Hide the FAB — entries are added from each Khata screen
        b.fabAddTransaction.visibility = View.GONE
    }

    private fun setupRecyclerView() {
        adapter = LedgerEntryAdapter(
            currency = SharedPrefHelper.getCurrencySymbol(requireContext()),
            onDelete = { /* read-only view here; deletion is inside Khata screen */ },
            onPay    = { /* read-only view here */ }
        )
        b.rvTransactions.layoutManager = LinearLayoutManager(requireContext())
        b.rvTransactions.adapter = adapter
    }

    private fun setupFilters() {
        b.etSearch.addTextChangedListener(object : android.text.TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                applyFilter()
            }
            override fun afterTextChanged(s: android.text.Editable?) {}
        })

        b.chipAll.setOnClickListener      { currentFilter = "all";      applyFilter() }
        b.chipCustomer.setOnClickListener { currentFilter = "customer"; applyFilter() }
        b.chipSupplier.setOnClickListener { currentFilter = "supplier"; applyFilter() }
        b.chipPending.setOnClickListener  { currentFilter = "pending";  applyFilter() }
        b.chipPaid.setOnClickListener     { currentFilter = "paid";     applyFilter() }
    }

    private fun observeTransactions() {
        viewLifecycleOwner.lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.allEntriesWithItems.collect { entries ->
                    allEntries = entries
                    applyFilter()
                }
            }
        }
    }

    private fun applyFilter() {
        val query = b.etSearch.text.toString().lowercase().trim()
        
        val filtered = allEntries.filter { entry ->
            val matchesFilter = when (currentFilter) {
                "customer" -> entry.entry.ownerType == "customer"
                "supplier" -> entry.entry.ownerType == "supplier"
                "pending"  -> entry.entry.entryType == "borrow" && entry.entry.status == "pending"
                "paid"     -> entry.entry.entryType == "payment"
                else       -> true
            }
            
            val matchesSearch = entry.entry.ownerName.lowercase().contains(query) ||
                                entry.entry.note.lowercase().contains(query)
            
            matchesFilter && matchesSearch
        }

        adapter.submitEntriesWithItems(filtered)
        b.tvEmpty.visibility       = if (filtered.isEmpty()) View.VISIBLE else View.GONE
        b.rvTransactions.visibility = if (filtered.isEmpty()) View.GONE   else View.VISIBLE
    }

    override fun onDestroyView() { super.onDestroyView(); _b = null }
}
