package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.view.View
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R
import com.example.data.AppPreferencesManager
import com.example.data.CurrencyCode
import com.example.data.DateHelper
import com.example.data.Subscription
import com.example.i18n.stringsFor
import kotlin.math.abs

data class WidgetRowItem(
    val name: String,
    val dueLabel: String,
    val priceLabel: String,
    val isTrial: Boolean,
)

data class WidgetSnapshot(
    val monthlyTotalText: String,
    val activeCountText: String,
    val items: List<WidgetRowItem>,
)

object WidgetSnapshotStore {
    private const val PREFS_NAME = "abonem_widget_snapshot"
    private const val KEY_TOTAL = "monthly_total"
    private const val KEY_ACTIVE = "active_count"
    private const val KEY_ITEM_COUNT = "item_count"

    fun saveAndRefresh(
        context: Context,
        primaryCurrency: CurrencyCode,
        primaryMonthlyTotal: Double,
        activeCount: Int,
        subscriptions: List<Subscription>,
    ) {
        val lang = AppPreferencesManager.readLanguage(context)
        val strings = stringsFor(lang)
        val locale = lang.locale
        val today = DateHelper.todayEpochDay()

        val upcomingTop3 = subscriptions
            .filter { !it.paused }
            .sortedBy { it.nextBillingEpochDay }
            .take(3)
            .map { sub ->
                val days = sub.daysUntilRenewal(today)
                val due = if (sub.isTrial) {
                    when {
                        days < 0L -> strings.trialExpiredDays(abs(days).toInt())
                        days == 0L -> strings.trialEndsToday
                        days == 1L -> strings.trialEndsTomorrow
                        else -> strings.trialEndsInDays(days.toInt())
                    }
                } else {
                    when {
                        days < 0L -> strings.dueOverdue(abs(days).toInt())
                        days == 0L -> strings.dueToday
                        days == 1L -> strings.dueTomorrow
                        else -> strings.dueInDays(days.toInt())
                    }
                }
                WidgetRowItem(
                    name = sub.name,
                    dueLabel = "${DateHelper.formatShortEpochDay(sub.nextBillingEpochDay, locale)} · $due",
                    priceLabel = sub.currencyEnum.format(sub.price, locale),
                    isTrial = sub.isTrial
                )
            }

        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().apply {
            putString(KEY_TOTAL, primaryCurrency.format(primaryMonthlyTotal, locale))
            putString(KEY_ACTIVE, strings.overviewActiveCount(activeCount))
            putInt(KEY_ITEM_COUNT, upcomingTop3.size)
            upcomingTop3.forEachIndexed { idx, row ->
                putString("item_${idx}_name", row.name)
                putString("item_${idx}_due", row.dueLabel)
                putString("item_${idx}_price", row.priceLabel)
                putBoolean("item_${idx}_trial", row.isTrial)
            }
            apply()
        }

        AbonemWidgetProvider.refreshAll(context)
    }

    fun read(context: Context): WidgetSnapshot {
        val lang = AppPreferencesManager.readLanguage(context)
        val strings = stringsFor(lang)
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val total = prefs.getString(KEY_TOTAL, CurrencyCode.TRY.format(0.0, lang.locale)).orEmpty()
        val active = prefs.getString(KEY_ACTIVE, strings.overviewActiveCount(0)).orEmpty()
        val count = prefs.getInt(KEY_ITEM_COUNT, 0).coerceIn(0, 3)
        val items = (0 until count).map { idx ->
            WidgetRowItem(
                name = prefs.getString("item_${idx}_name", "").orEmpty(),
                dueLabel = prefs.getString("item_${idx}_due", "").orEmpty(),
                priceLabel = prefs.getString("item_${idx}_price", "").orEmpty(),
                isTrial = prefs.getBoolean("item_${idx}_trial", false)
            )
        }
        return WidgetSnapshot(
            monthlyTotalText = total,
            activeCountText = active,
            items = items
        )
    }
}

class AbonemWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        for (appWidgetId in appWidgetIds) {
            updateWidget(context, appWidgetManager, appWidgetId)
        }
    }

    companion object {
        fun refreshAll(context: Context) {
            val appWidgetManager = AppWidgetManager.getInstance(context)
            val component = ComponentName(context, AbonemWidgetProvider::class.java)
            val ids = appWidgetManager.getAppWidgetIds(component)
            if (ids.isNotEmpty()) {
                for (id in ids) {
                    updateWidget(context, appWidgetManager, id)
                }
            }
        }

        fun requestPinWidget(context: Context): Boolean {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return false
            val appWidgetManager = AppWidgetManager.getInstance(context)
            if (!appWidgetManager.isRequestPinAppWidgetSupported) return false
            val provider = ComponentName(context, AbonemWidgetProvider::class.java)
            return runCatching {
                appWidgetManager.requestPinAppWidget(provider, null, null)
            }.getOrDefault(false)
        }

        private fun updateWidget(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetId: Int,
        ) {
            val strings = stringsFor(AppPreferencesManager.readLanguage(context))
            val snapshot = WidgetSnapshotStore.read(context)
            val views = RemoteViews(context.packageName, R.layout.widget_abonem)

            views.setTextViewText(R.id.widget_title, strings.overviewMonthlySpend)
            views.setTextViewText(R.id.widget_total_amount, snapshot.monthlyTotalText)
            views.setTextViewText(R.id.widget_active_pill, snapshot.activeCountText)
            views.setTextViewText(R.id.widget_empty_text, strings.widgetEmptyText)

            val launchIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val pendingIntent = PendingIntent.getActivity(
                context,
                appWidgetId,
                launchIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_root, pendingIntent)

            if (snapshot.items.isEmpty()) {
                views.setViewVisibility(R.id.widget_empty_text, View.VISIBLE)
                views.setViewVisibility(R.id.widget_items_container, View.GONE)
            } else {
                views.setViewVisibility(R.id.widget_empty_text, View.GONE)
                views.setViewVisibility(R.id.widget_items_container, View.VISIBLE)

                val rowBindings = listOf(
                    RowIds(
                        container = R.id.widget_row_1,
                        name = R.id.widget_row_1_name,
                        due = R.id.widget_row_1_due,
                        price = R.id.widget_row_1_price,
                        trial = R.id.widget_row_1_trial
                    ),
                    RowIds(
                        container = R.id.widget_row_2,
                        name = R.id.widget_row_2_name,
                        due = R.id.widget_row_2_due,
                        price = R.id.widget_row_2_price,
                        trial = R.id.widget_row_2_trial
                    ),
                    RowIds(
                        container = R.id.widget_row_3,
                        name = R.id.widget_row_3_name,
                        due = R.id.widget_row_3_due,
                        price = R.id.widget_row_3_price,
                        trial = R.id.widget_row_3_trial
                    )
                )

                rowBindings.forEachIndexed { idx, ids ->
                    val item = snapshot.items.getOrNull(idx)
                    if (item == null) {
                        views.setViewVisibility(ids.container, View.GONE)
                    } else {
                        views.setViewVisibility(ids.container, View.VISIBLE)
                        views.setTextViewText(ids.name, item.name)
                        views.setTextViewText(ids.due, item.dueLabel)
                        views.setTextViewText(ids.price, item.priceLabel)
                        if (item.isTrial) {
                            views.setViewVisibility(ids.trial, View.VISIBLE)
                            views.setTextViewText(ids.trial, strings.trialBadge)
                        } else {
                            views.setViewVisibility(ids.trial, View.GONE)
                        }
                    }
                }
            }

            appWidgetManager.updateAppWidget(appWidgetId, views)
        }

        private data class RowIds(
            val container: Int,
            val name: Int,
            val due: Int,
            val price: Int,
            val trial: Int,
        )
    }
}
