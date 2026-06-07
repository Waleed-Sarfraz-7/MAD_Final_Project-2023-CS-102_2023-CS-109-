package com.smartkhaata.fragments

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import com.smartkhaata.adapters.ApprovalAdapter
import com.smartkhaata.databinding.FragmentApprovalsBinding
import com.smartkhaata.viewmodels.WorkerViewModel
import kotlinx.coroutines.launch

class ApprovalsFragment : Fragment() {

    private var _binding: FragmentApprovalsBinding? = null
    private val binding get() = _binding!!

    private val viewModel: WorkerViewModel by viewModels()
    private lateinit var adapter: ApprovalAdapter

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentApprovalsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        
        setupRecyclerView()
        observeApprovals()
    }

    private fun setupRecyclerView() {
        adapter = ApprovalAdapter(
            onApprove = { approval ->
                viewModel.approveRequest(approval)
                Toast.makeText(requireContext(), "Approved: ${approval.itemName}", Toast.LENGTH_SHORT).show()
            },
            onReject = { approval ->
                viewModel.rejectRequest(approval)
                Toast.makeText(requireContext(), "Rejected: ${approval.itemName}", Toast.LENGTH_SHORT).show()
            }
        )
        binding.rvApprovals.layoutManager = LinearLayoutManager(requireContext())
        binding.rvApprovals.adapter = adapter
    }

    private fun observeApprovals() {
        viewLifecycleOwner.lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.allPendingApprovalsFlow.collect { approvals ->
                    binding.tvEmpty.visibility = if (approvals.isEmpty()) View.VISIBLE else View.GONE
                    adapter.submitList(approvals)
                }
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
