package com.example.viewmodel

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppPreferencesManager
import com.example.data.BillingCycle
import com.example.data.CloudSubscriptionRepository
import com.example.data.CurrencyCode
import com.example.data.DateHelper
import com.example.data.Subscription
import com.example.data.SubscriptionCategory
import com.example.data.SubscriptionDao
import com.example.data.SubscriptionDataSource
import com.example.data.UserSettings
import com.example.i18n.stringsFor
import com.example.reminders.ReminderScheduler
import com.example.widget.WidgetSnapshotStore
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

data class CategorySpend(
    val category: SubscriptionCategory,
    val monthlyAmount: Double,
    val yearlyAmount: Double,
    val count: Int,
    val shareFraction: Float,
)

data class CycleSpend(
    val cycle: BillingCycle,
    val count: Int,
    val monthlyEquivalent: Double,
)

data class DashboardData(
    val subscriptions: List<Subscription>,
    val settings: UserSettings,
    val primaryCurrency: CurrencyCode,
    val primaryMonthlyTotal: Double,
    val primaryYearlyTotal: Double,
    val primaryDailyAverage: Double,
    val otherCurrencyMonthlyTotals: Map<CurrencyCode, Double>,
    val activeCount: Int,
    val pausedCount: Int,
    val trialCount: Int,
    val upcomingRenewals: List<Subscription>,
    val categoryBreakdown: List<CategorySpend>,
    val cycleBreakdown: List<CycleSpend>,
    val topExpensive: List<Subscription>,
    val todayEpochDay: Long,
    val isCloudBacked: Boolean,
)

enum class SubscriptionSort {
    NEXT_DATE,
    HIGHEST_PRICE,
    NAME
}

