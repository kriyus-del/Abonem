package com.example

import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.PieChart
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Subscriptions
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.PersonOutline
import androidx.compose.material.icons.rounded.PieChart
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Subscriptions
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.isFirebaseConfigured
import com.example.auth.signOut
import com.example.data.AbonemDatabase
import com.example.data.AppPreferencesManager
import com.example.data.CloudSubscriptionRepository
import com.example.data.LocalSubscriptionRepository
import com.example.data.Subscription
import com.example.data.ThemePreference
import com.example.i18n.AppLanguage
import com.example.i18n.AppStrings
import com.example.i18n.LocalAppLanguage
import com.example.i18n.LocalAppStrings
import com.example.i18n.stringsFor
import com.example.reminders.ReminderScheduler
import com.example.ui.screens.AddEditSubscriptionSheet
import com.example.ui.screens.AnalyticsScreen
import com.example.ui.screens.CalendarScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.OverviewScreen
import com.example.ui.screens.RemindersSettingsScreen
import com.example.ui.theme.AbonemTheme
import com.example.ui.theme.MintVibrant
import com.example.viewmodel.SubscriptionViewModel
import com.example.viewmodel.UiState
import com.example.widget.AbonemWidgetProvider
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        ReminderScheduler.ensureChannel(this)

        setContent {
            val prefsManager = remember { AppPreferencesManager(applicationContext) }
            val prefs by prefsManager.state.collectAsStateWithLifecycle()

            val systemDark = isSystemInDarkTheme()
            val isDarkTheme = when (prefs.theme) {
                ThemePreference.SYSTEM -> systemDark
                ThemePreference.LIGHT -> false
                ThemePreference.DARK -> true
            }

            DisposableEffect(isDarkTheme) {
                enableEdgeToEdge(
                    statusBarStyle = if (isDarkTheme) {
                        SystemBarStyle.dark(AndroidColor.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
                    },
                    navigationBarStyle = if (isDarkTheme) {
                        SystemBarStyle.dark(AndroidColor.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
                    }
                )
                onDispose {}
            }

            val firebaseReady = remember { isFirebaseConfigured(applicationContext) }
            var currentUser by remember {
                mutableStateOf<FirebaseUser?>(if (firebaseReady) Firebase.auth.currentUser else null)
            }
            DisposableEffect(firebaseReady) {
                if (!firebaseReady) {
                    onDispose {}
                } else {
                    val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
                        currentUser = firebaseAuth.currentUser
                    }
                    Firebase.auth.addAuthStateListener(listener)
                    onDispose { Firebase.auth.removeAuthStateListener(listener) }
                }
            }

            val context = LocalContext.current
            val scope = rememberCoroutineScope()
            val credentialManager = remember(context) { CredentialManager.create(context) }

            val strings = remember(prefs.language) { stringsFor(prefs.language) }

            CompositionLocalProvider(
                LocalAppStrings provides strings,
                LocalAppLanguage provides prefs.language
            ) {
                AbonemTheme(darkTheme = isDarkTheme) {
                    val destination: RootDestination = when {
                        !prefs.onboardingCompleted -> RootDestination.Onboarding
                        currentUser != null -> RootDestination.CloudApp(currentUser!!)
                        prefs.guestMode -> RootDestination.GuestApp
                        else -> RootDestination.Onboarding
                    }

                    AnimatedContent(
                        targetState = destination,
                        transitionSpec = {
                            (fadeIn(tween(340)) + scaleIn(initialScale = 0.97f, animationSpec = tween(340))) togetherWith
                                fadeOut(tween(240))
                        },
                        contentKey = { dest ->
                            when (dest) {
                                RootDestination.Onboarding -> "onboarding"
                                RootDestination.GuestApp -> "guest"
                                is RootDestination.CloudApp -> "cloud_${dest.user.uid}"
                            }
                        },
                        label = "root_navigation_transition"
                    ) { dest ->
                        when (dest) {
                            RootDestination.Onboarding -> {
                                OnboardingScreen(
                                    selectedLanguage = prefs.language,
                                    selectedTheme = prefs.theme,
                                    isDarkActive = isDarkTheme,
                                    onSelectLanguage = { lang ->
                                        prefsManager.setLanguage(lang)
                                        ReminderScheduler.ensureChannel(applicationContext)
                                        AbonemWidgetProvider.refreshAll(applicationContext)
                                    },
                                    onSelectTheme = { theme ->
                                        prefsManager.setTheme(theme)
                                    },
                                    onGoogleSignInSuccess = {
                                        prefsManager.enterCloudMode()
                                    },
                                    onContinueAsGuest = {
                                        if (firebaseReady && Firebase.auth.currentUser != null) {
                                            signOut(credentialManager, scope) {
                                                prefsManager.enterGuestMode()
                                            }
                                        } else {
                                            prefsManager.enterGuestMode()
                                        }
                                    }
                                )
                            }

                            is RootDestination.CloudApp -> {
                                val user = dest.user
                                key("cloud_${user.uid}") {
                                    val viewModel: SubscriptionViewModel = viewModel(
                                        key = "cloud_${user.uid}",
                                        factory = viewModelFactory {
                                            initializer {
                                                val app = checkNotNull(this[APPLICATION_KEY]) {
                                                    "APPLICATION_KEY missing from CreationExtras"
                                                }
                                                val db = FirebaseFirestore.getInstance(
                                                    app.getString(R.string.firestore_database_id)
                                                )
                                                val localDao = AbonemDatabase.getInstance(app).subscriptionDao()
                                                SubscriptionViewModel(
                                                    repository = CloudSubscriptionRepository(db, user.uid),
                                                    appContext = app.applicationContext,
                                                    localDaoForMigration = localDao
                                                )
                                            }
                                        }
                                    )
                                    AbonemAppShell(
                                        viewModel = viewModel,
                                        selectedLanguage = prefs.language,
                                        selectedTheme = prefs.theme,
                                        isDarkTheme = isDarkTheme,
                                        isCloudBacked = true,
                                        userEmail = user.email,
                                        userDisplayName = user.displayName,
                                        onSelectLanguage = { lang ->
                                            prefsManager.setLanguage(lang)
                                            ReminderScheduler.ensureChannel(applicationContext)
                                            AbonemWidgetProvider.refreshAll(applicationContext)
                                        },
                                        onSelectTheme = { prefsManager.setTheme(it) },
                                        onGoogleSignInSuccess = { prefsManager.enterCloudMode() },
                                        onSignOutClick = {
                                            signOut(credentialManager, scope) {
                                                prefsManager.reopenOnboarding()
                                            }
                                        },
                                        onReopenOnboarding = { prefsManager.reopenOnboarding() }
                                    )
                                }
                            }

                            RootDestination.GuestApp -> {
                                key("guest_local") {
                                    val viewModel: SubscriptionViewModel = viewModel(
                                        key = "guest_local",
                                        factory = viewModelFactory {
                                            initializer {
                                                val app = checkNotNull(this[APPLICATION_KEY]) {
                                                    "APPLICATION_KEY missing from CreationExtras"
                                                }
                                                val localDao = AbonemDatabase.getInstance(app).subscriptionDao()
                                                SubscriptionViewModel(
                                                    repository = LocalSubscriptionRepository(localDao),
                                                    appContext = app.applicationContext
                                                )
                                            }
                                        }
                                    )
                                    AbonemAppShell(
                                        viewModel = viewModel,
                                        selectedLanguage = prefs.language,
                                        selectedTheme = prefs.theme,
                                        isDarkTheme = isDarkTheme,
                                        isCloudBacked = false,
                                        userEmail = null,
                                        userDisplayName = null,
                                        onSelectLanguage = { lang ->
                                            prefsManager.setLanguage(lang)
                                            ReminderScheduler.ensureChannel(applicationContext)
                                            AbonemWidgetProvider.refreshAll(applicationContext)
                                        },
                                        onSelectTheme = { prefsManager.setTheme(it) },
                                        onGoogleSignInSuccess = { prefsManager.enterCloudMode() },
                                        onSignOutClick = { prefsManager.reopenOnboarding() },
                                        onReopenOnboarding = { prefsManager.reopenOnboarding() }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private sealed interface RootDestination {
    data object Onboarding : RootDestination
    data object GuestApp : RootDestination
    data class CloudApp(val user: FirebaseUser) : RootDestination
}

private enum class AppTab(
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
) {
    OVERVIEW(
        Icons.Rounded.Subscriptions,
        Icons.Outlined.Subscriptions,
        "nav_tab_overview"
    ),
    CALENDAR(
        Icons.Rounded.CalendarMonth,
        Icons.Outlined.CalendarMonth,
        "nav_tab_calendar"
    ),
    ANALYTICS(
        Icons.Rounded.PieChart,
        Icons.Outlined.PieChart,
        "nav_tab_analytics"
    ),
    REMINDERS(
        Icons.Rounded.Settings,
        Icons.Outlined.Settings,
        "nav_tab_reminders"
    );

    fun label(strings: AppStrings): String = when (this) {
        OVERVIEW -> strings.navSubscriptions
        CALENDAR -> strings.navCalendar
        ANALYTICS -> strings.navAnalytics
        REMINDERS -> strings.navReminders
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AbonemAppShell(
    viewModel: SubscriptionViewModel,
    selectedLanguage: AppLanguage,
    selectedTheme: ThemePreference,
    isDarkTheme: Boolean,
    isCloudBacked: Boolean,
    userEmail: String?,
    userDisplayName: String?,
    onSelectLanguage: (AppLanguage) -> Unit,
    onSelectTheme: (ThemePreference) -> Unit,
    onGoogleSignInSuccess: () -> Unit,
    onSignOutClick: () -> Unit,
    onReopenOnboarding: () -> Unit,
) {
    val strings = LocalAppStrings.current
    val dashboardState by viewModel.dashboardState.collectAsStateWithLifecycle()
    val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()
    val isSaving by viewModel.isSaving.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    var currentTab by remember { mutableStateOf(AppTab.OVERVIEW) }
    var showAddEditSheet by remember { mutableStateOf(false) }
    var editingSubscription by remember { mutableStateOf<Subscription?>(null) }

    LaunchedEffect(snackbarMessage) {
        val msg = snackbarMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearSnackbar()
        }
    }

    // System back returns to Home tab when on secondary tabs
    BackHandler(enabled = currentTab != AppTab.OVERVIEW) {
        currentTab = AppTab.OVERVIEW
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavigationRail = maxWidth >= 700.dp

        Row(modifier = Modifier.fillMaxSize()) {
            if (useNavigationRail) {
                NavigationRail(
                    containerColor = MaterialTheme.colorScheme.surface,
                    header = {
                        Spacer(modifier = Modifier.height(12.dp))
                        FloatingActionButton(
                            onClick = {
                                editingSubscription = null
                                showAddEditSheet = true
                            },
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.testTag("add_subscription_rail_fab")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = strings.overviewAddFab
                            )
                        }
                    },
                    modifier = Modifier.fillMaxHeight()
                ) {
                    Spacer(modifier = Modifier.height(16.dp))
                    AppTab.entries.forEach { tab ->
                        val selected = currentTab == tab
                        val label = tab.label(strings)
                        NavigationRailItem(
                            selected = selected,
                            onClick = { currentTab = tab },
                            icon = {
                                Icon(
                                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                    contentDescription = label
                                )
                            },
                            label = { Text(label) },
                            modifier = Modifier.testTag(tab.testTag)
                        )
                    }
                }
            }

            Scaffold(
                contentWindowInsets = WindowInsets.safeDrawing,
                containerColor = MaterialTheme.colorScheme.background,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                topBar = {
                    TopAppBar(
                        title = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = strings.appName,
                                    style = MaterialTheme.typography.headlineMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Surface(
                                    color = if (isCloudBacked) {
                                        MintVibrant.copy(alpha = 0.14f)
                                    } else {
                                        MaterialTheme.colorScheme.surfaceVariant
                                    },
                                    shape = RoundedCornerShape(50.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (isCloudBacked) {
                                                Icons.Rounded.CloudDone
                                            } else {
                                                Icons.Rounded.PersonOutline
                                            },
                                            contentDescription = if (isCloudBacked) {
                                                strings.settingsCloudSynced
                                            } else {
                                                strings.settingsLocalOnly
                                            },
                                            tint = if (isCloudBacked) {
                                                MintVibrant
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            },
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }
                            }
                        },
                        actions = {
                            IconButton(
                                onClick = {
                                    onSelectTheme(
                                        if (isDarkTheme) ThemePreference.LIGHT else ThemePreference.DARK
                                    )
                                },
                                modifier = Modifier.testTag("topbar_theme_toggle")
                            ) {
                                Icon(
                                    imageVector = if (isDarkTheme) {
                                        Icons.Rounded.LightMode
                                    } else {
                                        Icons.Rounded.DarkMode
                                    },
                                    contentDescription = if (isDarkTheme) {
                                        strings.themeLight
                                    } else {
                                        strings.themeDark
                                    }
                                )
                            }
                        },
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = MaterialTheme.colorScheme.background
                        )
                    )
                },
                bottomBar = {
                    if (!useNavigationRail) {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface,
                            tonalElevation = 4.dp
                        ) {
                            AppTab.entries.forEach { tab ->
                                val selected = currentTab == tab
                                val label = tab.label(strings)
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { currentTab = tab },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = label
                                        )
                                    },
                                    label = { Text(label) },
                                    modifier = Modifier.testTag(tab.testTag)
                                )
                            }
                        }
                    }
                },
                floatingActionButton = {
                    if (!useNavigationRail && currentTab != AppTab.REMINDERS) {
                        ExtendedFloatingActionButton(
                            onClick = {
                                editingSubscription = null
                                showAddEditSheet = true
                            },
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                            shape = RoundedCornerShape(18.dp),
                            icon = {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = null
                                )
                            },
                            text = {
                                Text(
                                    text = strings.overviewAddFab,
                                    style = MaterialTheme.typography.labelLarge
                                )
                            },
                            modifier = Modifier.testTag("add_subscription_fab")
                        )
                    }
                },
                modifier = Modifier.weight(1f)
            ) { innerPadding ->
                when (val state = dashboardState) {
                    UiState.Loading -> {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(innerPadding)
                        ) {
                            CircularProgressIndicator()
                        }
                    }

                    is UiState.Error -> {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(innerPadding)
                                .padding(24.dp)
                        ) {
                            Surface(
                                color = MaterialTheme.colorScheme.errorContainer,
                                shape = RoundedCornerShape(20.dp)
                            ) {
                                Column(
                                    modifier = Modifier.padding(20.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ErrorOutline,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onErrorContainer,
                                        modifier = Modifier.size(34.dp)
                                    )
                                    Text(
                                        text = state.message,
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = MaterialTheme.colorScheme.onErrorContainer
                                    )
                                }
                            }
                        }
                    }

                    is UiState.Success -> {
                        val data = state.data
                        when (currentTab) {
                            AppTab.OVERVIEW -> OverviewScreen(
                                data = data,
                                onAddClick = {
                                    editingSubscription = null
                                    showAddEditSheet = true
                                },
                                onSubscriptionClick = { sub ->
                                    editingSubscription = sub
                                    showAddEditSheet = true
                                },
                                onMarkRenewed = { viewModel.markRenewed(it) },
                                modifier = Modifier.padding(innerPadding)
                            )

                            AppTab.CALENDAR -> CalendarScreen(
                                data = data,
                                onSubscriptionClick = { sub ->
                                    editingSubscription = sub
                                    showAddEditSheet = true
                                },
                                modifier = Modifier.padding(innerPadding)
                            )

                            AppTab.ANALYTICS -> AnalyticsScreen(
                                data = data,
                                onSubscriptionClick = { sub ->
                                    editingSubscription = sub
                                    showAddEditSheet = true
                                },
                                modifier = Modifier.padding(innerPadding)
                            )

                            AppTab.REMINDERS -> RemindersSettingsScreen(
                                data = data,
                                selectedLanguage = selectedLanguage,
                                selectedTheme = selectedTheme,
                                onSelectLanguage = onSelectLanguage,
                                onSelectTheme = onSelectTheme,
                                isCloudBacked = isCloudBacked,
                                userEmail = userEmail,
                                userDisplayName = userDisplayName,
                                onGoogleSignInSuccess = onGoogleSignInSuccess,
                                onSignOutClick = onSignOutClick,
                                onReopenOnboarding = onReopenOnboarding,
                                onSaveSettings = { budget, curr, enabled, days, msg ->
                                    viewModel.updateSettings(budget, curr, enabled, days, msg)
                                },
                                onSubscriptionClick = { sub ->
                                    editingSubscription = sub
                                    showAddEditSheet = true
                                },
                                onShowMessage = { viewModel.showMessage(it) },
                                modifier = Modifier.padding(innerPadding)
                            )
                        }

                        if (showAddEditSheet) {
                            AddEditSubscriptionSheet(
                                editingSubscription = editingSubscription,
                                defaultCurrency = data.settings.currencyEnum,
                                defaultReminderDays = data.settings.defaultReminderDaysBefore,
                                isSaving = isSaving,
                                onDismiss = { showAddEditSheet = false },
                                onSaveNew = { name, cat, price, curr, cycle, nextDay, remDays, remOn, isTrial, colorIdx, notes ->
                                    viewModel.addSubscription(
                                        name = name,
                                        category = cat,
                                        price = price,
                                        currency = curr,
                                        billingCycle = cycle,
                                        nextBillingEpochDay = nextDay,
                                        reminderDaysBefore = remDays,
                                        reminderEnabled = remOn,
                                        isTrial = isTrial,
                                        colorIndex = colorIdx,
                                        notes = notes,
                                        onSuccess = { showAddEditSheet = false }
                                    )
                                },
                                onUpdateExisting = { id, name, cat, price, curr, cycle, nextDay, remDays, remOn, paused, isTrial, colorIdx, notes ->
                                    viewModel.updateSubscription(
                                        subscriptionId = id,
                                        name = name,
                                        category = cat,
                                        price = price,
                                        currency = curr,
                                        billingCycle = cycle,
                                        nextBillingEpochDay = nextDay,
                                        reminderDaysBefore = remDays,
                                        reminderEnabled = remOn,
                                        paused = paused,
                                        isTrial = isTrial,
                                        colorIndex = colorIdx,
                                        notes = notes,
                                        onSuccess = { showAddEditSheet = false }
                                    )
                                },
                                onTogglePause = { viewModel.togglePaused(it) },
                                onMarkRenewed = { viewModel.markRenewed(it) },
                                onDelete = { sub ->
                                    viewModel.deleteSubscription(sub) {
                                        showAddEditSheet = false
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}
