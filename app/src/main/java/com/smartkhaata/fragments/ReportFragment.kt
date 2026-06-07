package com.smartkhaata.fragments

import android.graphics.Color
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.github.mikephil.charting.components.XAxis
import com.github.mikephil.charting.data.*
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter
import com.smartkhaata.databinding.FragmentReportBinding
import com.smartkhaata.room.AppDatabase
import com.smartkhaata.room.entities.LedgerEntryEntity
import com.smartkhaata.room.entities.SaleEntity
import com.smartkhaata.room.relations.CustomerWithBalance
import com.smartkhaata.room.relations.SupplierWithBalance
import com.smartkhaata.utils.SharedPrefHelper
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

class ReportFragment : Fragment() {

    private var _b: FragmentReportBinding? = null
    private val b get() = _b!!

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View {
        _b = FragmentReportBinding.inflate(inflater, container, false)
        return b.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        refreshAll()
    }

    override fun onResume() { super.onResume(); refreshAll() }

    private fun refreshAll() {
        val ctx = requireContext()
        val cur = SharedPrefHelper.getCurrencySymbol(ctx)

        viewLifecycleOwner.lifecycleScope.launch {
            val db = AppDatabase.getInstance(ctx)

            val totalReceivable = db.ledgerDao().getTotalReceivable()
            val totalPayable = db.ledgerDao().getTotalPayable()
            val entries = db.ledgerDao().getAllEntriesOnce()
            val sales = db.saleDao().getAllSalesOnce()

            val customersWithBalance = db.customerDao().getAllCustomersWithBalanceOnce()
            val suppliersWithBalance = db.supplierDao().getAllSuppliersWithBalanceOnce()
            val saleItems = db.saleDao().getAllSaleItemsOnce()

            setupSummary(cur, totalReceivable, totalPayable, entries, sales)
            setupCustomerChart(customersWithBalance)
            setupSupplierChart(suppliersWithBalance)
            setupRevenueTrendChart(sales)
            setupPaymentMethodChart(sales)
            setupTopProductsChart(saleItems)
            setupMonthlyChart(entries, sales)
        }
    }

    private fun setupSummary(
        cur: String, 
        totalReceivable: Double, 
        totalPayable: Double, 
        entries: List<LedgerEntryEntity>, 
        sales: List<SaleEntity>
    ) {
        b.tvTotalReceivable.text =
            "Total Receivable: $cur ${String.format("%,.2f", totalReceivable)}"
        b.tvTotalPayable.text =
            "Total Payable: $cur ${String.format("%,.2f", totalPayable)}"

        // "Pending" = outstanding borrows
        val pendingAmt = entries
            .filter { it.entryType == "borrow" }
            .sumOf { it.amount }
        val paidAmt = entries
            .filter { it.entryType == "payment" }
            .sumOf { it.amount }

        b.tvPendingTotal.text = "Outstanding Udhar: $cur ${String.format("%,.2f", pendingAmt)}"
        b.tvPaidTotal.text    = "Total Collected: $cur ${String.format("%,.2f", paidAmt)}"
    }

    private fun setupCustomerChart(data: List<CustomerWithBalance>) {
        val filteredData = data
            .filter { it.balance > 0 }
            .sortedByDescending { it.balance }
            .take(6)

        if (filteredData.isEmpty()) {
            b.chartCustomers.visibility    = View.GONE
            b.tvNoCustomerData.visibility  = View.VISIBLE
            return
        }
        b.chartCustomers.visibility   = View.VISIBLE
        b.tvNoCustomerData.visibility = View.GONE

        val entries = filteredData.mapIndexed { i, c -> BarEntry(i.toFloat(), c.balance.toFloat()) }
        val labels  = filteredData.map { it.name.take(8) }
        val ds = BarDataSet(entries, "Customer Balances").apply {
            colors = listOf(
                0xFF1B5E20.toInt(), 0xFF2E7D32.toInt(), 0xFF388E3C.toInt(),
                0xFF43A047.toInt(), 0xFF4CAF50.toInt(), 0xFF66BB6A.toInt()
            )
            valueTextColor = Color.DKGRAY
            valueTextSize  = 10f
        }
        b.chartCustomers.apply {
            setData(BarData(ds))
            xAxis.valueFormatter = IndexAxisValueFormatter(labels)
            xAxis.position       = XAxis.XAxisPosition.BOTTOM
            xAxis.granularity    = 1f
            xAxis.textColor      = Color.DKGRAY
            axisLeft.textColor   = Color.DKGRAY
            axisRight.isEnabled  = false
            legend.textColor     = Color.DKGRAY
            description.isEnabled = false
            setFitBars(true)
            animateY(800)
            invalidate()
        }
    }

