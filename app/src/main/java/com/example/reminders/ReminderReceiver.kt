package com.example.reminders

import android.Manifest
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.AppPreferencesManager
import com.example.i18n.stringsFor

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val name = intent.getStringExtra(EXTRA_SUB_NAME) ?: return
        val amount = intent.getStringExtra(EXTRA_AMOUNT_LABEL).orEmpty()
        val daysBefore = intent.getLongExtra(EXTRA_DAYS_BEFORE, 0L)
        val isTrial = intent.getBooleanExtra(EXTRA_IS_TRIAL, false)
        val notificationId = intent.getIntExtra(EXTRA_NOTIFICATION_ID, name.hashCode())

        ReminderScheduler.ensureChannel(context)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }

        val strings = stringsFor(AppPreferencesManager.readLanguage(context))
        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentIntent = PendingIntent.getActivity(
            context,
            notificationId,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val title = if (isTrial) strings.notifTrialTitle(name) else strings.notifTitle(name)
        val body = if (isTrial) {
            if (daysBefore <= 0L) {
                strings.notifTrialBodyToday(amount)
            } else {
                strings.notifTrialBodyDays(daysBefore.toInt(), amount)
            }
        } else {
            if (daysBefore <= 0L) {
                strings.notifBodyToday(amount)
            } else {
                strings.notifBodyDays(daysBefore.toInt(), amount)
            }
        }

        val notification = NotificationCompat.Builder(context, ReminderScheduler.CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(contentIntent)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(notificationId, notification)
        }
    }

    companion object {
        const val EXTRA_SUB_NAME = "extra_sub_name"
        const val EXTRA_AMOUNT_LABEL = "extra_amount_label"
        const val EXTRA_DAYS_BEFORE = "extra_days_before"
        const val EXTRA_IS_TRIAL = "extra_is_trial"
        const val EXTRA_NOTIFICATION_ID = "extra_notification_id"
    }
}
