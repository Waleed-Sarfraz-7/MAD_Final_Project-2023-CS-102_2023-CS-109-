package com.smartkhaata.adapters

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.smartkhaata.R
import com.smartkhaata.databinding.ItemSupplierBinding
import com.smartkhaata.room.relations.SupplierWithBalance
import coil.load

class SupplierAdapter(
    private val onEdit: (SupplierWithBalance) -> Unit,
    private val onDelete: (SupplierWithBalance) -> Unit,
    private val onOpen: (SupplierWithBalance) -> Unit,
    private val currencySymbol: String,
    private val isWorker: Boolean = false
) : ListAdapter<SupplierWithBalance, SupplierAdapter.VH>(Diff()) {

    inner class VH(val b: ItemSupplierBinding) : RecyclerView.ViewHolder(b.root) {
        fun bind(s: SupplierWithBalance) {
            b.tvName.text    = s.name
            b.tvPhone.text   = s.phone
            b.tvAddress.text = s.address.ifEmpty { "No address" }
            b.tvBalance.text = "$currencySymbol ${String.format("%,.2f", s.balance)}"
            b.tvInitials.text = s.name.split(" ").mapNotNull { it.firstOrNull()?.uppercaseChar() }.take(2).joinToString("")

            if (!s.photoUri.isNullOrEmpty()) {
                b.ivSupplierPhoto.visibility = android.view.View.VISIBLE
                b.ivSupplierPhoto.load(s.photoUri)
            } else {
                b.ivSupplierPhoto.visibility = android.view.View.GONE
            }

            val ctx = b.root.context
            if (s.balance > 0) {
                b.tvBalance.setTextColor(ContextCompat.getColor(ctx, R.color.colorError))
                b.tvBalanceLabel.text = "We Owe"
            } else {
                b.tvBalance.setTextColor(ContextCompat.getColor(ctx, R.color.colorSuccess))
                b.tvBalanceLabel.text = "Settled"
            }

            b.btnEdit.visibility = if (isWorker) android.view.View.GONE else android.view.View.VISIBLE
            b.btnDelete.visibility = if (isWorker) android.view.View.GONE else android.view.View.VISIBLE

            b.root.setOnClickListener        { onOpen(s) }
            b.btnOpenLedger.setOnClickListener { onOpen(s) }
            b.btnEdit.setOnClickListener     { onEdit(s) }
            b.btnDelete.setOnClickListener   { onDelete(s) }
        }
    }

    override fun onCreateViewHolder(p: ViewGroup, v: Int) =
        VH(ItemSupplierBinding.inflate(LayoutInflater.from(p.context), p, false))

    override fun onBindViewHolder(h: VH, pos: Int) = h.bind(getItem(pos))

    class Diff : DiffUtil.ItemCallback<SupplierWithBalance>() {
        override fun areItemsTheSame(o: SupplierWithBalance, n: SupplierWithBalance) = o.id == n.id
        override fun areContentsTheSame(o: SupplierWithBalance, n: SupplierWithBalance) = o == n
    }
}
