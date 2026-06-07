// app/src/main/java/com/smartkhaata/adapters/ProductAdapter.kt
package com.smartkhaata.adapters

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import coil.load
import coil.transform.RoundedCornersTransformation
import com.smartkhaata.R
import com.smartkhaata.databinding.ItemProductBinding
import com.smartkhaata.room.entities.ProductEntity
import com.smartkhaata.viewmodels.ProductViewModel

class ProductAdapter(
    private val onEditClick: (ProductEntity) -> Unit,
    private val onDeleteClick: (ProductEntity) -> Unit,
    private val onRestockClick: (ProductEntity) -> Unit,
    private val isWorker: Boolean = false
) : ListAdapter<ProductEntity, ProductAdapter.ViewHolder>(DIFF_CALLBACK) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemProductBinding.inflate(
            LayoutInflater.from(parent.context), parent, false,
        )
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class ViewHolder(private val binding: ItemProductBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(product: ProductEntity) {
            val ctx = binding.root.context

            binding.tvProductName.text  = product.name
            binding.tvProductPrice.text = "Price: ${ProductViewModel.formatQuantity(1.0, product.unit)} = ${product.pricePerUnit}"
            binding.tvProductStock.text = "Stock: ${ProductViewModel.formatStock(product.stock, product.unit)}"

            // Low stock visual warning (≤5 units/kg)
            val isLowStock = product.stock <= 5.0
            binding.tvStockStatus.text = when {
                product.stock <= 0  -> "⛔ Out of stock"
                isLowStock          -> "⚠️ Low stock"
                else                -> "✅ In stock"
            }
            binding.tvStockStatus.setTextColor(
                ContextCompat.getColor(ctx, when {
                    product.stock <= 0 -> R.color.colorError
                    isLowStock         -> R.color.colorWarning
                    else               -> R.color.colorSuccess
                })
            )

            // Product photo
            binding.ivProductPhoto.load(product.photoUri) {
                transformations(RoundedCornersTransformation(12f))
                placeholder(R.drawable.ic_inventory)
                error(R.drawable.ic_inventory)
            }

            binding.btnEdit.visibility = if (isWorker) android.view.View.GONE else android.view.View.VISIBLE
            binding.btnDelete.visibility = if (isWorker) android.view.View.GONE else android.view.View.VISIBLE
            binding.btnRestock.visibility = if (isWorker) android.view.View.GONE else android.view.View.VISIBLE

            binding.btnEdit.setOnClickListener    { onEditClick(product) }
            binding.btnDelete.setOnClickListener  { onDeleteClick(product) }
            binding.btnRestock.setOnClickListener { onRestockClick(product) }
        }
    }

    companion object {
        private val DIFF_CALLBACK = object : DiffUtil.ItemCallback<ProductEntity>() {
            override fun areItemsTheSame(old: ProductEntity, new: ProductEntity) =
                old.id == new.id
            override fun areContentsTheSame(old: ProductEntity, new: ProductEntity) =
                old == new
        }
    }
}