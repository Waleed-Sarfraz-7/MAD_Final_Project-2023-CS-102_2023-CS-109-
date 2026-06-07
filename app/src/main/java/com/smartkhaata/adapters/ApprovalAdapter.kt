package com.smartkhaata.adapters

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.smartkhaata.databinding.ItemApprovalBinding
import com.smartkhaata.room.entities.PendingApprovalEntity
import java.text.SimpleDateFormat
import java.util.*

class ApprovalAdapter(
    private val onApprove: (PendingApprovalEntity) -> Unit,
    private val onReject: (PendingApprovalEntity) -> Unit
) : ListAdapter<PendingApprovalEntity, ApprovalAdapter.ViewHolder>(DIFF_CALLBACK) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemApprovalBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class ViewHolder(private val binding: ItemApprovalBinding) :
        RecyclerView.ViewHolder(binding.root) {

        private val dateFormat = SimpleDateFormat("MMM dd, hh:mm a", Locale.getDefault())

        fun bind(approval: PendingApprovalEntity) {
            binding.tvTypeTag.text = approval.type.uppercase()
            binding.tvItemName.text = approval.itemName
            binding.tvDescription.text = approval.description
            binding.tvWorkerName.text = "By: ${approval.requestedByWorkerName}"
            binding.tvRequestDate.text = dateFormat.format(Date(approval.requestDateMillis))

            binding.btnApprove.setOnClickListener { onApprove(approval) }
            binding.btnReject.setOnClickListener { onReject(approval) }
        }
    }

    companion object {
        private val DIFF_CALLBACK = object : DiffUtil.ItemCallback<PendingApprovalEntity>() {
            override fun areItemsTheSame(old: PendingApprovalEntity, new: PendingApprovalEntity) =
                old.id == new.id
            override fun areContentsTheSame(old: PendingApprovalEntity, new: PendingApprovalEntity) =
                old == new
        }
    }
}
