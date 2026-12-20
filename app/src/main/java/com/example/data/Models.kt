package com.example.data

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CloudQueue
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Newspaper
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material.icons.rounded.WorkOutline
import androidx.compose.ui.graphics.vector.ImageVector
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.max

data class Subscription(
    val id: String = "",
    val name: String = "",
    val category: String = SubscriptionCategory.ENTERTAINMENT.name,
    val price: Double = 0.0,
    val currency: String = CurrencyCode.TRY.name,
    val billingCycle: String = BillingCycle.MONTHLY.name,
    val nextBillingEpochDay: Long = DateHelper.todayEpochDay(),
    val reminderDaysBefore: Long = 3L,
    val reminderEnabled: Boolean = true,
    val paused: Boolean = false,
    val isTrial: Boolean = false,
    val colorIndex: Long = 0L,
    val notes: String? = null,
    val createdAtMillis: Long = 0L,
    val updatedAtMillis: Long = 0L,
) {
    val categoryEnum: SubscriptionCategory
        get() = SubscriptionCategory.fromRaw(category)

    val currencyEnum: CurrencyCode
        get() = CurrencyCode.fromRaw(currency)

    val billingCycleEnum: BillingCycle
        get() = BillingCycle.fromRaw(billingCycle)

    val monthlyEquivalent: Double
        get() = price * billingCycleEnum.monthlyMultiplier

    val yearlyEquivalent: Double
        get() = price * billingCycleEnum.yearlyMultiplier

    fun daysUntilRenewal(todayEpochDay: Long = DateHelper.todayEpochDay()): Long =
        nextBillingEpochDay - todayEpochDay
}

data class UserSettings(
    val monthlyBudget: Double = 0.0,
    val defaultCurrency: String = CurrencyCode.TRY.name,
    val notificationsEnabled: Boolean = true,
    val defaultReminderDaysBefore: Long = 3L,
) {
    val currencyEnum: CurrencyCode
        get() = CurrencyCode.fromRaw(defaultCurrency)
}

enum class SubscriptionCategory(
    val labelTr: String,
    val icon: ImageVector,
    val defaultColorIndex: Int,
) {
    ENTERTAINMENT("Eğlence", Icons.Rounded.Movie, 0),
    MUSIC("Müzik", Icons.Rounded.Headphones, 1),
    PRODUCTIVITY("Üretkenlik", Icons.Rounded.WorkOutline, 2),
    CLOUD("Bulut", Icons.Rounded.CloudQueue, 2),
    FITNESS("Spor & Sağlık", Icons.Rounded.FitnessCenter, 6),
    GAMING("Oyun", Icons.Rounded.SportsEsports, 4),
    NEWS("Haber & Okuma", Icons.Rounded.Newspaper, 5),
    UTILITIES("Faturalar", Icons.Rounded.Bolt, 3),
    OTHER("Diğer", Icons.Rounded.Widgets, 7);

    companion object {
        fun fromRaw(raw: String): SubscriptionCategory =
            entries.firstOrNull { it.name == raw } ?: OTHER
    }
}

enum class BillingCycle(
    val labelTr: String,
    val shortLabelTr: String,
    val monthlyMultiplier: Double,
    val yearlyMultiplier: Double,
) {
    WEEKLY("Haftalık", "Hafta", 52.0 / 12.0, 52.0),
    MONTHLY("Aylık", "Ay", 1.0, 12.0),
    QUARTERLY("3 Aylık", "3 Ay", 1.0 / 3.0, 4.0),
    YEARLY("Yıllık", "Yıl", 1.0 / 12.0, 1.0);

    fun advanceEpochDay(fromEpochDay: Long): Long {
        val cal = DateHelper.calendarFromEpochDay(fromEpochDay)
        when (this) {
            WEEKLY -> cal.add(Calendar.DAY_OF_YEAR, 7)
            MONTHLY -> cal.add(Calendar.MONTH, 1)
            QUARTERLY -> cal.add(Calendar.MONTH, 3)
            YEARLY -> cal.add(Calendar.YEAR, 1)
        }
        return DateHelper.epochDayFromCalendar(cal)
    }

    companion object {
        fun fromRaw(raw: String): BillingCycle =
            entries.firstOrNull { it.name == raw } ?: MONTHLY
    }
}

enum class CurrencyCode(val symbol: String, val labelTr: String) {
    TRY("₺", "Türk Lirası (₺)"),
    USD("$", "ABD Doları ($)"),
    EUR("€", "Euro (€)"),
    GBP("£", "İngiliz Sterlini (£)");

