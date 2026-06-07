// app/src/main/java/com/smartkhaata/adapters/CustomerAdapter.kt
package com.smartkhaata.adapters

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import coil.load
import coil.transform.CircleCropTransformation
import com.smartkhaata.R
import com.smartkhaata.databinding.ItemCustomerBinding
import com.smartkhaata.room.entities.CustomerEntity
import com.smartkhaata.room.relations.CustomerWithBalance

class CustomerAdapter(
    private val onItemClick: (CustomerWithBalance) -> Unit,
    private val onEditClick: (CustomerWithBalance) -> Unit,
    private val onDeleteClick: (CustomerWithBalance) -> Unit,
    private val currencySymbol: String,
    private val isWorker: Boolean = false
) : ListAdapter<CustomerWithBalance, CustomerAdapter.ViewHolder>(DIFF_CALLBACK) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemCustomerBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class ViewHolder(private val binding: ItemCustomerBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(customer: CustomerWithBalance) {
            binding.tvCustomerName.text  = customer.name
            binding.tvCustomerPhone.text = customer.phone
            binding.tvCustomerAddress.text = customer.address.ifEmpty { "No address" }

            // Balance
            binding.tvBalance.text = "$currencySymbol ${String.format("%,.2f", customer.balance)}"
            if (customer.balance <= 0.0) {
                binding.tvBalance.setTextColor(binding.root.context.getColor(R.color.colorSuccess))
                binding.tvBalanceLabel.text = "Settled"
            } else {
                binding.tvBalance.setTextColor(binding.root.context.getColor(R.color.colorError))
                binding.tvBalanceLabel.text = "Owes"
            }

            // Initials fallback
            binding.tvInitials.text = customer.name.split(" ")
                .mapNotNull { it.firstOrNull()?.uppercaseChar() }
                .take(2).joinToString("")

            // Load photo with Coil; fallback to placeholder icon
            if (!customer.photoUri.isNullOrEmpty()) {
                binding.ivCustomerPhoto.visibility = android.view.View.VISIBLE
                binding.ivCustomerPhoto.load(customer.photoUri) {
                    transformations(CircleCropTransformation())
                    placeholder(R.drawable.ic_person)
                    error(R.drawable.ic_person)
                }
            } else {
                binding.ivCustomerPhoto.visibility = android.view.View.GONE
            }

            binding.btnEdit.visibility = if (isWorker) android.view.View.GONE else android.view.View.VISIBLE
            binding.btnDelete.visibility = if (isWorker) android.view.View.GONE else android.view.View.VISIBLE

            binding.root.setOnClickListener { onItemClick(customer) }
            binding.btnOpenLedger.setOnClickListener { onItemClick(customer) }
            binding.btnEdit.setOnClickListener { onEditClick(customer) }
            binding.btnDelete.setOnClickListener { onDeleteClick(customer) }
        }
    }

    companion object {
        private val DIFF_CALLBACK = object : DiffUtil.ItemCallback<CustomerWithBalance>() {
            override fun areItemsTheSame(old: CustomerWithBalance, new: CustomerWithBalance) =
                old.id == new.id
            override fun areContentsTheSame(old: CustomerWithBalance, new: CustomerWithBalance) =
                old == new
        }
    }
}