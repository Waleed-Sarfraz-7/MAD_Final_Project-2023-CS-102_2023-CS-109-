package com.smartkhaata.adapters

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.smartkhaata.databinding.ItemCartLineBinding
import com.smartkhaata.viewmodels.ProductViewModel
import com.smartkhaata.viewmodels.SalesViewModel

class SaleCartAdapter(
    private val items: MutableList<SalesViewModel.CartItem>,
    private val onRemove: (Int) -> Unit
) : RecyclerView.Adapter<SaleCartAdapter.ViewHolder>() {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemCartLineBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(items[position], position)
    }

    override fun getItemCount() = items.size

    inner class ViewHolder(private val binding: ItemCartLineBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(item: SalesViewModel.CartItem, position: Int) {
            val qty      = ProductViewModel.formatQuantity(item.quantity, item.unit)
            val lineTotal = item.quantity * item.pricePerUnit

            binding.tvCartItemName.text     = item.productName
            binding.tvCartItemQty.text      = qty
            binding.tvCartItemPrice.text    = "@${item.pricePerUnit}/${item.unit}"
            binding.tvCartItemSubtotal.text = "= ${String.format("%.2f", lineTotal)}"

            binding.btnRemoveItem.setOnClickListener { onRemove(position) }
        }
    }
}