class SubscriptionViewModel(
    private val repository: SubscriptionDataSource,
    private val appContext: Context,
    private val localDaoForMigration: SubscriptionDao? = null,
) : ViewModel() {

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    private val _isSaving = MutableStateFlow(false)
    val isSaving: StateFlow<Boolean> = _isSaving.asStateFlow()

    init {
        // When a guest signs in with Google, migrate any locally-saved guest subscriptions into Firestore
        if (repository is CloudSubscriptionRepository && localDaoForMigration != null) {
            viewModelScope.launch {
                try {
                    val count = repository.migrateLocalSubscriptionsIfNeeded(localDaoForMigration)
                    if (count > 0) {
                        val strings = stringsFor(AppPreferencesManager.readLanguage(appContext))
                        _snackbarMessage.value = strings.msgCloudSyncedMigration(count)
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Log.w(TAG, "Local-to-cloud migration skipped: ${e.message}")
                }
            }
        }
    }

    val dashboardState: StateFlow<UiState<DashboardData>> = combine(
        repository.observeSubscriptions(),
        repository.observeUserSettings()
    ) { subs, settings ->
        buildDashboardData(subs, settings)
    }
        .onEach { data ->
            ReminderScheduler.syncReminders(
                context = appContext,
                subscriptions = data.subscriptions,
                globalEnabled = data.settings.notificationsEnabled
            )
            WidgetSnapshotStore.saveAndRefresh(
                context = appContext,
                primaryCurrency = data.primaryCurrency,
                primaryMonthlyTotal = data.primaryMonthlyTotal,
                activeCount = data.activeCount,
                subscriptions = data.subscriptions
            )
        }
        .combine(MutableStateFlow(Unit)) { data, _ -> UiState.Success(data) as UiState<DashboardData> }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing subscription dashboard", rootError)
            val strings = stringsFor(AppPreferencesManager.readLanguage(appContext))
            emit(UiState.Error(rootError.localizedMessage ?: strings.errorGeneric))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    fun clearSnackbar() {
        _snackbarMessage.value = null
    }

    fun showMessage(message: String) {
        _snackbarMessage.value = message
    }

    private fun currentStrings() = stringsFor(AppPreferencesManager.readLanguage(appContext))

    fun addSubscription(
        name: String,
        category: SubscriptionCategory,
        price: Double,
        currency: CurrencyCode,
        billingCycle: BillingCycle,
        nextBillingEpochDay: Long,
        reminderDaysBefore: Long,
        reminderEnabled: Boolean,
        isTrial: Boolean,
        colorIndex: Int,
        notes: String?,
        onSuccess: () -> Unit,
    ) {
        viewModelScope.launch {
            _isSaving.value = true
            val result = repository.addSubscription(
                name = name,
                category = category,
                price = price,
                currency = currency,
                billingCycle = billingCycle,
                nextBillingEpochDay = nextBillingEpochDay,
                reminderDaysBefore = reminderDaysBefore,
                reminderEnabled = reminderEnabled,
                isTrial = isTrial,
                colorIndex = colorIndex,
                notes = notes
            )
            _isSaving.value = false
            val strings = currentStrings()
            result.onSuccess {
                _snackbarMessage.value = strings.msgAdded(name)
                onSuccess()
            }.onFailure { err ->
                _snackbarMessage.value = err.localizedMessage ?: strings.errorGeneric
            }
        }
    }

    fun updateSubscription(
        subscriptionId: String,
        name: String,
        category: SubscriptionCategory,
        price: Double,
        currency: CurrencyCode,
        billingCycle: BillingCycle,
        nextBillingEpochDay: Long,
        reminderDaysBefore: Long,
        reminderEnabled: Boolean,
        paused: Boolean,
        isTrial: Boolean,
        colorIndex: Int,
        notes: String?,
        onSuccess: () -> Unit,
    ) {
        viewModelScope.launch {
            _isSaving.value = true
            val result = repository.updateSubscription(
                subscriptionId = subscriptionId,
                name = name,
                category = category,
                price = price,
                currency = currency,
                billingCycle = billingCycle,
                nextBillingEpochDay = nextBillingEpochDay,
                reminderDaysBefore = reminderDaysBefore,
                reminderEnabled = reminderEnabled,
                paused = paused,
                isTrial = isTrial,
                colorIndex = colorIndex,
                notes = notes
            )
            _isSaving.value = false
            val strings = currentStrings()
            result.onSuccess {
                _snackbarMessage.value = strings.msgUpdated(name)
                onSuccess()
            }.onFailure { err ->
                _snackbarMessage.value = err.localizedMessage ?: strings.errorGeneric
            }
        }
    }

    fun togglePaused(subscription: Subscription) {
        viewModelScope.launch {
            val newPaused = !subscription.paused
            val result = repository.togglePaused(subscription.id, newPaused)
            val strings = currentStrings()
            result.onSuccess {
                _snackbarMessage.value = if (newPaused) {
                    strings.msgPaused(subscription.name)
                } else {
                    strings.msgResumed(subscription.name)
                }
            }.onFailure { err ->
                _snackbarMessage.value = err.localizedMessage ?: strings.errorGeneric
            }
        }
    }

    fun markRenewed(subscription: Subscription) {
        viewModelScope.launch {
            val today = DateHelper.todayEpochDay()
            var nextDay = subscription.billingCycleEnum.advanceEpochDay(subscription.nextBillingEpochDay)
            var guard = 0
            while (nextDay <= today && guard < 24) {
                nextDay = subscription.billingCycleEnum.advanceEpochDay(nextDay)
                guard++
            }
            val result = repository.markRenewed(subscription.id, nextDay)
            val lang = AppPreferencesManager.readLanguage(appContext)
            val strings = stringsFor(lang)
            result.onSuccess {
                _snackbarMessage.value = strings.msgNextPayment(
                    subscription.name,
                    DateHelper.formatShortEpochDay(nextDay, lang.locale)
                )
            }.onFailure { err ->
                _snackbarMessage.value = err.localizedMessage ?: strings.errorGeneric
            }
        }
    }

    fun deleteSubscription(subscription: Subscription, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            _isSaving.value = true
            val result = repository.deleteSubscription(subscription.id)
            _isSaving.value = false
            val strings = currentStrings()
            result.onSuccess {
                _snackbarMessage.value = strings.msgDeleted(subscription.name)
                onSuccess()
            }.onFailure { err ->
                _snackbarMessage.value = err.localizedMessage ?: strings.errorGeneric
            }
        }
    }

    fun updateSettings(
        monthlyBudget: Double,
        defaultCurrency: CurrencyCode,
        notificationsEnabled: Boolean,
        defaultReminderDaysBefore: Long,
        feedbackMessage: String? = null,
    ) {
        viewModelScope.launch {
            val result = repository.saveUserSettings(
                monthlyBudget = monthlyBudget,
                defaultCurrency = defaultCurrency,
                notificationsEnabled = notificationsEnabled,
                defaultReminderDaysBefore = defaultReminderDaysBefore
            )
            result.onSuccess {
                if (feedbackMessage != null) {
                    _snackbarMessage.value = feedbackMessage
                }
            }.onFailure { err ->
                _snackbarMessage.value = err.localizedMessage ?: currentStrings().errorGeneric
            }
        }
    }

    private fun buildDashboardData(
        subscriptions: List<Subscription>,
        settings: UserSettings,
    ): DashboardData {
        val today = DateHelper.todayEpochDay()
        val primaryCurrency = settings.currencyEnum
        val activeSubs = subscriptions.filter { !it.paused }
        val pausedSubs = subscriptions.filter { it.paused }

        val primarySubs = activeSubs.filter { it.currencyEnum == primaryCurrency }
        val primaryMonthly = primarySubs.sumOf { it.monthlyEquivalent }
        val primaryYearly = primarySubs.sumOf { it.yearlyEquivalent }
        val primaryDaily = primaryYearly / 365.0

        val otherCurrencies = activeSubs
            .filter { it.currencyEnum != primaryCurrency }
            .groupBy { it.currencyEnum }
            .mapValues { (_, list) -> list.sumOf { it.monthlyEquivalent } }

        val upcoming = activeSubs
            .filter { it.daysUntilRenewal(today) <= 14L }
            .sortedBy { it.nextBillingEpochDay }

        val categoryBreakdown = primarySubs
            .groupBy { it.categoryEnum }
            .map { (cat, list) ->
                val monthly = list.sumOf { it.monthlyEquivalent }
                val yearly = list.sumOf { it.yearlyEquivalent }
                CategorySpend(
                    category = cat,
                    monthlyAmount = monthly,
                    yearlyAmount = yearly,
                    count = list.size,
                    shareFraction = if (primaryMonthly > 0.0) (monthly / primaryMonthly).toFloat() else 0f
                )
            }
            .sortedByDescending { it.monthlyAmount }

        val cycleBreakdown = BillingCycle.entries.mapNotNull { cycle ->
            val list = primarySubs.filter { it.billingCycleEnum == cycle }
            if (list.isEmpty()) null else CycleSpend(
                cycle = cycle,
                count = list.size,
                monthlyEquivalent = list.sumOf { it.monthlyEquivalent }
            )
        }.sortedByDescending { it.monthlyEquivalent }

        val topExpensive = primarySubs
            .sortedByDescending { it.monthlyEquivalent }
            .take(5)

        return DashboardData(
            subscriptions = subscriptions.sortedWith(
                compareBy<Subscription> { it.paused }.thenBy { it.nextBillingEpochDay }
            ),
            settings = settings,
            primaryCurrency = primaryCurrency,
            primaryMonthlyTotal = primaryMonthly,
            primaryYearlyTotal = primaryYearly,
            primaryDailyAverage = primaryDaily,
            otherCurrencyMonthlyTotals = otherCurrencies,
            activeCount = activeSubs.size,
            pausedCount = pausedSubs.size,
            trialCount = activeSubs.count { it.isTrial },
            upcomingRenewals = upcoming,
            categoryBreakdown = categoryBreakdown,
            cycleBreakdown = cycleBreakdown,
            topExpensive = topExpensive,
            todayEpochDay = today,
            isCloudBacked = repository.isCloudBacked
        )
    }

    private companion object {
        const val TAG = "SubscriptionVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