    fun format(amount: Double, locale: Locale = Locale("tr", "TR")): String {
        val formatter = NumberFormat.getNumberInstance(locale).apply {
            minimumFractionDigits = if (amount % 1.0 == 0.0) 0 else 2
            maximumFractionDigits = 2
        }
        val formatted = formatter.format(max(0.0, amount))
        return if (this == TRY) "$formatted $symbol" else "$symbol$formatted"
    }

    companion object {
        fun fromRaw(raw: String): CurrencyCode =
            entries.firstOrNull { it.name == raw } ?: TRY
    }
}

data class PopularServicePreset(
    val name: String,
    val category: SubscriptionCategory,
    val suggestedPriceTry: Double,
    val cycle: BillingCycle = BillingCycle.MONTHLY,
    val colorIndex: Int = category.defaultColorIndex,
)

val PopularPresets: List<PopularServicePreset> = listOf(
    PopularServicePreset("Netflix", SubscriptionCategory.ENTERTAINMENT, 229.99, BillingCycle.MONTHLY, 0),
    PopularServicePreset("Spotify", SubscriptionCategory.MUSIC, 59.99, BillingCycle.MONTHLY, 1),
    PopularServicePreset("YouTube Premium", SubscriptionCategory.ENTERTAINMENT, 79.99, BillingCycle.MONTHLY, 0),
    PopularServicePreset("Amazon Prime", SubscriptionCategory.ENTERTAINMENT, 39.00, BillingCycle.MONTHLY, 3),
    PopularServicePreset("iCloud+", SubscriptionCategory.CLOUD, 39.99, BillingCycle.MONTHLY, 2),
    PopularServicePreset("ChatGPT Plus", SubscriptionCategory.PRODUCTIVITY, 699.99, BillingCycle.MONTHLY, 7),
    PopularServicePreset("Disney+", SubscriptionCategory.ENTERTAINMENT, 164.90, BillingCycle.MONTHLY, 5),
    PopularServicePreset("BluTV", SubscriptionCategory.ENTERTAINMENT, 139.90, BillingCycle.MONTHLY, 4),
    PopularServicePreset("Xbox Game Pass", SubscriptionCategory.GAMING, 209.00, BillingCycle.MONTHLY, 1),
    PopularServicePreset("Gym", SubscriptionCategory.FITNESS, 1200.00, BillingCycle.MONTHLY, 6),
)

object DateHelper {
    private const val MILLIS_PER_DAY = 86_400_000L

    fun todayEpochDay(): Long {
        val local = Calendar.getInstance()
        return epochDayFromYmd(
            local.get(Calendar.YEAR),
            local.get(Calendar.MONTH),
            local.get(Calendar.DAY_OF_MONTH)
        )
    }

