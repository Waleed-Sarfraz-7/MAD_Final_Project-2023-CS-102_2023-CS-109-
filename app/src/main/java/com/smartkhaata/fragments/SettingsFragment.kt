package com.smartkhaata.fragments

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import com.smartkhaata.R
import com.smartkhaata.databinding.FragmentSettingsBinding
import com.smartkhaata.utils.SharedPrefHelper

class SettingsFragment : Fragment() {

    private var _b: FragmentSettingsBinding? = null
    private val b get() = _b!!

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, s: Bundle?): View {
        _b = FragmentSettingsBinding.inflate(inflater, container, false)
        return b.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        loadSettings()
        b.btnSaveSettings.setOnClickListener { saveSettings() }
        b.btnAbout.setOnClickListener         { showAbout() }
    }

    private fun loadSettings() {
        val ctx = requireContext()
        b.etBusinessName.setText(SharedPrefHelper.getBusinessName(ctx))
        b.etCurrencySymbol.setText(SharedPrefHelper.getCurrencySymbol(ctx))
        b.etLowStockThreshold.setText(SharedPrefHelper.getLowStockThreshold(ctx).toString())
        b.switchNotifications.isChecked = SharedPrefHelper.isNotificationsEnabled(ctx)
    }

    private fun saveSettings() {
        val ctx  = requireContext()
        val name = b.etBusinessName.text.toString().trim()
        val cur  = b.etCurrencySymbol.text.toString().trim()
        val thr  = b.etLowStockThreshold.text.toString().trim().toIntOrNull()

        if (name.isEmpty()) { b.etBusinessName.error = "Cannot be empty"; return }
        if (cur.isEmpty())  { b.etCurrencySymbol.error = "Cannot be empty"; return }
        if (thr == null || thr < 0) { b.etLowStockThreshold.error = "Enter a valid number"; return }

        SharedPrefHelper.setBusinessName(ctx, name)
        SharedPrefHelper.setCurrencySymbol(ctx, cur)
        SharedPrefHelper.setLowStockThreshold(ctx, thr)
        SharedPrefHelper.setNotificationsEnabled(ctx, b.switchNotifications.isChecked)
        Toast.makeText(ctx, "✓ Settings saved", Toast.LENGTH_SHORT).show()
    }

    private fun showAbout() {
        AlertDialog.Builder(requireContext(), R.style.CustomDialogTheme)
            .setTitle("About SmartKhaata")
            .setMessage(
                "SmartKhaata v2.0\n\n" +
                "Complete offline Udhar, Ledger, Sales & Inventory system.\n\n" +
                "Features:\n" +
                "• Customer & Supplier Khata (account book)\n" +
                "• Full ledger with running balance\n" +
                "• Partial payment support\n" +
                "• Deadline reminders via notifications\n" +
                "• Daily sales log\n" +
                "• Product inventory with low stock alerts\n" +
                "• Reports with charts\n\n" +
                "All data stored locally. No internet required."
            )
            .setPositiveButton("OK", null).show()
    }

    override fun onDestroyView() { super.onDestroyView(); _b = null }
}
