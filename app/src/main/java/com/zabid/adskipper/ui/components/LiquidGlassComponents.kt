package com.zabid.adskipper.ui.components

import android.graphics.RenderEffect
import android.graphics.Shader
import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zabid.adskipper.ui.theme.LiquidColors

@Composable
fun LiquidBackdrop(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "liquid_aurora")
    val drift1 by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 12000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "drift1"
    )
    val drift2 by transition.animateFloat(
        initialValue = 1f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 16000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "drift2"
    )

    val blurEffect = remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            RenderEffect.createBlurEffect(90f, 90f, Shader.TileMode.CLAMP).asComposeRenderEffect()
        } else {
            null
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(LiquidColors.Obsidian)
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .then(
                    if (blurEffect != null) {
                        Modifier.graphicsLayer { renderEffect = blurEffect }
                    } else {
                        Modifier
                    }
                )
        ) {
            val w = size.width
            val h = size.height

            // Top-left electric cyan orb
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        LiquidColors.CyanGlow.copy(alpha = 0.34f),
                        Color.Transparent
                    ),
                    center = Offset(w * (0.15f + 0.14f * drift1), h * (0.10f + 0.06f * drift2)),
                    radius = w * 0.65f
                ),
                center = Offset(w * (0.15f + 0.14f * drift1), h * (0.10f + 0.06f * drift2)),
                radius = w * 0.65f
            )

            // Mid-right cobalt orb
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        LiquidColors.CobaltGlow.copy(alpha = 0.30f),
                        Color.Transparent
                    ),
                    center = Offset(w * (0.88f - 0.12f * drift2), h * (0.42f + 0.08f * drift1)),
                    radius = w * 0.60f
                ),
                center = Offset(w * (0.88f - 0.12f * drift2), h * (0.42f + 0.08f * drift1)),
                radius = w * 0.60f
            )

            // Bottom-left violet orb
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        LiquidColors.VioletGlow.copy(alpha = 0.30f),
                        Color.Transparent
                    ),
                    center = Offset(w * (0.22f + 0.16f * drift2), h * (0.82f - 0.08f * drift1)),
                    radius = w * 0.70f
                ),
                center = Offset(w * (0.22f + 0.16f * drift2), h * (0.82f - 0.08f * drift1)),
                radius = w * 0.70f
            )
        }
    }
}

@Composable
fun LiquidGlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 26.dp,
    accentColor: Color = LiquidColors.AquaSpecular,
    contentPadding: Dp = 18.dp,
    content: @Composable BoxScope.() -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)
    val surfaceBrush = Brush.verticalGradient(
        colors = listOf(
            Color.White.copy(alpha = 0.14f),
            Color.White.copy(alpha = 0.06f),
            accentColor.copy(alpha = 0.05f)
        )
    )
    val borderBrush = Brush.linearGradient(
        colors = listOf(
            Color.White.copy(alpha = 0.44f),
            Color.White.copy(alpha = 0.10f),
            accentColor.copy(alpha = 0.30f)
        )
    )

    Box(
        modifier = modifier
            .clip(shape)
            .background(LiquidColors.GlassFillDark)
            .background(surfaceBrush)
            .border(width = 1.dp, brush = borderBrush, shape = shape)
            .padding(contentPadding),
        content = content
    )
}

@Composable
fun LiquidStatusOrb(
    accentColor: Color,
    icon: ImageVector,
    isPulsing: Boolean,
    modifier: Modifier = Modifier
) {
    val animatedColor by animateColorAsState(
        targetValue = accentColor,
        animationSpec = tween(450),
        label = "orb_color"
    )
    val pulseTransition = rememberInfiniteTransition(label = "orb_pulse")
    val pulseScale by pulseTransition.animateFloat(
        initialValue = 0.92f,
        targetValue = 1.12f,
        animationSpec = infiniteRepeatable(
            animation = tween(1800, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_scale"
    )
    val ringAlpha = if (isPulsing) 0.35f else 0.14f

    Box(
        modifier = modifier.size(64.dp),
        contentAlignment = Alignment.Center
    ) {
        // Outer halo
        Box(
            modifier = Modifier
                .size(60.dp)
                .graphicsLayer {
                    val s = if (isPulsing) pulseScale else 1f
                    scaleX = s
                    scaleY = s
                }
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            animatedColor.copy(alpha = ringAlpha),
                            Color.Transparent
                        )
                    )
                )
        )

        // Refractive glass sphere
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            animatedColor.copy(alpha = 0.45f),
                            animatedColor.copy(alpha = 0.16f)
                        )
                    )
                )
                .border(
                    width = 1.2.dp,
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.65f),
                            animatedColor.copy(alpha = 0.4f)
                        )
                    ),
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(24.dp)
            )
        }
    }
}

@Composable
fun LiquidGlassSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    activeColor: Color = LiquidColors.CyanGlow
) {
    val haptic = LocalHapticFeedback.current
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 24.dp else 3.dp,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "switch_thumb"
    )
    val trackColor by animateColorAsState(
        targetValue = if (checked && enabled) activeColor.copy(alpha = 0.50f) else Color.White.copy(alpha = 0.10f),
        animationSpec = tween(220),
        label = "switch_track"
    )
    val borderColor by animateColorAsState(
        targetValue = if (checked && enabled) activeColor.copy(alpha = 0.78f) else Color.White.copy(alpha = 0.24f),
        animationSpec = tween(220),
        label = "switch_border"
    )

    Box(
        modifier = modifier
            .alpha(if (enabled) 1f else 0.42f)
            .width(52.dp)
            .height(30.dp)
            .clip(CircleShape)
            .background(trackColor)
            .border(1.dp, borderColor, CircleShape)
            .clickable(
                enabled = enabled,
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onCheckedChange(!checked)
            },
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .offset(x = thumbOffset)
                .size(24.dp)
                .clip(CircleShape)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.White,
                            Color(0xFFE2E8F0)
                        )
                    )
                )
                .border(0.8.dp, Color.White.copy(alpha = 0.8f), CircleShape)
        )
    }
}

@Composable
fun LiquidPillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    accentColor: Color = LiquidColors.CyanGlow
) {
    val shape = RoundedCornerShape(50)
    Row(
        modifier = modifier
            .clip(shape)
            .background(accentColor.copy(alpha = 0.16f))
            .border(
                width = 1.dp,
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.45f),
                        accentColor.copy(alpha = 0.40f)
                    )
                ),
                shape = shape
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 13.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = LiquidColors.TextPrimary,
                modifier = Modifier.size(15.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
        }
        Text(
            text = text,
            color = LiquidColors.TextPrimary,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}