    fun epochDayFromYmd(year: Int, monthZeroBased: Int, dayOfMonth: Int): Long {
        val utc = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            clear()
            set(year, monthZeroBased, dayOfMonth, 0, 0, 0)
        }
        return utc.timeInMillis / MILLIS_PER_DAY
    }

    fun epochDayFromUtcMillis(utcMillis: Long): Long {
        return utcMillis / MILLIS_PER_DAY
    }

    fun utcMillisFromEpochDay(epochDay: Long): Long = epochDay * MILLIS_PER_DAY

    fun calendarFromEpochDay(epochDay: Long): Calendar =
        Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            timeInMillis = epochDay * MILLIS_PER_DAY
        }

    fun epochDayFromCalendar(cal: Calendar): Long =
        epochDayFromYmd(
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH),
            cal.get(Calendar.DAY_OF_MONTH)
        )

    fun formatEpochDay(epochDay: Long, locale: Locale = Locale("tr", "TR")): String {
        val cal = calendarFromEpochDay(epochDay)
        val formatter = SimpleDateFormat("d MMM yyyy", locale).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        return formatter.format(Date(cal.timeInMillis))
    }

    fun formatShortEpochDay(epochDay: Long, locale: Locale = Locale("tr", "TR")): String {
        val cal = calendarFromEpochDay(epochDay)
        val formatter = SimpleDateFormat("d MMM", locale).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        return formatter.format(Date(cal.timeInMillis))
    }

    /** Returns local epoch milliseconds at 09:00 AM for the given epochDay. */
    fun localNineAmMillis(epochDay: Long): Long {
        val utc = calendarFromEpochDay(epochDay)
        val local = Calendar.getInstance().apply {
            set(
                utc.get(Calendar.YEAR),
                utc.get(Calendar.MONTH),
                utc.get(Calendar.DAY_OF_MONTH),
                9,
                0,
                0
            )
            set(Calendar.MILLISECOND, 0)
        }
        return local.timeInMillis
    }

    fun currentYearMonth(): Pair<Int, Int> {
        val local = Calendar.getInstance()
        return local.get(Calendar.YEAR) to local.get(Calendar.MONTH)
    }

    fun daysInMonth(year: Int, monthZeroBased: Int): Int {
        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            clear()
            set(year, monthZeroBased, 1)
        }
        return cal.getActualMaximum(Calendar.DAY_OF_MONTH)
    }

    /** Returns 0 for Monday .. 6 for Sunday for the first day of the given month. */
    fun firstDayMondayOffset(year: Int, monthZeroBased: Int): Int {
        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            clear()
            set(year, monthZeroBased, 1)
        }
        val dow = cal.get(Calendar.DAY_OF_WEEK) // Sunday = 1, Monday = 2 ... Saturday = 7
        return (dow + 5) % 7
    }

    fun formatMonthYear(year: Int, monthZeroBased: Int, locale: Locale = Locale("tr", "TR")): String {
        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            clear()
            set(year, monthZeroBased, 1, 12, 0, 0)
        }
        val formatter = SimpleDateFormat("LLLL yyyy", locale).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        val raw = formatter.format(Date(cal.timeInMillis))
        return raw.replaceFirstChar { if (it.isLowerCase()) it.titlecase(locale) else it.toString() }
    }

    /** Returns Monday..Sunday localized short weekday labels (e.g. Pzt..Paz). */
    fun mondayFirstWeekdayLabels(locale: Locale): List<String> {
        val formatter = SimpleDateFormat("EE", locale).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        // 2024-01-01 was a Monday
        val mondayEpoch = epochDayFromYmd(2024, Calendar.JANUARY, 1)
        return (0..6).map { offset ->
            val cal = calendarFromEpochDay(mondayEpoch + offset)
            formatter.format(Date(cal.timeInMillis))
                .trimEnd('.')
                .replaceFirstChar { if (it.isLowerCase()) it.titlecase(locale) else it.toString() }
        }
    }

    /**
     * Computes all UTC epochDays in [year]/[monthZeroBased] on which [subscription] renews
     * (or ends its free trial). Projects forward/backward cleanly from nextBillingEpochDay.
     */
    fun occurrencesInMonth(
        subscription: Subscription,
        year: Int,
        monthZeroBased: Int,
    ): List<Long> {
        if (subscription.paused) return emptyList()
        val monthStart = epochDayFromYmd(year, monthZeroBased, 1)
        val monthEnd = epochDayFromYmd(year, monthZeroBased, daysInMonth(year, monthZeroBased))
        val anchor = subscription.nextBillingEpochDay

        // For free trials, don't project before the trial end date; project post-trial renewals normally
        val results = mutableListOf<Long>()
        val cycle = subscription.billingCycleEnum

        when (cycle) {
            BillingCycle.WEEKLY -> {
                var day = anchor
                if (day > monthEnd) {
                    val stepsBack = ((day - monthEnd) / 7L) + 1L
                    day -= stepsBack * 7L
                }
                while (day < monthStart) {
                    day += 7L
                }
                while (day <= monthEnd) {
                    if (!subscription.isTrial || day >= anchor) {
                        results.add(day)
                    }
                    day += 7L
                }
            }

            BillingCycle.MONTHLY, BillingCycle.QUARTERLY, BillingCycle.YEARLY -> {
                val monthStep = when (cycle) {
                    BillingCycle.MONTHLY -> 1
                    BillingCycle.QUARTERLY -> 3
                    BillingCycle.YEARLY -> 12
                    BillingCycle.WEEKLY -> 1
                }
                val anchorCal = calendarFromEpochDay(anchor)
                val anchorYear = anchorCal.get(Calendar.YEAR)
                val anchorMonth = anchorCal.get(Calendar.MONTH)
                val anchorDayOfMonth = anchorCal.get(Calendar.DAY_OF_MONTH)

                val diffMonths = (year - anchorYear) * 12 + (monthZeroBased - anchorMonth)
                val aligns = diffMonths % monthStep == 0
                if (aligns) {
                    val clampedDay = anchorDayOfMonth.coerceAtMost(daysInMonth(year, monthZeroBased))
                    val targetEpoch = epochDayFromYmd(year, monthZeroBased, clampedDay)
                    if (!subscription.isTrial || targetEpoch >= anchor) {
                        results.add(targetEpoch)
                    }
                }
            }
        }
        return results
    }
}
