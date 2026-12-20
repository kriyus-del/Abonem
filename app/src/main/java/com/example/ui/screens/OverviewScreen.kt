package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircleOutline
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.PauseCircleOutline
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Sort
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.DateHelper
import com.example.data.Subscription
import com.example.data.SubscriptionCategory
import com.example.i18n.LocalAppLanguage
import com.example.i18n.LocalAppStrings
import com.example.ui.theme.AmberWarm
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.MintBright
import com.example.ui.theme.PineTealDeep
import com.example.ui.theme.PineTealMid
import com.example.ui.theme.SubscriptionBadgeColors
import com.example.viewmodel.DashboardData
import com.example.viewmodel.SubscriptionSort
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun OverviewScreen(
    data: DashboardData,
    onAddClick: () -> Unit,
    onSubscriptionClick: (Subscription) -> Unit,
    onMarkRenewed: (Subscription) -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = LocalAppStrings.current
    val language = LocalAppLanguage.current
    var showYearlyHero by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<SubscriptionCategory?>(null) }
    var filterTrialsOnly by remember { mutableStateOf(false) }
    var selectedSort by remember { mutableStateOf(SubscriptionSort.NEXT_DATE) }

    val filteredSubscriptions = remember(
        data.subscriptions,
        searchQuery,
        selectedCategory,
        filterTrialsOnly,
        selectedSort,
        strings
    ) {
        val base = data.subscriptions.filter { sub ->
            val matchesQuery = searchQuery.isBlank() ||
                sub.name.contains(searchQuery.trim(), ignoreCase = true) ||
                strings.categoryLabel(sub.categoryEnum).contains(searchQuery.trim(), ignoreCase = true)
            val matchesCategory = selectedCategory == null || sub.categoryEnum == selectedCategory
            val matchesTrial = !filterTrialsOnly || sub.isTrial
            matchesQuery && matchesCategory && matchesTrial
        }
        when (selectedSort) {
            SubscriptionSort.NEXT_DATE -> base.sortedWith(
                compareBy<Subscription> { it.paused }.thenBy { it.nextBillingEpochDay }
            )
            SubscriptionSort.HIGHEST_PRICE -> base.sortedWith(
                compareBy<Subscription> { it.paused }.thenByDescending { it.monthlyEquivalent }
            )
            SubscriptionSort.NAME -> base.sortedWith(
                compareBy<Subscription> { it.paused }.thenBy { it.name.lowercase(language.locale) }
            )
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item(key = "hero_spend") {
            Box(modifier = Modifier.widthIn(max = 640.dp)) {
                SpendingHeroCard(
                    data = data,
                    showYearly = showYearlyHero,
                    onTogglePeriod = { showYearlyHero = it }
                )
            }
        }

        if (data.subscriptions.isEmpty()) {
            item(key = "empty_state") {
                Box(modifier = Modifier.widthIn(max = 640.dp)) {
                    EmptySubscriptionsCard(onAddClick = onAddClick)
                }
            }
        } else {
            if (data.upcomingRenewals.isNotEmpty()) {
                item(key = "upcoming_section") {
                    Column(modifier = Modifier.widthIn(max = 640.dp).fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = strings.overviewUpcomingTitle,
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Surface(
                                color = MaterialTheme.colorScheme.tertiaryContainer,
                                shape = RoundedCornerShape(50.dp)
                            ) {
                                Text(
                                    text = "${data.upcomingRenewals.size}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            items(data.upcomingRenewals, key = { "up_${it.id}" }) { sub ->
                                UpcomingRenewalCard(
                                    subscription = sub,
                                    todayEpochDay = data.todayEpochDay,
                                    onClick = { onSubscriptionClick(sub) },
                                    onMarkRenewed = { onMarkRenewed(sub) }
                                )
                            }
                        }
                    }
                }
            }

            item(key = "search_filter") {
                Column(
                    modifier = Modifier.widthIn(max = 640.dp).fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = strings.overviewAllTitle,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Sort,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                            SortToggleChip(
                                label = when (selectedSort) {
                                    SubscriptionSort.NEXT_DATE -> strings.overviewSortNextDate
                                    SubscriptionSort.HIGHEST_PRICE -> strings.overviewSortPrice
                                    SubscriptionSort.NAME -> strings.overviewSortName
                                },
                                onClick = {
                                    selectedSort = when (selectedSort) {
                                        SubscriptionSort.NEXT_DATE -> SubscriptionSort.HIGHEST_PRICE
                                        SubscriptionSort.HIGHEST_PRICE -> SubscriptionSort.NAME
                                        SubscriptionSort.NAME -> SubscriptionSort.NEXT_DATE
                                    }
                                }
                            )
                        }
                    }

                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text(strings.overviewSearchHint) },
                        leadingIcon = {
                            Icon(imageVector = Icons.Rounded.Search, contentDescription = null)
                        },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { searchQuery = "" }) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = strings.actionClose
                                    )
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.surface,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("search_subscriptions_input")
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = selectedCategory == null && !filterTrialsOnly,
                            onClick = {
                                selectedCategory = null
                                filterTrialsOnly = false
                            },
                            label = { Text(strings.overviewFilterAll) }
                        )
                        if (data.trialCount > 0) {
                            FilterChip(
                                selected = filterTrialsOnly,
                                onClick = {
                                    filterTrialsOnly = !filterTrialsOnly
                                    if (filterTrialsOnly) selectedCategory = null
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.AutoAwesome,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                label = { Text(strings.trialFilterChip(data.trialCount)) },
                                modifier = Modifier.testTag("filter_trials_chip")
                            )
                        }
                        val presentCategories = remember(data.subscriptions) {
                            data.subscriptions.map { it.categoryEnum }.distinct()
                        }
                        presentCategories.forEach { cat ->
                            FilterChip(
                                selected = selectedCategory == cat,
                                onClick = {
                                    filterTrialsOnly = false
                                    selectedCategory = if (selectedCategory == cat) null else cat
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = cat.icon,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                label = { Text(strings.categoryLabel(cat)) }
                            )
                        }
                    }
                }
            }

            items(filteredSubscriptions, key = { it.id }) { sub ->
                Box(modifier = Modifier.widthIn(max = 640.dp)) {
                    SubscriptionCard(
                        subscription = sub,
                        todayEpochDay = data.todayEpochDay,
                        globalNotificationsEnabled = data.settings.notificationsEnabled,
                        onClick = { onSubscriptionClick(sub) }
                    )
                }
            }
        }
    }
}

