package com.smartkhaata.adapters

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.smartkhaata.databinding.ItemSaleBinding
import com.smartkhaata.room.relations.SaleWithItems
import com.smartkhaata.utils.JsonHelper
import com.smartkhaata.viewmodels.ProductViewModel

class SaleAdapter(
    private val currency: String
) : ListAdapter<SaleWithItems, SaleAdapter.VH>(Diff()) {

    inner class VH(val b: ItemSaleBinding) : RecyclerView.ViewHolder(b.root) {
        fun bind(si: SaleWithItems) {
            val sale = si.sale
            val items = si.items

            // Display customer name if available
            b.tvItemName.text = if (sale.customerName.isNotEmpty()) {
                "${sale.customerName} (${sale.paymentMethod.replaceFirstChar { it.uppercase() }})"
            } else {
                "Walk-in (${sale.paymentMethod.replaceFirstChar { it.uppercase() }})"
            }

            // Summary of items
            val itemSummary = items.joinToString(", ") { it.productName }
            b.tvNote.text = itemSummary
            b.tvNote.visibility = if (itemSummary.isEmpty()) View.GONE else View.VISIBLE

            // Qty display — for multiple items, show count
            if (items.size == 1) {
                val item = items[0]
                b.tvQtyPrice.text = "${ProductViewModel.formatQuantity(item.quantity, item.unit)} × $currency ${String.format("%,.2f", item.pricePerUnit)}"
            } else {
                b.tvQtyPrice.text = "${items.size} items"
            }

            b.tvTotal.text = "$currency ${String.format("%,.2f", sale.totalAmount)}"
            b.tvDate.text  = JsonHelper.formatDate(sale.dateMillis)

            // In the new flow, we hide delete button from history to prevent stock desync
            // (Standard practice: void sales via a separate transaction, but for this MVP we just hide it)
            b.btnDelete.visibility = View.GONE
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        VH(ItemSaleBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: VH, position: Int) = holder.bind(getItem(position))

    class Diff : DiffUtil.ItemCallback<SaleWithItems>() {
        override fun areItemsTheSame(o: SaleWithItems, n: SaleWithItems) = o.sale.id == n.sale.id
        override fun areContentsTheSame(o: SaleWithItems, n: SaleWithItems) = o == n
    }
}
