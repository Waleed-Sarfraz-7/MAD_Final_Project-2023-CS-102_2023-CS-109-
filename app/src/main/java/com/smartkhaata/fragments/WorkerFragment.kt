package com.smartkhaata.fragments

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.material.textfield.TextInputEditText
import com.smartkhaata.R
import com.smartkhaata.adapters.WorkerAdapter
import com.smartkhaata.databinding.FragmentWorkerBinding
import com.smartkhaata.room.entities.WorkerEntity
import com.smartkhaata.viewmodels.WorkerViewModel
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.launch

class WorkerFragment : Fragment() {

    private var _binding: FragmentWorkerBinding? = null
    private val binding get() = _binding!!

    private val viewModel: WorkerViewModel by viewModels()
    private lateinit var adapter: WorkerAdapter

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentWorkerBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        
        setupRecyclerView()
        observeWorkers()
        setupSearch()
        
        binding.fabAddWorker.setOnClickListener {
            showAddWorkerDialog()
        }
    }

    private var allWorkersList = listOf<com.smartkhaata.room.entities.WorkerEntity>()

    private fun setupSearch() {
        binding.etSearch.addTextChangedListener(object : android.text.TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                applyFilter()
            }
            override fun afterTextChanged(s: android.text.Editable?) {}
        })
    }

    private fun applyFilter() {
        val query = binding.etSearch.text.toString().lowercase().trim()
        val filtered = allWorkersList.filter { 
            it.name.lowercase().contains(query) || it.username.lowercase().contains(query)
        }
        adapter.submitList(filtered)
        binding.tvEmpty.visibility = if (filtered.isEmpty()) View.VISIBLE else View.GONE
    }

    private fun setupRecyclerView() {
        adapter = WorkerAdapter(onDeleteClick = { worker ->
            confirmDelete(worker)
        })
        binding.rvWorkers.layoutManager = LinearLayoutManager(requireContext())
        binding.rvWorkers.adapter = adapter
    }

    private fun observeWorkers() {
        viewLifecycleOwner.lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.allWorkersFlow.collect { workers ->
                    allWorkersList = workers
                    applyFilter()
                }
            }
        }
    }

    private fun showAddWorkerDialog() {
        val dialogView = LayoutInflater.from(requireContext())
            .inflate(R.layout.dialog_add_worker, null)

        val etName = dialogView.findViewById<TextInputEditText>(R.id.et_name)
        val etEmail = dialogView.findViewById<TextInputEditText>(R.id.et_email)
        val etSuffix = dialogView.findViewById<TextInputEditText>(R.id.et_suffix)
        val etPassword = dialogView.findViewById<TextInputEditText>(R.id.et_password)

        AlertDialog.Builder(requireContext(), R.style.CustomDialogTheme)
            .setTitle("Add Worker")
            .setView(dialogView)
            .setPositiveButton("Add") { _, _ ->
                val name = etName.text.toString().trim()
                val email = etEmail.text.toString().trim()
                val suffix = etSuffix.text.toString().trim()
                val password = etPassword.text.toString().trim()

                if (name.isEmpty() || suffix.isEmpty() || password.isEmpty()) {
                    Toast.makeText(requireContext(), "Please fill all required fields", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }

                val businessName = requireContext().getSharedPreferences("SmartKhaataPrefs", android.content.Context.MODE_PRIVATE)
                    .getString("business_name", "Business") ?: "Business"
                
                val ownerUid = FirebaseAuth.getInstance().currentUser?.uid ?: ""

                viewModel.addWorker(name, email, suffix, password, businessName, ownerUid)
                Toast.makeText(requireContext(), "Worker account created", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun confirmDelete(worker: WorkerEntity) {
        AlertDialog.Builder(requireContext(), R.style.CustomDialogTheme)
            .setTitle("Delete Worker")
            .setMessage("Are you sure you want to delete ${worker.name}? They will lose access immediately.")
            .setPositiveButton("Delete") { _, _ ->
                viewModel.deleteWorker(worker)
                Toast.makeText(requireContext(), "Worker deleted", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