@Composable
private fun SpendingHeroCard(
    data: DashboardData,
    showYearly: Boolean,
    onTogglePeriod: (Boolean) -> Unit,
) {
    val strings = LocalAppStrings.current
    val locale = LocalAppLanguage.current.locale

    val displayAmount = if (showYearly) data.primaryYearlyTotal else data.primaryMonthlyTotal
    val secondaryLabel = if (showYearly) {
        "${strings.overviewPeriodMonthly}: ${data.primaryCurrency.format(data.primaryMonthlyTotal, locale)}"
    } else {
        "${strings.overviewPeriodYearly}: ${data.primaryCurrency.format(data.primaryYearlyTotal, locale)}"
    }

    val budget = data.settings.monthlyBudget
    val budgetRatio = if (budget > 0.0) (data.primaryMonthlyTotal / budget).toFloat() else 0f
    val animatedBudgetProgress by animateFloatAsState(
        targetValue = budgetRatio.coerceIn(0f, 1f),
        animationSpec = spring(stiffness = 280f),
        label = "budget_progress"
    )

    Surface(
        shape = RoundedCornerShape(28.dp),
        shadowElevation = 6.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("hero_spending_card")
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.linearGradient(listOf(PineTealDeep, PineTealMid)))
                .drawBehind {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(MintBright.copy(alpha = 0.24f), Color.Transparent),
                            center = Offset(size.width * 0.88f, size.height * 0.15f),
                            radius = size.width * 0.55f
                        ),
                        center = Offset(size.width * 0.88f, size.height * 0.15f),
                        radius = size.width * 0.55f
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(AmberWarm.copy(alpha = 0.14f), Color.Transparent),
                            center = Offset(size.width * 0.1f, size.height * 0.95f),
                            radius = size.width * 0.45f
                        ),
                        center = Offset(size.width * 0.1f, size.height * 0.95f),
                        radius = size.width * 0.45f
                    )
                }
                .padding(22.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (showYearly) strings.overviewYearlySpend else strings.overviewMonthlySpend,
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White.copy(alpha = 0.8f)
                    )

                    Surface(
                        color = Color.White.copy(alpha = 0.12f),
                        shape = RoundedCornerShape(50.dp)
                    ) {
                        Row(modifier = Modifier.padding(3.dp)) {
                            PeriodPillButton(
                                text = strings.overviewPeriodMonthly,
                                selected = !showYearly,
                                onClick = { onTogglePeriod(false) },
                                tag = "period_monthly_btn"
                            )
                            PeriodPillButton(
                                text = strings.overviewPeriodYearly,
                                selected = showYearly,
                                onClick = { onTogglePeriod(true) },
                                tag = "period_yearly_btn"
                            )
                        }
                    }
                }

                Text(
                    text = data.primaryCurrency.format(displayAmount, locale),
                    style = MaterialTheme.typography.displayMedium,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = MintBright.copy(alpha = 0.2f),
                        shape = RoundedCornerShape(50.dp)
                    ) {
                        Text(
                            text = secondaryLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                    Surface(
                        color = Color.White.copy(alpha = 0.12f),
                        shape = RoundedCornerShape(50.dp)
                    ) {
                        Text(
                            text = strings.overviewActiveCount(data.activeCount),
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White.copy(alpha = 0.9f),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                    if (data.trialCount > 0) {
                        Surface(
                            color = AmberWarm.copy(alpha = 0.28f),
                            shape = RoundedCornerShape(50.dp)
                        ) {
                            Text(
                                text = strings.trialActiveCount(data.trialCount),
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                    if (data.isCloudBacked) {
                        Icon(
                            imageVector = Icons.Rounded.CloudDone,
                            contentDescription = strings.settingsCloudSynced,
                            tint = MintBright,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                if (data.otherCurrencyMonthlyTotals.isNotEmpty()) {
                    val others = data.otherCurrencyMonthlyTotals.entries.joinToString(" · ") { (curr, amt) ->
                        "${curr.format(amt, locale)}/${strings.perMonthShort}"
                    }
                    Text(
                        text = strings.overviewOtherCurrenciesNote(others),
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.72f)
                    )
                }

                AnimatedVisibility(visible = budget > 0.0) {
                    Column(
                        modifier = Modifier.padding(top = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val isOver = data.primaryMonthlyTotal > budget
                        val barColor = when {
                            isOver -> Color(0xFFFB7185)
                            budgetRatio >= 0.8f -> AmberWarm
                            else -> MintBright
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = if (isOver) {
                                    strings.overviewBudgetExceeded(
                                        data.primaryCurrency.format(data.primaryMonthlyTotal - budget, locale)
                                    )
                                } else {
                                    strings.overviewBudgetUsed((budgetRatio * 100f).roundToInt())
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = if (isOver) Color(0xFFFDA4AF) else Color.White.copy(alpha = 0.85f)
                            )
                            Text(
                                text = data.primaryCurrency.format(budget, locale),
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White.copy(alpha = 0.75f)
                            )
                        }
                        LinearProgressIndicator(
                            progress = { animatedBudgetProgress },
                            color = barColor,
                            trackColor = Color.White.copy(alpha = 0.16f),
                            strokeCap = StrokeCap.Round,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(4.dp))
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PeriodPillButton(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    tag: String,
) {
    Surface(
        color = if (selected) Color.White else Color.Transparent,
        shape = RoundedCornerShape(50.dp),
        modifier = Modifier
            .testTag(tag)
            .clip(RoundedCornerShape(50.dp))
            .clickable(onClick = onClick)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = if (selected) PineTealDeep else Color.White.copy(alpha = 0.85f)
            )
        }
    }
}

@Composable
private fun UpcomingRenewalCard(
    subscription: Subscription,
    todayEpochDay: Long,
    onClick: () -> Unit,
    onMarkRenewed: () -> Unit,
) {
    val strings = LocalAppStrings.current
    val locale = LocalAppLanguage.current.locale
    val days = subscription.daysUntilRenewal(todayEpochDay)
    val accent = SubscriptionBadgeColors[
        subscription.colorIndex.toInt().coerceIn(0, SubscriptionBadgeColors.lastIndex)
    ]
    val urgencyColor = when {
        days <= 0L -> CoralAlert
        subscription.isTrial || days <= 3L -> AmberWarm
        else -> MaterialTheme.colorScheme.secondary
    }
    val countdownLabel = if (subscription.isTrial) {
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

    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, urgencyColor.copy(alpha = 0.35f)),
        tonalElevation = 1.dp,
        modifier = Modifier
            .width(196.dp)
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = accent.copy(alpha = 0.15f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.size(34.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = subscription.categoryEnum.icon,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                Surface(
                    color = urgencyColor.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(50.dp)
                ) {
                    Text(
                        text = countdownLabel,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = urgencyColor,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Text(
                text = subscription.name,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = subscription.currencyEnum.format(subscription.price, locale),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = DateHelper.formatShortEpochDay(subscription.nextBillingEpochDay, locale),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (days <= 1L) {
                    IconButton(
                        onClick = onMarkRenewed,
                        modifier = Modifier.testTag("mark_renewed_${subscription.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircleOutline,
                            contentDescription = strings.overviewMarkRenewed,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SubscriptionCard(
    subscription: Subscription,
    todayEpochDay: Long,
    globalNotificationsEnabled: Boolean,
    onClick: () -> Unit,
) {
    val strings = LocalAppStrings.current
    val locale = LocalAppLanguage.current.locale
    val accent = SubscriptionBadgeColors[
        subscription.colorIndex.toInt().coerceIn(0, SubscriptionBadgeColors.lastIndex)
    ]
    val days = subscription.daysUntilRenewal(todayEpochDay)
    val initial = subscription.name.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "A"

    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        tonalElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (subscription.paused) 0.65f else 1f)
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .testTag("subscription_card_${subscription.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                color = accent,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.size(48.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = initial,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = subscription.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (subscription.isTrial && !subscription.paused) {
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
                    if (subscription.paused) {
                        Icon(
                            imageVector = Icons.Rounded.PauseCircleOutline,
                            contentDescription = strings.statusPaused,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                    } else if (subscription.reminderEnabled && globalNotificationsEnabled) {
                        Icon(
                            imageVector = Icons.Rounded.NotificationsActive,
                            contentDescription = strings.fieldReminderToggle,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(15.dp)
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.NotificationsOff,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.outline,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }

                val statusText = if (subscription.paused) {
                    strings.statusPaused
                } else {
                    val dateStr = DateHelper.formatShortEpochDay(subscription.nextBillingEpochDay, locale)
                    val delta = if (subscription.isTrial) {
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
                    "$dateStr · $delta"
                }

                Text(
                    text = "${strings.categoryLabel(subscription.categoryEnum)} · $statusText",
                    style = MaterialTheme.typography.bodySmall,
                    color = when {
                        !subscription.paused && days <= 1L -> CoralAlert
                        !subscription.paused && subscription.isTrial -> AmberWarm
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.width(10.dp))

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = subscription.currencyEnum.format(subscription.price, locale),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "/ ${strings.cycleShortLabel(subscription.billingCycleEnum)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun SortToggleChip(
    label: String,
    onClick: () -> Unit,
) {
    TextButton(
        onClick = onClick,
        modifier = Modifier.testTag("sort_toggle_button")
    ) {
        Text(text = label, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
private fun EmptySubscriptionsCard(
    onAddClick: () -> Unit,
) {
    val strings = LocalAppStrings.current
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(26.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_empty_subscriptions_1797713406651),
                contentDescription = strings.overviewEmptyTitle,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(190.dp)
                    .clip(RoundedCornerShape(18.dp))
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = strings.overviewEmptyTitle,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = strings.overviewEmptySubtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(4.dp))
            Button(
                onClick = onAddClick,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("empty_add_subscription_button")
            ) {
                Icon(imageVector = Icons.Rounded.Add, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = strings.overviewEmptyCta,
                    style = MaterialTheme.typography.titleMedium
                )
            }
        }
    }
}
