package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.BrightnessAuto
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.PersonOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.auth.onGoogleSignInClicked
import com.example.data.ThemePreference
import com.example.i18n.AppLanguage
import com.example.i18n.LocalAppStrings
import com.example.ui.components.LiquidGlassBackground
import com.example.ui.components.LiquidGlassCard
import com.example.ui.theme.MintBright
import com.example.ui.theme.MintVibrant
import com.example.ui.theme.PineTealDeep
import com.example.ui.theme.PineTealMid

@Composable
fun OnboardingScreen(
    selectedLanguage: AppLanguage,
    selectedTheme: ThemePreference,
    isDarkActive: Boolean,
    onSelectLanguage: (AppLanguage) -> Unit,
    onSelectTheme: (ThemePreference) -> Unit,
    onGoogleSignInSuccess: () -> Unit,
    onContinueAsGuest: () -> Unit,
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var step by remember { mutableIntStateOf(0) } // 0 = Language, 1 = Theme, 2 = Cloud / Guest
    var isSigningIn by remember { mutableStateOf(false) }
    var authError by remember { mutableStateOf<String?>(null) }

    BackHandler(enabled = step > 0) {
        step -= 1
    }

    LiquidGlassBackground(darkTheme = isDarkActive) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top Header Row: Back Button + Brand Glass Pill + Step Indicators
            Row(
                modifier = Modifier
                    .widthIn(max = 540.dp)
                    .fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (step > 0) {
                    IconButton(
                        onClick = { step -= 1 },
                        modifier = Modifier.testTag("onboarding_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = strings.onboardingBack,
                            tint = MaterialTheme.colorScheme.onBackground
                        )
                    }
                } else {
                    LiquidGlassCard(
                        darkTheme = isDarkActive,
                        cornerRadius = 50.dp
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(MintVibrant)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = strings.appName,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                        }
                    }
                }

                // Animated Step Pills
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    repeat(3) { idx ->
                        val width by animateDpAsState(
                            targetValue = if (idx == step) 28.dp else 8.dp,
                            animationSpec = spring(dampingRatio = 0.72f, stiffness = 340f),
                            label = "step_dot_$idx"
                        )
                        Box(
                            modifier = Modifier
                                .height(8.dp)
                                .width(width)
                                .clip(CircleShape)
                                .background(
                                    if (idx <= step) {
                                        MintVibrant
                                    } else {
                                        MaterialTheme.colorScheme.onBackground.copy(alpha = 0.22f)
                                    }
                                )
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Animated Step Content
            Box(
                modifier = Modifier
                    .widthIn(max = 540.dp)
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                AnimatedContent(
                    targetState = step,
                    transitionSpec = {
                        val forward = targetState > initialState
                        val slideIn = slideInHorizontally(
                            animationSpec = spring(dampingRatio = 0.82f, stiffness = 320f)
                        ) { fullWidth -> if (forward) fullWidth / 3 else -fullWidth / 3 } +
                            fadeIn(tween(260))
                        val slideOut = slideOutHorizontally(
                            animationSpec = tween(220)
                        ) { fullWidth -> if (forward) -fullWidth / 4 else fullWidth / 4 } +
                            fadeOut(tween(200))
                        (slideIn togetherWith slideOut).using(SizeTransform(clip = false))
                    },
                    label = "onboarding_step_content"
                ) { currentStep ->
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        when (currentStep) {
                            0 -> LanguageStepContent(
                                selectedLanguage = selectedLanguage,
                                darkTheme = isDarkActive,
                                onSelectLanguage = onSelectLanguage
                            )

                            1 -> ThemeStepContent(
                                selectedTheme = selectedTheme,
                                darkTheme = isDarkActive,
                                onSelectTheme = onSelectTheme
                            )

                            else -> AccountStepContent(
                                darkTheme = isDarkActive,
                                isSigningIn = isSigningIn,
                                authError = authError,
                                onGoogleClick = {
                                    authError = null
                                    isSigningIn = true
                                    onGoogleSignInClicked(
                                        context = context,
                                        credentialManager = credentialManager,
                                        strings = strings,
                                        onAuthSuccess = {
                                            isSigningIn = false
                                            onGoogleSignInSuccess()
                                        },
                                        onAuthError = { msg ->
                                            isSigningIn = false
                                            authError = msg
                                        },
                                        scope = scope,
                                        onAuthCancelled = {
                                            isSigningIn = false
                                        }
                                    )
                                },
                                onGuestClick = onContinueAsGuest
                            )
                        }
                    }
                }
            }

            // Bottom Primary Navigation Button for Steps 0 & 1
            AnimatedVisibility(visible = step < 2) {
                Column(
                    modifier = Modifier
                        .widthIn(max = 540.dp)
                        .fillMaxWidth()
                        .padding(top = 12.dp)
                ) {
                    Button(
                        onClick = { step += 1 },
                        shape = RoundedCornerShape(18.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp)
                            .testTag("onboarding_next_button")
                    ) {
                        Text(
                            text = strings.onboardingNext,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LanguageStepContent(
    selectedLanguage: AppLanguage,
    darkTheme: Boolean,
    onSelectLanguage: (AppLanguage) -> Unit,
) {
    val strings = LocalAppStrings.current

    LiquidGlassCard(
        darkTheme = darkTheme,
        cornerRadius = 26.dp,
        modifier = Modifier
            .fillMaxWidth()
            .height(176.dp)
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_auth_hero_1797713406475),
            contentDescription = strings.onboardingWelcomeBadge,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Transparent, PineTealDeep.copy(alpha = 0.72f))
                    )
                )
        )
        Row(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Language,
                contentDescription = null,
                tint = MintBright,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = strings.onboardingWelcomeBadge,
                style = MaterialTheme.typography.labelLarge,
                color = Color.White
            )
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = strings.onboardingLangTitle,
            style = MaterialTheme.typography.headlineLarge,
            color = MaterialTheme.colorScheme.onBackground
        )
        Text(
            text = strings.onboardingLangSubtitle,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        AppLanguage.entries.forEach { lang ->
            val selected = lang == selectedLanguage
            LiquidGlassCard(
                darkTheme = darkTheme,
                cornerRadius = 18.dp,
                highlighted = selected,
                onClick = { onSelectLanguage(lang) },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("onboarding_lang_${lang.code}")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Surface(
                            color = if (selected) {
                                MintVibrant.copy(alpha = 0.22f)
                            } else {
                                MaterialTheme.colorScheme.onBackground.copy(alpha = 0.08f)
                            },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.size(38.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = lang.badge,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = if (selected) {
                                        MintVibrant
                                    } else {
                                        MaterialTheme.colorScheme.onBackground
                                    }
                                )
                            }
                        }
                        Text(
                            text = lang.nativeName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }

                    if (selected) {
                        Surface(
                            color = MintVibrant,
                            shape = CircleShape,
                            modifier = Modifier.size(26.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ThemeStepContent(
    selectedTheme: ThemePreference,
    darkTheme: Boolean,
    onSelectTheme: (ThemePreference) -> Unit,
) {
    val strings = LocalAppStrings.current

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = strings.onboardingThemeTitle,
            style = MaterialTheme.typography.headlineLarge,
            color = MaterialTheme.colorScheme.onBackground
        )
        Text(
            text = strings.onboardingThemeSubtitle,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }

    // Live Liquid Glass Preview Card morphing in real time
    LiquidGlassCard(
        darkTheme = darkTheme,
        cornerRadius = 26.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = strings.onboardingThemePreviewLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Surface(
                    color = MintVibrant.copy(alpha = 0.2f),
                    shape = RoundedCornerShape(50.dp)
                ) {
                    Text(
                        text = if (darkTheme) strings.themeDark else strings.themeLight,
                        style = MaterialTheme.typography.labelMedium,
                        color = MintVibrant,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Text(
                text = "1.249,90 ₺",
                style = MaterialTheme.typography.displaySmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )

            Text(
                text = strings.onboardingThemePreviewSub,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            // Mini glass subscription chips
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MiniPreviewChip(label = "Netflix", color = Color(0xFFE11D48), darkTheme = darkTheme)
                MiniPreviewChip(label = "Spotify", color = Color(0xFF10B981), darkTheme = darkTheme)
                MiniPreviewChip(label = "iCloud+", color = Color(0xFF2563EB), darkTheme = darkTheme)
            }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        ThemeOptionGlassCard(
            title = strings.themeLight,
            icon = Icons.Rounded.LightMode,
            selected = selectedTheme == ThemePreference.LIGHT,
            darkTheme = darkTheme,
            tag = "onboarding_theme_light",
            onClick = { onSelectTheme(ThemePreference.LIGHT) }
        )
        ThemeOptionGlassCard(
            title = strings.themeDark,
            icon = Icons.Rounded.DarkMode,
            selected = selectedTheme == ThemePreference.DARK,
            darkTheme = darkTheme,
            tag = "onboarding_theme_dark",
            onClick = { onSelectTheme(ThemePreference.DARK) }
        )
        ThemeOptionGlassCard(
            title = strings.themeSystem,
            icon = Icons.Rounded.BrightnessAuto,
            selected = selectedTheme == ThemePreference.SYSTEM,
            darkTheme = darkTheme,
            tag = "onboarding_theme_system",
            onClick = { onSelectTheme(ThemePreference.SYSTEM) }
        )
    }
}

@Composable
private fun MiniPreviewChip(
    label: String,
    color: Color,
    darkTheme: Boolean,
) {
    Surface(
        color = if (darkTheme) Color.White.copy(alpha = 0.08f) else Color.White.copy(alpha = 0.72f),
        shape = RoundedCornerShape(12.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(color)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
        }
    }
}

@Composable
private fun ThemeOptionGlassCard(
    title: String,
    icon: ImageVector,
    selected: Boolean,
    darkTheme: Boolean,
    tag: String,
    onClick: () -> Unit,
) {
    LiquidGlassCard(
        darkTheme = darkTheme,
        cornerRadius = 18.dp,
        highlighted = selected,
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .testTag(tag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Surface(
                    color = if (selected) {
                        MintVibrant.copy(alpha = 0.22f)
                    } else {
                        MaterialTheme.colorScheme.onBackground.copy(alpha = 0.08f)
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = if (selected) MintVibrant else MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
            if (selected) {
                Surface(
                    color = MintVibrant,
                    shape = CircleShape,
                    modifier = Modifier.size(26.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AccountStepContent(
    darkTheme: Boolean,
    isSigningIn: Boolean,
    authError: String?,
    onGoogleClick: () -> Unit,
    onGuestClick: () -> Unit,
) {
    val strings = LocalAppStrings.current

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = strings.onboardingAccountTitle,
            style = MaterialTheme.typography.headlineLarge,
            color = MaterialTheme.colorScheme.onBackground
        )
        Text(
            text = strings.onboardingAccountSubtitle,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }

    // Cloud Sync Benefits Liquid Glass Card
    LiquidGlassCard(
        darkTheme = darkTheme,
        cornerRadius = 24.dp,
        highlighted = true,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            AccountBenefitRow(
                icon = Icons.Rounded.Devices,
                text = strings.onboardingCloudBenefit1
            )
            AccountBenefitRow(
                icon = Icons.Rounded.CloudDone,
                text = strings.onboardingCloudBenefit2
            )

            if (authError != null) {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = authError,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            Button(
                onClick = onGoogleClick,
                enabled = !isSigningIn,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = PineTealDeep,
                    contentColor = Color.White
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("google_sign_in_button")
            ) {
                if (isSigningIn) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        color = Color.White,
                        strokeWidth = 2.dp
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = strings.authLoading,
                        style = MaterialTheme.typography.titleMedium
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.AccountCircle,
                        contentDescription = null,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = strings.authGoogleButton,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }

    // Guest Option Liquid Glass Card
    LiquidGlassCard(
        darkTheme = darkTheme,
        cornerRadius = 22.dp,
        onClick = { if (!isSigningIn) onGuestClick() },
        modifier = Modifier
            .fillMaxWidth()
            .testTag("continue_guest_button")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.09f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.size(38.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.PersonOutline,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Text(
                    text = strings.onboardingContinueGuest,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
            Text(
                text = strings.onboardingGuestNote,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun AccountBenefitRow(
    icon: ImageVector,
    text: String,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Surface(
            color = MintVibrant.copy(alpha = 0.18f),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.size(36.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MintVibrant,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onBackground
        )
    }
}
