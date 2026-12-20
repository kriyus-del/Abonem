package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.DateHelper
import com.example.data.Subscription
import com.example.i18n.LocalAppLanguage
import com.example.i18n.LocalAppStrings
import com.example.ui.theme.AmberWarm
import com.example.ui.theme.MintBright
import com.example.ui.theme.PineTealDeep
import com.example.ui.theme.PineTealMid
import com.example.ui.theme.SubscriptionBadgeColors
import com.example.viewmodel.DashboardData

private data class CalendarOccurrence(
    val epochDay: Long,
    val subscription: Subscription,
    val isTrialEndDay: Boolean,
)

@Composable
fun CalendarScreen(
    data: DashboardData,
    onSubscriptionClick: (Subscription) -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = LocalAppStrings.current
    val locale = LocalAppLanguage.current.locale

    val initialYearMonth = remember { DateHelper.currentYearMonth() }
    var displayedYear by remember { mutableIntStateOf(initialYearMonth.first) }
    var displayedMonth by remember { mutableIntStateOf(initialYearMonth.second) } // 0-based
    var selectedEpochDay by remember { mutableLongStateOf(data.todayEpochDay) }

    val daysInMonth = remember(displayedYear, displayedMonth) {
        DateHelper.daysInMonth(displayedYear, displayedMonth)
    }
    val leadingBlanks = remember(displayedYear, displayedMonth) {
        DateHelper.firstDayMondayOffset(displayedYear, displayedMonth)
    }
    val weekdayLabels = remember(locale) {
        DateHelper.mondayFirstWeekdayLabels(locale)
    }

    val monthOccurrences = remember(data.subscriptions, displayedYear, displayedMonth) {
        val list = mutableListOf<CalendarOccurrence>()
        data.subscriptions.filter { !it.paused }.forEach { sub ->
            val days = DateHelper.occurrencesInMonth(sub, displayedYear, displayedMonth)
            days.forEach { day ->
                list.add(
                    CalendarOccurrence(
                        epochDay = day,
                        subscription = sub,
                        isTrialEndDay = sub.isTrial && day == sub.nextBillingEpochDay
                    )
                )
            }
        }
        list.sortedWith(compareBy<CalendarOccurrence> { it.epochDay }.thenBy { it.subscription.name })
    }

    val occurrencesByDay = remember(monthOccurrences) {
        monthOccurrences.groupBy { it.epochDay }
    }

    val primaryMonthTotal = remember(monthOccurrences, data.primaryCurrency) {
        monthOccurrences
            .filter { it.subscription.currencyEnum == data.primaryCurrency }
            .sumOf { it.subscription.price }
    }
    val trialCountInMonth = remember(monthOccurrences) {
        monthOccurrences.count { it.isTrialEndDay }
    }

    val isCurrentMonth = displayedYear == initialYearMonth.first && displayedMonth == initialYearMonth.second
    val selectedDayOccurrences = occurrencesByDay[selectedEpochDay].orEmpty()

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Header + Month Navigation
        item(key = "calendar_header") {
            Row(
                modifier = Modifier
                    .widthIn(max = 640.dp)
                    .fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = strings.calendarTitle,
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                if (!isCurrentMonth) {
                    TextButton(
                        onClick = {
                            displayedYear = initialYearMonth.first
                            displayedMonth = initialYearMonth.second
                            selectedEpochDay = data.todayEpochDay
                        },
                        modifier = Modifier.testTag("calendar_today_button")
                    ) {
                        Text(
                            text = strings.calendarTodayButton,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // Month Total Summary Banner
        item(key = "calendar_summary_banner") {
            Surface(
                shape = RoundedCornerShape(24.dp),
                shadowElevation = 4.dp,
                modifier = Modifier
                    .widthIn(max = 640.dp)
                    .fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Brush.linearGradient(listOf(PineTealDeep, PineTealMid)))
                        .padding(18.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = strings.calendarMonthTotalLabel,
                                style = MaterialTheme.typography.labelLarge,
                                color = Color.White.copy(alpha = 0.78f)
                            )
                            Text(
                                text = data.primaryCurrency.format(primaryMonthTotal, locale),
                                style = MaterialTheme.typography.headlineLarge,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                        Column(
                            horizontalAlignment = Alignment.End,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Surface(
                                color = MintBright.copy(alpha = 0.22f),
                                shape = RoundedCornerShape(50.dp)
                            ) {
                                Text(
                                    text = strings.calendarPaymentsCount(monthOccurrences.size),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                            if (trialCountInMonth > 0) {
                                Surface(
                                    color = AmberWarm.copy(alpha = 0.28f),
                                    shape = RoundedCornerShape(50.dp)
                                ) {
                                    Text(
                                        text = strings.trialActiveCount(trialCountInMonth),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Interactive Month Grid Card
        item(key = "calendar_grid_card") {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(24.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .widthIn(max = 640.dp)
                    .fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Month Switcher Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = {
                                if (displayedMonth == 0) {
                                    displayedMonth = 11
                                    displayedYear -= 1
                                } else {
                                    displayedMonth -= 1
                                }
                                selectedEpochDay = DateHelper.epochDayFromYmd(displayedYear, displayedMonth, 1)
                            },
                            modifier = Modifier.testTag("calendar_prev_month")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                                contentDescription = strings.calendarPrevMonthDesc
                            )
                        }

                        Text(
                            text = DateHelper.formatMonthYear(displayedYear, displayedMonth, locale),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )

                        IconButton(
                            onClick = {
                                if (displayedMonth == 11) {
                                    displayedMonth = 0
                                    displayedYear += 1
                                } else {
                                    displayedMonth += 1
                                }
                                selectedEpochDay = DateHelper.epochDayFromYmd(displayedYear, displayedMonth, 1)
                            },
                            modifier = Modifier.testTag("calendar_next_month")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                contentDescription = strings.calendarNextMonthDesc
                            )
                        }
                    }

                    // Weekday Headers (Mon..Sun)
                    Row(modifier = Modifier.fillMaxWidth()) {
                        weekdayLabels.forEach { label ->
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    // Calendar Weeks
                    val totalCells = leadingBlanks + daysInMonth
                    val rows = (totalCells + 6) / 7

                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        repeat(rows) { week ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                repeat(7) { dow ->
                                    val cellIndex = week * 7 + dow
                                    val dayNum = cellIndex - leadingBlanks + 1
                                    if (dayNum in 1..daysInMonth) {
                                        val epochDay = DateHelper.epochDayFromYmd(
                                            displayedYear,
                                            displayedMonth,
                                            dayNum
                                        )
                                        val itemsOnDay = occurrencesByDay[epochDay].orEmpty()
                                        CalendarDayCell(
                                            dayNumber = dayNum,
                                            isToday = epochDay == data.todayEpochDay,
                                            isSelected = epochDay == selectedEpochDay,
                                            occurrences = itemsOnDay,
                                            onClick = { selectedEpochDay = epochDay },
                                            modifier = Modifier.weight(1f)
                                        )
                                    } else {
                                        Spacer(modifier = Modifier.weight(1f).height(48.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Selected Day Detail Card
        item(key = "selected_day_details") {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(24.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .widthIn(max = 640.dp)
                    .fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CalendarMonth,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = DateHelper.formatEpochDay(selectedEpochDay, locale),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    if (selectedDayOccurrences.isEmpty()) {
                        Text(
                            text = strings.calendarNoPaymentsDay,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        selectedDayOccurrences.forEach { occ ->
                            CalendarPaymentRow(
                                occurrence = occ,
                                onClick = { onSubscriptionClick(occ.subscription) }
                            )
                        }
                    }
                }
            }
        }

        // Full Monthly Schedule Card
        item(key = "monthly_schedule_card") {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(24.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .widthIn(max = 640.dp)
                    .fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = strings.calendarScheduleTitle,
                        style = MaterialTheme.typography.titleLarge
                    )
                    if (monthOccurrences.isEmpty()) {
                        Text(
                            text = strings.calendarEmptyMonth,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        monthOccurrences.forEach { occ ->
                            CalendarPaymentRow(
                                occurrence = occ,
                                showDateBadge = true,
                                onClick = { onSubscriptionClick(occ.subscription) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CalendarDayCell(
    dayNumber: Int,
    isToday: Boolean,
    isSelected: Boolean,
    occurrences: List<CalendarOccurrence>,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val bgColor = when {
        isSelected -> MaterialTheme.colorScheme.primary
        occurrences.isNotEmpty() -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
        else -> Color.Transparent
    }
    val textColor = when {
        isSelected -> MaterialTheme.colorScheme.onPrimary
        isToday -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.onSurface
    }
    val shape = RoundedCornerShape(14.dp)

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(shape)
            .background(bgColor)
            .then(
                if (isToday && !isSelected) {
                    Modifier.border(
                        width = 1.5.dp,
                        color = MaterialTheme.colorScheme.primary,
                        shape = shape
                    )
                } else {
                    Modifier
                }
            )
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp)
    ) {
        Text(
            text = "$dayNumber",
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (isSelected || isToday || occurrences.isNotEmpty()) FontWeight.Bold else FontWeight.Normal,
            color = textColor
        )
        Spacer(modifier = Modifier.height(3.dp))
        Row(
            horizontalArrangement = Arrangement.spacedBy(3.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.height(6.dp)
        ) {
            occurrences.take(3).forEach { occ ->
                val dotColor = when {
                    isSelected -> MaterialTheme.colorScheme.onPrimary
                    occ.isTrialEndDay -> AmberWarm
                    else -> SubscriptionBadgeColors[
                        occ.subscription.colorIndex.toInt().coerceIn(0, SubscriptionBadgeColors.lastIndex)
                    ]
                }
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(dotColor)
                )
            }
        }
    }
}

@Composable
private fun CalendarPaymentRow(
    occurrence: CalendarOccurrence,
    showDateBadge: Boolean = false,
    onClick: () -> Unit,
) {
    val strings = LocalAppStrings.current
    val locale = LocalAppLanguage.current.locale
    val sub = occurrence.subscription
    val accent = SubscriptionBadgeColors[
        sub.colorIndex.toInt().coerceIn(0, SubscriptionBadgeColors.lastIndex)
    ]

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            color = accent.copy(alpha = 0.16f),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.size(40.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = if (occurrence.isTrialEndDay) Icons.Rounded.AutoAwesome else sub.categoryEnum.icon,
                    contentDescription = null,
                    tint = if (occurrence.isTrialEndDay) AmberWarm else accent,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = sub.name,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (occurrence.isTrialEndDay) {
                    Surface(
                        color = AmberWarm.copy(alpha = 0.18f),
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = strings.trialBadge,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = AmberWarm,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }
            Text(
                text = if (showDateBadge) {
                    "${DateHelper.formatShortEpochDay(occurrence.epochDay, locale)} · ${strings.categoryLabel(sub.categoryEnum)}"
                } else {
                    "${strings.categoryLabel(sub.categoryEnum)} · ${strings.cycleLabel(sub.billingCycleEnum)}"
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = sub.currencyEnum.format(sub.price, locale),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
