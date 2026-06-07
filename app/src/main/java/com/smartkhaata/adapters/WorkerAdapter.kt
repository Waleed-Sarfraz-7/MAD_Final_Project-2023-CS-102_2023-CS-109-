package com.smartkhaata.adapters

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.smartkhaata.databinding.ItemWorkerBinding
import com.smartkhaata.room.entities.WorkerEntity

class WorkerAdapter(
    private val onDeleteClick: (WorkerEntity) -> Unit
) : ListAdapter<WorkerEntity, WorkerAdapter.ViewHolder>(DIFF_CALLBACK) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemWorkerBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class ViewHolder(private val binding: ItemWorkerBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(worker: WorkerEntity) {
            binding.tvWorkerName.text = worker.name
            binding.tvWorkerUsername.text = "@${worker.username}"

            // Initials
            binding.tvInitials.text = worker.name.split(" ")
                .mapNotNull { it.firstOrNull()?.uppercaseChar() }
                .take(2).joinToString("")

            binding.btnDelete.setOnClickListener { onDeleteClick(worker) }
        }
    }

    companion object {
        private val DIFF_CALLBACK = object : DiffUtil.ItemCallback<WorkerEntity>() {
            override fun areItemsTheSame(old: WorkerEntity, new: WorkerEntity) =
                old.id == new.id
            override fun areContentsTheSame(old: WorkerEntity, new: WorkerEntity) =
                old == new
        }
    }
}
