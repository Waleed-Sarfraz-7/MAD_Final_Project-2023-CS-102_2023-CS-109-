package com.smartkhaata.utils

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import com.smartkhaata.R
import com.smartkhaata.activities.MainActivity
import com.smartkhaata.receivers.ReminderReceiver
import com.smartkhaata.room.AppDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

object NotificationHelper {

    const val CHANNEL_ID   = "smartkhaata_reminders"
    const val CHANNEL_NAME = "Payment Reminders"
    private const val NOTIF_ID_BASE = 1000

    fun createNotificationChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID, CHANNEL_NAME, NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Reminders for pending payments and deadlines"
                enableVibration(true)
            }
            (context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager)
                .createNotificationChannel(channel)
        }
    }

    fun showNotification(context: Context, title: String, message: String, notifId: Int = NOTIF_ID_BASE) {
        val pi = PendingIntent.getActivity(
            context, 0,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notif = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(pi)
            .setAutoCancel(true)
            .setColor(context.getColor(R.color.colorPrimary))
            .build()
        (context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager)
            .notify(notifId, notif)
    }

    fun scheduleReminder(context: Context, entry: com.smartkhaata.room.entities.LedgerEntryEntity) {
        if (entry.deadline <= 0) return
        
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val cur = SharedPrefHelper.getCurrencySymbol(context)
        val remaining = entry.amount - entry.paidAmount
        
        val message = if (entry.ownerType == "customer") {
            "${entry.ownerName} owes you $cur ${String.format("%,.2f", remaining)}"
        } else {
            "You owe ${entry.ownerName} $cur ${String.format("%,.2f", remaining)}"
        }

        val calendar = java.util.Calendar.getInstance()
        calendar.timeInMillis = entry.deadline
        val year = calendar.get(java.util.Calendar.YEAR)
        val month = calendar.get(java.util.Calendar.MONTH)
        val day = calendar.get(java.util.Calendar.DAY_OF_MONTH)

        // 12 AM, 8 AM, 4 PM
        val times = listOf(
            Triple(0, 0, 0),
            Triple(8, 0, 0),
            Triple(16, 0, 0)
        )

        val now = System.currentTimeMillis()

        times.forEachIndexed { index, time ->
            calendar.set(year, month, day, time.first, time.second, time.third)
            val triggerAt = calendar.timeInMillis

            if (triggerAt > now) {
                val intent = Intent(context, ReminderReceiver::class.java).apply {
                    action = "com.smartkhaata.REMINDER"
                    putExtra("entry_id", entry.id)
                    putExtra("message", message)
                    putExtra("owner_type", entry.ownerType)
                    putExtra("reminder_index", index)
                }
                val requestCode = entry.id.hashCode() + index
                val pi = PendingIntent.getBroadcast(
                    context, requestCode, intent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )

                try {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M)
                        alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi)
                    else
                        alarmManager.setExact(AlarmManager.RTC_WAKEUP, triggerAt, pi)
                } catch (e: Exception) {
                    alarmManager.set(AlarmManager.RTC_WAKEUP, triggerAt, pi)
                }
            }
        }
    }

    fun cancelReminder(context: Context, entryId: String) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        for (i in 0..2) {
            val requestCode = entryId.hashCode() + i
            val pi = PendingIntent.getBroadcast(
                context, requestCode,
                Intent(context, ReminderReceiver::class.java).apply { action = "com.smartkhaata.REMINDER" },
                PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
            )
            pi?.let { alarmManager.cancel(it) }
        }
    }

    /** Called on BOOT_COMPLETED — reschedules all pending deadline reminders. */
    fun scheduleAllPendingReminders(context: Context) {
        CoroutineScope(Dispatchers.IO).launch {
            val db = AppDatabase.getInstance(context)
            val entries = db.ledgerDao().getPendingBorrowsWithDeadlinesList()
            for (e in entries) {
                scheduleReminder(context, e)
            }
        }
    }
}