    private fun setupSupplierChart(data: List<SupplierWithBalance>) {
        val filteredData = data
            .filter { it.balance > 0 }
            .sortedByDescending { it.balance }
            .take(6)

        if (filteredData.isEmpty()) {
            b.chartSuppliers.visibility   = View.GONE
            b.tvNoSupplierData.visibility = View.VISIBLE
            return
        }
        b.chartSuppliers.visibility   = View.VISIBLE
        b.tvNoSupplierData.visibility = View.GONE

        val entries = filteredData.mapIndexed { i, s -> BarEntry(i.toFloat(), s.balance.toFloat()) }
        val labels  = filteredData.map { it.name.take(8) }
        val ds = BarDataSet(entries, "Supplier Balances").apply {
            colors = listOf(
                0xFFB71C1C.toInt(), 0xFFC62828.toInt(), 0xFFD32F2F.toInt(),
                0xFFE53935.toInt(), 0xFFF44336.toInt(), 0xFFEF5350.toInt()
            )
            valueTextColor = Color.DKGRAY
            valueTextSize  = 10f
        }
        b.chartSuppliers.apply {
            setData(BarData(ds))
            xAxis.valueFormatter = IndexAxisValueFormatter(labels)
            xAxis.position       = XAxis.XAxisPosition.BOTTOM
            xAxis.granularity    = 1f
            xAxis.textColor      = Color.DKGRAY
            axisLeft.textColor   = Color.DKGRAY
            axisRight.isEnabled  = false
            legend.textColor     = Color.DKGRAY
            description.isEnabled = false
            setFitBars(true)
            animateY(800)
            invalidate()
        }
    }

    private fun setupRevenueTrendChart(sales: List<SaleEntity>) {
        if (sales.isEmpty()) {
            b.chartRevenueTrend.visibility = View.GONE
            b.tvNoRevenueData.visibility = View.VISIBLE
            return
        }
        b.chartRevenueTrend.visibility = View.VISIBLE
        b.tvNoRevenueData.visibility = View.GONE

        val sdf = SimpleDateFormat("dd/MM", Locale.getDefault())
        val cal = Calendar.getInstance()
        
        // Last 7 days
        val days = (6 downTo 0).map { offset ->
            cal.timeInMillis = System.currentTimeMillis()
            cal.add(Calendar.DAY_OF_YEAR, -offset)
            sdf.format(cal.time)
        }
        
        val totals = days.associateWith { 0.0 }.toMutableMap()
        sales.forEach { s ->
            val day = sdf.format(Date(s.dateMillis))
            if (totals.containsKey(day)) {
                totals[day] = (totals[day] ?: 0.0) + s.totalAmount
            }
        }

        val entries = days.mapIndexed { i, d -> Entry(i.toFloat(), totals[d]?.toFloat() ?: 0f) }
        val ds = LineDataSet(entries, "Revenue").apply {
            color = 0xFFE65100.toInt()
            setCircleColor(0xFFE65100.toInt())
            lineWidth = 2f
            setDrawFilled(true)
            fillColor = 0xFFFFCC80.toInt()
            mode = LineDataSet.Mode.CUBIC_BEZIER
        }

        b.chartRevenueTrend.apply {
            setData(LineData(ds))
            xAxis.valueFormatter = IndexAxisValueFormatter(days)
            xAxis.position = XAxis.XAxisPosition.BOTTOM
            axisRight.isEnabled = false
            description.isEnabled = false
            animateX(800)
            invalidate()
        }
    }

    private fun setupPaymentMethodChart(sales: List<SaleEntity>) {
        val cash = sales.filter { it.paymentMethod == "cash" }.sumOf { it.totalAmount }
        val credit = sales.filter { it.paymentMethod == "credit" }.sumOf { it.totalAmount }

        if (cash == 0.0 && credit == 0.0) {
            b.chartPaymentMethods.visibility = View.GONE
            return
        }
        b.chartPaymentMethods.visibility = View.VISIBLE

        val entries = listOf(
            PieEntry(cash.toFloat(), "Cash"),
            PieEntry(credit.toFloat(), "Credit")
        )

        val ds = PieDataSet(entries, "").apply {
            colors = listOf(0xFF4CAF50.toInt(), 0xFFF44336.toInt())
            valueTextColor = Color.WHITE
            valueTextSize = 12f
        }

        b.chartPaymentMethods.apply {
            setData(PieData(ds))
            description.isEnabled = false
            centerText = "Sales Split"
            animateY(800)
            invalidate()
        }
    }

