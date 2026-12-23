package com.riya.agent.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.riya.agent.ui.theme.RiyaColors

@Composable
fun NeonOrb(
    isListening: Boolean,
    isThinking: Boolean,
    modifier: Modifier = Modifier,
    size: Dp = 112.dp,
    onClick: () -> Unit
) {
    val transition = rememberInfiniteTransition(label = "orb")
    val pulse by transition.animateFloat(
        initialValue = 0.88f,
        targetValue = if (isListening || isThinking) 1.12f else 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(if (isListening) 650 else 1500),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )
    val rotation by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(if (isThinking) 2200 else 7000, easing = LinearEasing)
        ),
        label = "rotation"
    )

    val coreColor = when {
        isListening -> RiyaColors.NeonMagenta
        isThinking -> RiyaColors.NeonViolet
        else -> RiyaColors.NeonCyan
    }

    Box(
        modifier = modifier
            .size(size)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(size)) {
            val radius = this.size.minDimension / 2f
            val center = Offset(this.size.width / 2f, this.size.height / 2f)

            // Outer ambient glow
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(coreColor.copy(alpha = 0.35f), Color.Transparent),
                    center = center,
                    radius = radius * pulse
                ),
                radius = radius * pulse,
                center = center
            )

            // Rotating sci-fi ring
            rotate(rotation, pivot = center) {
                drawArc(
                    brush = Brush.sweepGradient(
                        colors = listOf(
                            RiyaColors.NeonCyan,
                            RiyaColors.NeonViolet,
                            RiyaColors.NeonMagenta,
                            Color.Transparent,
                            RiyaColors.NeonCyan
                        ),
                        center = center
                    ),
                    startAngle = 0f,
                    sweepAngle = 290f,
                    useCenter = false,
                    style = Stroke(width = 6f),
                    topLeft = Offset(center.x - radius * 0.72f, center.y - radius * 0.72f),
                    size = androidx.compose.ui.geometry.Size(radius * 1.44f, radius * 1.44f)
                )
            }

            // Inner glass core
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        coreColor.copy(alpha = 0.9f),
                        RiyaColors.DeepSpace,
                        RiyaColors.Obsidian
                    ),
                    center = Offset(center.x - radius * 0.12f, center.y - radius * 0.12f),
                    radius = radius * 0.62f
                ),
                radius = radius * 0.56f,
                center = center
            )
        }

        Icon(
            imageVector = when {
                isListening -> Icons.Rounded.Stop
                isThinking -> Icons.Rounded.AutoAwesome
                else -> Icons.Rounded.Mic
            },
            contentDescription = "RIYA Voice Orb",
            tint = Color.White,
            modifier = Modifier.size(size * 0.30f)
        )
    }
}
