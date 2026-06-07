// app/src/main/java/com/smartkhaata/adapters/LedgerEntryAdapter.kt
package com.smartkhaata.adapters

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.smartkhaata.R
import com.smartkhaata.databinding.ItemLedgerEntryBinding
import com.smartkhaata.room.entities.LedgerEntryEntity
import com.smartkhaata.room.relations.LedgerEntryWithItems
import com.smartkhaata.utils.JsonHelper
import com.smartkhaata.viewmodels.ProductViewModel

class LedgerEntryAdapter(
    private val currency: String,
    private val onDelete: (LedgerEntryEntity) -> Unit,
    private val onPay: (LedgerEntryEntity) -> Unit,
    private val onSettle: ((LedgerEntryEntity) -> Unit)? = null
) : ListAdapter<LedgerEntryWithItems, LedgerEntryAdapter.ViewHolder>(DIFF_CALLBACK) {

    fun submitEntriesWithItems(list: List<LedgerEntryWithItems>) = submitList(list)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemLedgerEntryBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class ViewHolder(private val binding: ItemLedgerEntryBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(entryWithItems: LedgerEntryWithItems) {
            val entry = entryWithItems.entry
            val items = entryWithItems.items
            val ctx   = binding.root.context

            // Entry type label + colour
            val isBorrow = entry.entryType == "borrow"
            binding.tvEntryType.text = if (isBorrow) "Borrowed" else "Payment"
            binding.tvEntryType.setTextColor(
                ContextCompat.getColor(ctx, if (isBorrow) R.color.colorError else R.color.colorSuccess)
            )

            // Amount
            val amountColor = ContextCompat.getColor(ctx, if (isBorrow) R.color.colorError else R.color.colorSuccess)
            binding.tvAmount.text = "$currency ${String.format("%,.2f", entry.amount)}"
            binding.tvAmount.setTextColor(amountColor)

            if (entry.isManualAmount && isBorrow) {
                binding.tvManualBadge.visibility = View.VISIBLE
            } else {
                binding.tvManualBadge.visibility = View.GONE
            }

            // Date
            binding.tvDate.text = JsonHelper.formatDate(entry.dateMillis)

            // Note
            binding.tvNote.text = entry.note
            binding.tvNote.visibility = if (entry.note.isEmpty()) View.GONE else View.VISIBLE

            // Deadline
            if (entry.deadline > 0) {
                binding.tvDeadline.text = "⏰ Due: ${JsonHelper.formatDateOnly(entry.deadline)}"
                binding.tvDeadline.visibility = View.VISIBLE
            } else {
                binding.tvDeadline.visibility = View.GONE
            }

            // Item breakdown — only for borrow entries
            if (isBorrow && items.isNotEmpty()) {
                val sb = StringBuilder()
                for (item in items) {
                    val qty    = ProductViewModel.formatQuantity(item.quantity, item.unit)
                    val line   = "${item.productName}  ×  $qty  @  $currency${item.pricePerUnit}  =  $currency${String.format("%.2f", item.quantity * item.pricePerUnit)}"
                    sb.appendLine(line)
                }
                binding.tvItemBreakdown.text = sb.toString().trimEnd()
                binding.tvItemBreakdown.visibility = View.VISIBLE
                binding.dividerItems.visibility    = View.VISIBLE
            } else {
                binding.tvItemBreakdown.visibility = View.GONE
                binding.dividerItems.visibility    = View.GONE
            }

            // Status badge
            val pendingAmount = entry.amount - entry.paidAmount
            if (isBorrow && entry.status == "pending" && entry.paidAmount > 0) {
                binding.tvStatus.text = "Pending: $currency ${String.format("%,.2f", pendingAmount)}"
            } else {
                binding.tvStatus.text = entry.status.replaceFirstChar { it.uppercase() }
            }
            
            binding.tvStatus.setTextColor(
                ContextCompat.getColor(ctx,
                    if (entry.status == "settled") R.color.colorSuccess else R.color.colorWarning)
            )

            if (entry.entryType == "borrow" && entry.status == "pending") {
                binding.btnPay.visibility = View.VISIBLE
                binding.btnPay.setOnClickListener { onPay(entry) }
                if (onSettle != null) {
                    binding.tvStatus.setOnClickListener { onSettle?.invoke(entry) }
                } else {
                    binding.tvStatus.setOnClickListener(null)
                }
            } else {
                binding.btnPay.visibility = View.GONE
                binding.tvStatus.setOnClickListener(null)
            }

            binding.btnDelete.setOnClickListener { onDelete(entry) }
        }
    }

    companion object {
        private val DIFF_CALLBACK = object : DiffUtil.ItemCallback<LedgerEntryWithItems>() {
            override fun areItemsTheSame(old: LedgerEntryWithItems, new: LedgerEntryWithItems) =
                old.entry.id == new.entry.id
            override fun areContentsTheSame(old: LedgerEntryWithItems, new: LedgerEntryWithItems) =
                old == new
        }
    }
}