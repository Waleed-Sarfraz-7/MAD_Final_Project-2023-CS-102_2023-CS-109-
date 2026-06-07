package com.smartkhaata.receivers

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.smartkhaata.utils.NotificationHelper

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            "com.smartkhaata.REMINDER" -> {
                val message = intent.getStringExtra("message") ?: "You have a pending payment reminder."
                val entryId = intent.getStringExtra("entry_id") ?: ""
                val ownerType = intent.getStringExtra("owner_type") ?: "customer"
                
                val title = if (ownerType == "customer") "💰 Payment Receivable" else "💸 Payment Payable"
                
                NotificationHelper.showNotification(
                    context,
                    title,
                    message,
                    entryId.hashCode()
                )
            }
            Intent.ACTION_BOOT_COMPLETED -> {
                NotificationHelper.scheduleAllPendingReminders(context)
            }
        }
    }
}
