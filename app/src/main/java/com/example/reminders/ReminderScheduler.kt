package com.example.reminders

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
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
import com.example.data.DateHelper
import com.example.data.Subscription
import com.example.i18n.stringsFor

object ReminderScheduler {
    const val CHANNEL_ID = "abonem_renewal_reminders"
    private const val PREFS_NAME = "abonem_scheduled_reminders"
    private const val KEY_SCHEDULED_CODES = "scheduled_request_codes"

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                ?: return
            val strings = stringsFor(AppPreferencesManager.readLanguage(context))
            val channel = NotificationChannel(
                CHANNEL_ID,
                strings.notifChannelName,
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = strings.notifChannelDesc
            }
            manager.createNotificationChannel(channel)
        }
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun syncReminders(
        context: Context,
        subscriptions: List<Subscription>,
        globalEnabled: Boolean,
    ) {
        ensureChannel(context)
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val previousCodes = prefs.getStringSet(KEY_SCHEDULED_CODES, emptySet()).orEmpty()
            .mapNotNull { it.toIntOrNull() }
            .toMutableSet()

        val lang = AppPreferencesManager.readLanguage(context)
        val newCodes = mutableSetOf<Int>()
        val nowMillis = System.currentTimeMillis()

        if (globalEnabled) {
            subscriptions
                .filter { !it.paused && it.reminderEnabled && it.id.isNotBlank() }
                .forEach { sub ->
                    val reminderDay = sub.nextBillingEpochDay - sub.reminderDaysBefore
                    val triggerAtMillis = DateHelper.localNineAmMillis(reminderDay)
                    if (triggerAtMillis > nowMillis) {
                        val requestCode = sub.id.hashCode()
                        newCodes.add(requestCode)
                        val pending = buildPendingIntent(context, sub, requestCode, lang.locale)
                        runCatching {
                            alarmManager.setAndAllowWhileIdle(
                                AlarmManager.RTC_WAKEUP,
                                triggerAtMillis,
                                pending
                            )
                        }
                    }
                }
        }

        val staleCodes = previousCodes - newCodes
        staleCodes.forEach { code ->
            val intent = Intent(context, ReminderReceiver::class.java)
            val pending = PendingIntent.getBroadcast(
                context,
                code,
                intent,
                PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
            )
            if (pending != null) {
                alarmManager.cancel(pending)
                pending.cancel()
            }
        }

        prefs.edit()
            .putStringSet(KEY_SCHEDULED_CODES, newCodes.map { it.toString() }.toSet())
            .apply()
    }

    fun sendTestReminder(
        context: Context,
        sampleSubscription: Subscription?,
    ): Boolean {
        ensureChannel(context)
        if (!hasNotificationPermission(context)) return false

        val lang = AppPreferencesManager.readLanguage(context)
        val strings = stringsFor(lang)
        val name = sampleSubscription?.name ?: "Netflix"
        val amount = sampleSubscription?.let { it.currencyEnum.format(it.price, lang.locale) }
            ?: "229,99 ₺"
        val daysBefore = sampleSubscription?.reminderDaysBefore ?: 3L
        val isTrial = sampleSubscription?.isTrial ?: false

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentIntent = PendingIntent.getActivity(
            context,
            9001,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val title = if (isTrial) strings.notifTrialTitle(name) else strings.notifTitle(name)
        val body = if (isTrial) {
            if (daysBefore <= 0L) strings.notifTrialBodyToday(amount)
            else strings.notifTrialBodyDays(daysBefore.toInt(), amount)
        } else {
            if (daysBefore <= 0L) strings.notifBodyToday(amount)
            else strings.notifBodyDays(daysBefore.toInt(), amount)
        }

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(contentIntent)
            .build()

        return runCatching {
            NotificationManagerCompat.from(context).notify(9001, notification)
            true
        }.getOrDefault(false)
    }

    private fun buildPendingIntent(
        context: Context,
        sub: Subscription,
        requestCode: Int,
        locale: java.util.Locale,
    ): PendingIntent {
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            putExtra(ReminderReceiver.EXTRA_SUB_NAME, sub.name)
            putExtra(ReminderReceiver.EXTRA_AMOUNT_LABEL, sub.currencyEnum.format(sub.price, locale))
            putExtra(ReminderReceiver.EXTRA_DAYS_BEFORE, sub.reminderDaysBefore)
            putExtra(ReminderReceiver.EXTRA_IS_TRIAL, sub.isTrial)
            putExtra(ReminderReceiver.EXTRA_NOTIFICATION_ID, requestCode)
        }
        return PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
