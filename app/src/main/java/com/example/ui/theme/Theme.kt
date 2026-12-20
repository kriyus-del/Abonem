package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val LightColorScheme = lightColorScheme(
    primary = PineTealDark,
    onPrimary = Color.White,
    primaryContainer = PineTealSoft,
    onPrimaryContainer = PineTealDeep,
    secondary = MintVibrant,
    onSecondary = Color.White,
    secondaryContainer = MintContainerLight,
    onSecondaryContainer = MintContainerDark,
    tertiary = AmberWarm,
    onTertiary = Color.White,
    tertiaryContainer = AmberLight,
    onTertiaryContainer = AmberDark,
    error = CoralAlert,
    onError = Color.White,
    errorContainer = CoralContainerLight,
    onErrorContainer = CoralContainerDark,
    background = PaperBackground,
    onBackground = InkPrimary,
    surface = PaperSurface,
    onSurface = InkPrimary,
    surfaceVariant = PaperSurfaceVariant,
    onSurfaceVariant = InkSecondary,
    outline = PaperOutline,
    outlineVariant = Color(0xFFE5E2D9)
)

private val DarkColorScheme = darkColorScheme(
    primary = MintBright,
    onPrimary = PineTealDeep,
    primaryContainer = PineTealMid,
    onPrimaryContainer = PineTealSoft,
    secondary = MintVibrant,
    onSecondary = Color(0xFF042F22),
    secondaryContainer = MintContainerDark,
    onSecondaryContainer = MintContainerLight,
    tertiary = AmberWarm,
    onTertiary = Color(0xFF3E1C00),
    tertiaryContainer = AmberDark,
    onTertiaryContainer = AmberLight,
    error = Color(0xFFFB7185),
    onError = Color(0xFF4C0519),
    errorContainer = CoralContainerDark,
    onErrorContainer = CoralContainerLight,
    background = NoirBackground,
    onBackground = NoirInkPrimary,
    surface = NoirSurface,
    onSurface = NoirInkPrimary,
    surfaceVariant = NoirSurfaceElevated,
    onSurfaceVariant = NoirInkSecondary,
    outline = NoirOutline,
    outlineVariant = Color(0xFF1E2D32)
)

val AbonemShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

@Composable
fun AbonemTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = AbonemShapes,
        content = content
    )
}
