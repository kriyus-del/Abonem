package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.AmberWarm
import com.example.ui.theme.MintBright
import com.example.ui.theme.MintVibrant
import com.example.ui.theme.NoirBackground
import com.example.ui.theme.PaperBackground
import com.example.ui.theme.PineTealDeep
import com.example.ui.theme.PineTealMid

/**
 * Animated Liquid Glass atmospheric backdrop with breathing radial refraction orbs
 * that smoothly morph colors when switching between Light and Dark themes.
 */
@Composable
fun LiquidGlassBackground(
    darkTheme: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val infinite = rememberInfiniteTransition(label = "liquid_orbs")
    val drift1 by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 7500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "orb_drift_1"
    )
    val drift2 by infinite.animateFloat(
        initialValue = 1f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 9200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "orb_drift_2"
    )

    val baseTop by animateColorAsState(
        targetValue = if (darkTheme) Color(0xFF071B1D) else Color(0xFFE7F5F2),
        animationSpec = tween(420),
        label = "bg_top"
    )
    val baseBottom by animateColorAsState(
        targetValue = if (darkTheme) NoirBackground else PaperBackground,
        animationSpec = tween(420),
        label = "bg_bottom"
    )
    val orbPrimary by animateColorAsState(
        targetValue = if (darkTheme) MintBright.copy(alpha = 0.24f) else MintVibrant.copy(alpha = 0.28f),
        animationSpec = tween(420),
        label = "orb_primary"
    )
    val orbSecondary by animateColorAsState(
        targetValue = if (darkTheme) PineTealMid.copy(alpha = 0.55f) else Color(0xFF38BDF8).copy(alpha = 0.22f),
        animationSpec = tween(420),
        label = "orb_secondary"
    )
    val orbWarm by animateColorAsState(
        targetValue = if (darkTheme) AmberWarm.copy(alpha = 0.16f) else AmberWarm.copy(alpha = 0.20f),
        animationSpec = tween(420),
        label = "orb_warm"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(baseTop, baseBottom)))
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            val c1 = Offset(
                x = w * (0.18f + 0.22f * drift1),
                y = h * (0.12f + 0.08f * drift2)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(orbPrimary, Color.Transparent),
                    center = c1,
                    radius = w * 0.72f
                ),
                center = c1,
                radius = w * 0.72f
            )

            val c2 = Offset(
                x = w * (0.86f - 0.18f * drift2),
                y = h * (0.36f + 0.12f * drift1)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(orbSecondary, Color.Transparent),
                    center = c2,
                    radius = w * 0.68f
                ),
                center = c2,
                radius = w * 0.68f
            )

            val c3 = Offset(
                x = w * (0.28f + 0.30f * drift2),
                y = h * (0.82f - 0.08f * drift1)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(orbWarm, Color.Transparent),
                    center = c3,
                    radius = w * 0.60f
                ),
                center = c3,
                radius = w * 0.60f
            )
        }

        content()
    }
}

/**
 * Translucent Liquid Glass container with specular highlight sheen and crisp refractive border.
 */
@Composable
fun LiquidGlassCard(
    darkTheme: Boolean,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 26.dp,
    highlighted: Boolean = false,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    val shape: Shape = RoundedCornerShape(cornerRadius)
    val scale by animateFloatAsState(
        targetValue = if (highlighted) 1.015f else 1f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 360f),
        label = "glass_scale"
    )

    val topFill by animateColorAsState(
        targetValue = when {
            highlighted && darkTheme -> MintBright.copy(alpha = 0.22f)
            highlighted && !darkTheme -> Color.White.copy(alpha = 0.92f)
            darkTheme -> Color.White.copy(alpha = 0.11f)
            else -> Color.White.copy(alpha = 0.74f)
        },
        animationSpec = tween(260),
        label = "glass_top_fill"
    )
    val bottomFill by animateColorAsState(
        targetValue = when {
            highlighted && darkTheme -> PineTealDeep.copy(alpha = 0.52f)
            highlighted && !darkTheme -> Color(0xFFE6FAF3).copy(alpha = 0.85f)
            darkTheme -> Color.White.copy(alpha = 0.04f)
            else -> Color.White.copy(alpha = 0.48f)
        },
        animationSpec = tween(260),
        label = "glass_bottom_fill"
    )

    val borderTop by animateColorAsState(
        targetValue = when {
            highlighted -> MintVibrant.copy(alpha = 0.85f)
            darkTheme -> Color.White.copy(alpha = 0.30f)
            else -> Color.White.copy(alpha = 0.95f)
        },
        animationSpec = tween(260),
        label = "glass_border_top"
    )
    val borderBottom by animateColorAsState(
        targetValue = when {
            highlighted -> MintBright.copy(alpha = 0.35f)
            darkTheme -> Color.White.copy(alpha = 0.06f)
            else -> PineTealDeep.copy(alpha = 0.12f)
        },
        animationSpec = tween(260),
        label = "glass_border_bottom"
    )

    val borderStroke = BorderStroke(
        width = if (highlighted) 1.6.dp else 1.dp,
        brush = Brush.linearGradient(listOf(borderTop, borderBottom))
    )

    Box(
        modifier = modifier
            .scale(scale)
            .clip(shape)
            .background(Brush.verticalGradient(listOf(topFill, bottomFill)))
            .border(borderStroke, shape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        content = content
    )
}