    private fun setupTopProductsChart(items: List<com.smartkhaata.room.entities.SaleItemEntity>) {
        val topProducts = items.groupBy { it.productName }
            .mapValues { entry -> entry.value.sumOf { it.quantity } }
            .toList()
            .sortedByDescending { it.second }
            .take(5)
            .reversed() // For horizontal bar chart display order

        if (topProducts.isEmpty()) {
            b.chartTopProducts.visibility = View.GONE
            b.tvNoTopProducts.visibility = View.VISIBLE
            return
        }
        b.chartTopProducts.visibility = View.VISIBLE
        b.tvNoTopProducts.visibility = View.GONE

        val entries = topProducts.mapIndexed { i, p -> BarEntry(i.toFloat(), p.second.toFloat()) }
        val labels = topProducts.map { it.first }

        val ds = BarDataSet(entries, "Qty Sold").apply {
            color = 0xFFBF360C.toInt()
            valueTextSize = 10f
        }

        b.chartTopProducts.apply {
            setData(BarData(ds))
            xAxis.valueFormatter = IndexAxisValueFormatter(labels)
            xAxis.position = XAxis.XAxisPosition.BOTTOM
            axisRight.isEnabled = false
            description.isEnabled = false
            animateY(800)
            invalidate()
        }
    }

    private fun setupMonthlyChart(entries: List<LedgerEntryEntity>, sales: List<SaleEntity>) {
        if (entries.isEmpty() && sales.isEmpty()) {
            b.chartMonthly.visibility    = View.GONE
            b.tvNoMonthlyData.visibility = View.VISIBLE
            return
        }

        val sdf = SimpleDateFormat("MMM", Locale.getDefault())
        val cal = Calendar.getInstance()

        // Build last-6-months label list
        val months = (5 downTo 0).map { offset ->
            cal.timeInMillis = System.currentTimeMillis()
            cal.add(Calendar.MONTH, -offset)
            sdf.format(cal.time)
        }
        val totals = months.associateWith { 0f }.toMutableMap()

        // Sum ledger entries (borrows = money owed, payments = money received)
        entries.forEach { e ->
            try {
                val month = sdf.format(Date(e.dateMillis))
                if (totals.containsKey(month)) {
                    totals[month] = (totals[month] ?: 0f) + e.amount.toFloat()
                }
            } catch (_: Exception) {}
        }

        // Add sales totals on top
        sales.forEach { s ->
            try {
                val month = sdf.format(Date(s.dateMillis))
                if (totals.containsKey(month)) {
                    totals[month] = (totals[month] ?: 0f) + s.totalAmount.toFloat()
                }
            } catch (_: Exception) {}
        }

        val chartEntries = months.mapIndexed { i, m -> Entry(i.toFloat(), totals[m] ?: 0f) }
        val ds = LineDataSet(chartEntries, "Monthly Activity").apply {
            color              = 0xFF1565C0.toInt()
            lineWidth          = 2.5f
            setCircleColor(0xFF1565C0.toInt())
            circleRadius       = 4f
            valueTextColor     = Color.DKGRAY
            mode               = LineDataSet.Mode.CUBIC_BEZIER
            setDrawFilled(true)
            fillColor          = 0xFF90CAF9.toInt()
            fillAlpha          = 80
        }

        b.chartMonthly.visibility    = View.VISIBLE
        b.tvNoMonthlyData.visibility = View.GONE
        b.chartMonthly.apply {
            setData(LineData(ds))
            xAxis.valueFormatter  = IndexAxisValueFormatter(months)
            xAxis.position        = XAxis.XAxisPosition.BOTTOM
            xAxis.granularity     = 1f
            xAxis.textColor       = Color.DKGRAY
            axisLeft.textColor    = Color.DKGRAY
            axisRight.isEnabled   = false
            legend.textColor      = Color.DKGRAY
            description.isEnabled = false
            animateXY(800, 800)
            invalidate()
        }
    }

    override fun onDestroyView() { super.onDestroyView(); _b = null }
}
