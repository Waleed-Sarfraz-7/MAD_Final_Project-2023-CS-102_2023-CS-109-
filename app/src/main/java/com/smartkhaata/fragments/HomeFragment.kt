package com.smartkhaata.fragments

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.smartkhaata.activities.MainActivity
import com.smartkhaata.databinding.FragmentHomeBinding
import com.smartkhaata.room.AppDatabase
import com.smartkhaata.utils.JsonHelper
import com.smartkhaata.utils.SharedPrefHelper
import kotlinx.coroutines.launch
import java.util.Calendar

class HomeFragment : Fragment() {

    private var _b: FragmentHomeBinding? = null
    private val b get() = _b!!

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, s: Bundle?): View {
        _b = FragmentHomeBinding.inflate(inflater, container, false)
        return b.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        loadDashboard()
        setupCardClicks()
    }

    override fun onResume() { super.onResume(); loadDashboard() }

    private fun loadDashboard() {
        val ctx = requireContext()
        val cur = SharedPrefHelper.getCurrencySymbol(ctx)

        viewLifecycleOwner.lifecycleScope.launch {
            val db = AppDatabase.getInstance(ctx)
            
            val receivable = db.ledgerDao().getTotalReceivable()
            val payable = db.ledgerDao().getTotalPayable()
            
            b.tvTotalReceivable.text = JsonHelper.formatCurrency(receivable, cur)
            b.tvTotalPayable.text    = JsonHelper.formatCurrency(payable, cur)
            
            val customerCount = db.customerDao().getAllCustomersOnce().size
            val supplierCount = db.supplierDao().getAllSuppliersOnce().size
            val productCount = db.productDao().getAllProductsOnce().size
            
            b.tvCustomerCount.text   = customerCount.toString()
            b.tvSupplierCount.text   = supplierCount.toString()
            b.tvProductCount.text    = productCount.toString()

            // Calculate start and end of today
            val calendar = Calendar.getInstance()
            calendar.set(Calendar.HOUR_OF_DAY, 0)
            calendar.set(Calendar.MINUTE, 0)
            calendar.set(Calendar.SECOND, 0)
            calendar.set(Calendar.MILLISECOND, 0)
            val startOfToday = calendar.timeInMillis
            val endOfToday = startOfToday + 24 * 60 * 60 * 1000 - 1

            val todaySalesList = db.saleDao().getSalesInRangeOnce(startOfToday, endOfToday)
            val todaySales = todaySalesList.sumOf { it.totalAmount }
            b.tvTodaySales.text = JsonHelper.formatCurrency(todaySales, cur)

            val pendingCount = db.ledgerDao().getPendingBorrowsWithDeadlinesList().size
            b.tvTransactionCount.text = pendingCount.toString()

            val approvalCount = db.pendingApprovalDao().getAllPendingApprovalsOnce().size
            b.tvApprovalCount.text = "$approvalCount Pending"

            val threshold = SharedPrefHelper.getLowStockThreshold(ctx).toDouble()
            val lowStock = db.productDao().getAllProductsOnce().filter { it.stock <= threshold }
            b.cardLowStock.visibility = if (lowStock.isNotEmpty()) View.VISIBLE else View.GONE
            if (lowStock.isNotEmpty())
                b.tvLowStockMsg.text = "⚠ ${lowStock.size} product(s) low on stock: ${lowStock.joinToString(", ") { it.name }}"
        }
    }

    private fun setupCardClicks() {
        val m = requireActivity() as MainActivity
        val isWorker = SharedPrefHelper.getUserRole(requireContext()) == "worker"

        b.cardCustomers.setOnClickListener    { m.loadFragment(CustomerFragment(),    "Customers") }
        b.cardSuppliers.setOnClickListener    { m.loadFragment(SupplierFragment(),    "Suppliers") }
        b.cardProducts.setOnClickListener     { m.loadFragment(ProductFragment(),     "Products") }
        b.cardTransactions.setOnClickListener { m.loadFragment(SalesFragment(),       "Daily Sales") }
        
        if (isWorker) {
            b.cardReports.visibility = View.GONE
            b.cardSettings.visibility = View.GONE
            b.cardWorkers.visibility = View.GONE
            b.cardApprovals.visibility = View.GONE
        } else {
            b.cardReports.setOnClickListener      { m.loadFragment(ReportFragment(),      "Reports") }
            b.cardSettings.setOnClickListener     { m.loadFragment(SettingsFragment(),    "Settings") }
            b.cardWorkers.setOnClickListener      { m.loadFragment(WorkerFragment(),      "Manage Workers") }
            b.cardApprovals.setOnClickListener    { m.loadFragment(ApprovalsFragment(),    "Pending Approvals") }
        }
    }

    override fun onDestroyView() { super.onDestroyView(); _b = null }
}
