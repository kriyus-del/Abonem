package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircleOutline
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.PauseCircleOutline
import androidx.compose.material.icons.rounded.PlayCircleOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.BillingCycle
import com.example.data.CurrencyCode
import com.example.data.DateHelper
import com.example.data.PopularPresets
import com.example.data.Subscription
import com.example.data.SubscriptionCategory
import com.example.i18n.LocalAppLanguage
import com.example.i18n.LocalAppStrings
import com.example.ui.theme.AmberWarm
import com.example.ui.theme.SubscriptionBadgeColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditSubscriptionSheet(
    editingSubscription: Subscription?,
    defaultCurrency: CurrencyCode,
    defaultReminderDays: Long,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSaveNew: (
        name: String,
        category: SubscriptionCategory,
        price: Double,
        currency: CurrencyCode,
        cycle: BillingCycle,
        nextBillingEpochDay: Long,
        reminderDaysBefore: Long,
        reminderEnabled: Boolean,
        isTrial: Boolean,
        colorIndex: Int,
        notes: String?,
    ) -> Unit,
    onUpdateExisting: (
        id: String,
        name: String,
        category: SubscriptionCategory,
        price: Double,
        currency: CurrencyCode,
        cycle: BillingCycle,
        nextBillingEpochDay: Long,
        reminderDaysBefore: Long,
        reminderEnabled: Boolean,
        paused: Boolean,
        isTrial: Boolean,
        colorIndex: Int,
        notes: String?,
    ) -> Unit,
    onTogglePause: (Subscription) -> Unit,
    onMarkRenewed: (Subscription) -> Unit,
    onDelete: (Subscription) -> Unit,
) {
    val strings = LocalAppStrings.current
    val locale = LocalAppLanguage.current.locale
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val isEdit = editingSubscription != null

    var name by remember(editingSubscription) { mutableStateOf(editingSubscription?.name.orEmpty()) }
    var priceText by remember(editingSubscription) {
        mutableStateOf(
            editingSubscription?.price?.let {
                if (it % 1.0 == 0.0) it.toLong().toString() else it.toString()
            }.orEmpty()
        )
    }
    var currency by remember(editingSubscription, defaultCurrency) {
        mutableStateOf(editingSubscription?.currencyEnum ?: defaultCurrency)
    }
    var cycle by remember(editingSubscription) {
        mutableStateOf(editingSubscription?.billingCycleEnum ?: BillingCycle.MONTHLY)
    }
    var category by remember(editingSubscription) {
        mutableStateOf(editingSubscription?.categoryEnum ?: SubscriptionCategory.ENTERTAINMENT)
    }
    var nextBillingEpochDay by remember(editingSubscription) {
        mutableLongStateOf(
            editingSubscription?.nextBillingEpochDay
                ?: BillingCycle.MONTHLY.advanceEpochDay(DateHelper.todayEpochDay())
        )
    }
    var reminderEnabled by remember(editingSubscription) {
        mutableStateOf(editingSubscription?.reminderEnabled ?: true)
    }
    var reminderDaysBefore by remember(editingSubscription, defaultReminderDays) {
        mutableLongStateOf(editingSubscription?.reminderDaysBefore ?: defaultReminderDays)
    }
    var isTrial by remember(editingSubscription) {
        mutableStateOf(editingSubscription?.isTrial ?: false)
    }
    var colorIndex by remember(editingSubscription) {
        mutableIntStateOf(editingSubscription?.colorIndex?.toInt() ?: 0)
    }
    var notes by remember(editingSubscription) { mutableStateOf(editingSubscription?.notes.orEmpty()) }

    var validationError by remember { mutableStateOf<String?>(null) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = if (isEdit) strings.sheetEditTitle else strings.sheetAddTitle,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold
            )

            // Quick Actions when Editing
            if (editingSubscription != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            onMarkRenewed(editingSubscription)
                            onDismiss()
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("sheet_mark_renewed_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircleOutline,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (editingSubscription.isTrial) {
                                strings.actionEndTrial
                            } else {
                                strings.overviewMarkRenewed
                            },
                            maxLines = 1
                        )
                    }
                    OutlinedButton(
                        onClick = {
                            onTogglePause(editingSubscription)
                            onDismiss()
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("sheet_pause_resume_btn")
                    ) {
                        Icon(
                            imageVector = if (editingSubscription.paused) {
                                Icons.Rounded.PlayCircleOutline
                            } else {
                                Icons.Rounded.PauseCircleOutline
                            },
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (editingSubscription.paused) strings.actionResume else strings.actionPause,
                            maxLines = 1
                        )
                    }
                }
            }

            // Popular Service Quick-Pick (Create mode only)
            if (!isEdit) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = strings.sheetQuickPick,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PopularPresets.forEach { preset ->
                            SuggestionChip(
                                onClick = {
                                    name = preset.name
                                    category = preset.category
                                    cycle = preset.cycle
                                    colorIndex = preset.colorIndex
                                    if (currency == CurrencyCode.TRY) {
                                        priceText = preset.suggestedPriceTry.toString()
                                    }
                                    validationError = null
                                },
                                label = { Text(preset.name) }
                            )
                        }
                    }
                }
            }

            // Service Name
            OutlinedTextField(
                value = name,
                onValueChange = {
                    if (it.length <= 80) {
                        name = it
                        validationError = null
                    }
                },
                label = { Text(strings.fieldNameLabel) },
                placeholder = { Text(strings.fieldNamePlaceholder) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("subscription_name_input")
            )

            // Price + Currency
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = priceText,
                    onValueChange = { raw ->
                        if (raw.all { it.isDigit() || it == '.' || it == ',' }) {
                            priceText = raw
                            validationError = null
                        }
                    },
                    label = { Text(strings.fieldPriceLabel) },
                    suffix = { Text(currency.symbol) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("subscription_price_input")
                )

                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    CurrencyCode.entries.forEach { code ->
                        FilterChip(
                            selected = currency == code,
                            onClick = { currency = code },
                            label = { Text(code.symbol) }
                        )
                    }
                }
            }

            // Billing Cycle
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = strings.fieldCycleLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    BillingCycle.entries.forEach { item ->
                        FilterChip(
                            selected = cycle == item,
                            onClick = { cycle = item },
                            label = { Text(strings.cycleLabel(item)) }
                        )
                    }
                }
            }

            // Category
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = strings.fieldCategoryLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SubscriptionCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = {
                                category = cat
                                if (!isEdit) colorIndex = cat.defaultColorIndex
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

            // Free Trial Toggle Card
            Surface(
                color = if (isTrial) {
                    AmberWarm.copy(alpha = 0.14f)
                } else {
                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                },
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(
                    1.dp,
                    if (isTrial) AmberWarm.copy(alpha = 0.5f) else MaterialTheme.colorScheme.outlineVariant
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = if (isTrial) AmberWarm else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                            Column {
                                Text(
                                    text = strings.trialToggleTitle,
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    text = strings.trialToggleSubtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Switch(
                            checked = isTrial,
                            onCheckedChange = { checked ->
                                isTrial = checked
                                if (checked) {
                                    reminderEnabled = true
                                    if (!isEdit) {
                                        nextBillingEpochDay = DateHelper.todayEpochDay() + 7L
                                    }
                                }
                            },
                            modifier = Modifier.testTag("subscription_trial_switch")
                        )
                    }

                    if (isTrial) {
                        val today = DateHelper.todayEpochDay()
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(7, 14, 30).forEach { trialDays ->
                                val targetDay = today + trialDays.toLong()
                                FilterChip(
                                    selected = nextBillingEpochDay == targetDay,
                                    onClick = { nextBillingEpochDay = targetDay },
                                    label = { Text(strings.trialDurationChip(trialDays)) },
                                    modifier = Modifier.testTag("trial_duration_$trialDays")
                                )
                            }
                        }
                    }
                }
            }

            // Next Billing / Trial End Date Picker Field
            val dateFieldLabel = if (isTrial) strings.trialEndDateLabel else strings.fieldNextDateLabel
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { showDatePicker = true }
                    .testTag("next_billing_date_picker")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = dateFieldLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = DateHelper.formatEpochDay(nextBillingEpochDay, locale),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Icon(
                        imageVector = Icons.Rounded.CalendarMonth,
                        contentDescription = dateFieldLabel,
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }

            // Reminder Toggle & Days Before
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = strings.fieldReminderToggle,
                            style = MaterialTheme.typography.titleMedium
                        )
                        Switch(
                            checked = reminderEnabled,
                            onCheckedChange = { reminderEnabled = it },
                            modifier = Modifier.testTag("subscription_reminder_switch")
                        )
                    }

                    if (reminderEnabled) {
                        Text(
                            text = strings.fieldReminderDaysLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(0L, 1L, 3L, 7L).forEach { days ->
                                FilterChip(
                                    selected = reminderDaysBefore == days,
                                    onClick = { reminderDaysBefore = days },
                                    label = {
                                        Text(
                                            if (days == 0L) {
                                                strings.reminderSameDayChip
                                            } else {
                                                strings.reminderDaysChip(days.toInt())
                                            }
                                        )
                                    }
                                )
                            }
                        }
                    }
                }
            }

            // Accent Color Picker (enforcing 48.dp touch targets via minimumInteractiveComponentSize)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = strings.fieldColorLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    SubscriptionBadgeColors.forEachIndexed { idx, swatchColor ->
                        val selected = colorIndex == idx
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(swatchColor)
                                .then(
                                    if (selected) {
                                        Modifier.border(
                                            width = 3.dp,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            shape = CircleShape
                                        )
                                    } else {
                                        Modifier
                                    }
                                )
                                .clickable { colorIndex = idx }
                        ) {
                            if (selected) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Notes
            OutlinedTextField(
                value = notes,
                onValueChange = { if (it.length <= 300) notes = it },
                label = { Text(strings.fieldNotesLabel) },
                placeholder = { Text(strings.fieldNotesPlaceholder) },
                maxLines = 3,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("subscription_notes_input")
            )

            if (validationError != null) {
                Text(
                    text = validationError.orEmpty(),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error
                )
            }

            // Primary Save & Optional Delete Buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (editingSubscription != null) {
                    OutlinedButton(
                        onClick = { showDeleteConfirm = true },
                        enabled = !isSaving,
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = MaterialTheme.colorScheme.error
                        ),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f)),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .height(54.dp)
                            .testTag("delete_subscription_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = strings.actionDelete
                        )
                    }
                }

                Button(
                    onClick = {
                        val trimmed = name.trim()
                        val parsedPrice = priceText.replace(',', '.').toDoubleOrNull()
                        when {
                            trimmed.isEmpty() -> validationError = strings.errorNameRequired
                            parsedPrice == null || parsedPrice <= 0.0 || parsedPrice > 1_000_000.0 -> {
                                validationError = strings.errorPriceInvalid
                            }
                            else -> {
                                validationError = null
                                if (editingSubscription == null) {
                                    onSaveNew(
                                        trimmed,
                                        category,
                                        parsedPrice,
                                        currency,
                                        cycle,
                                        nextBillingEpochDay,
                                        reminderDaysBefore,
                                        reminderEnabled,
                                        isTrial,
                                        colorIndex,
                                        notes.ifBlank { null }
                                    )
                                } else {
                                    onUpdateExisting(
                                        editingSubscription.id,
                                        trimmed,
                                        category,
                                        parsedPrice,
                                        currency,
                                        cycle,
                                        nextBillingEpochDay,
                                        reminderDaysBefore,
                                        reminderEnabled,
                                        editingSubscription.paused,
                                        isTrial,
                                        colorIndex,
                                        notes.ifBlank { null }
                                    )
                                }
                            }
                        }
                    },
                    enabled = !isSaving,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(54.dp)
                        .testTag("save_subscription_button")
                ) {
                    if (isSaving) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(22.dp),
                            color = MaterialTheme.colorScheme.onPrimary,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Text(
                            text = if (isEdit) strings.actionUpdate else strings.actionSave,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }

    if (showDatePicker) {
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = DateHelper.utcMillisFromEpochDay(nextBillingEpochDay)
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { millis ->
                            nextBillingEpochDay = DateHelper.epochDayFromUtcMillis(millis)
                        }
                        showDatePicker = false
                    }
                ) {
                    Text(strings.actionSave)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text(strings.actionCancel)
                }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }

    if (showDeleteConfirm && editingSubscription != null) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text(strings.deleteConfirmTitle) },
            text = {
                Text(strings.deleteConfirmBody(editingSubscription.name))
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        onDelete(editingSubscription)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    ),
                    modifier = Modifier.testTag("confirm_delete_subscription_button")
                ) {
                    Text(strings.actionDelete)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text(strings.actionCancel)
                }
            }
        )
    }
}
