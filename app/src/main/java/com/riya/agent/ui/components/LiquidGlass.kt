package com.riya.agent.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.riya.agent.ui.theme.RiyaColors

/**
 * Ultra-smooth GPU-friendly ambient Liquid Glass backdrop.
 * Avoids heavy per-frame RenderEffect blur so scrolling stays 60/120fps on all Android devices.
 */
@Composable
fun LiquidGlassBackdrop(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color(0xFF070C20),
                        Color(0xFF050814),
                        Color(0xFF09071A)
                    )
                )
            )
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            // Top-left cyan liquid orb glow
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(RiyaColors.NeonCyan.copy(alpha = 0.22f), Color.Transparent),
                    center = Offset(w * 0.15f, h * 0.14f),
                    radius = w * 0.68f
                ),
                radius = w * 0.68f,
                center = Offset(w * 0.15f, h * 0.14f)
            )

            // Mid-right violet liquid orb glow
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(RiyaColors.NeonViolet.copy(alpha = 0.24f), Color.Transparent),
                    center = Offset(w * 0.88f, h * 0.42f),
                    radius = w * 0.72f
                ),
                radius = w * 0.72f,
                center = Offset(w * 0.88f, h * 0.42f)
            )

            // Bottom-left magenta liquid reflection
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(RiyaColors.NeonMagenta.copy(alpha = 0.18f), Color.Transparent),
                    center = Offset(w * 0.22f, h * 0.86f),
                    radius = w * 0.65f
                ),
                radius = w * 0.65f,
                center = Offset(w * 0.22f, h * 0.86f)
            )
        }
        content()
    }
}

/**
 * Reusable frosted Transparent Liquid Glass card with specular gradient rim.
 */
@Composable
fun LiquidGlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(20.dp),
    tint: Color = RiyaColors.GlassFill,
    accentColor: Color = RiyaColors.NeonCyan,
    borderWidth: Dp = 1.dp,
    content: @Composable () -> Unit
) {
    val borderBrush = Brush.linearGradient(
        colors = listOf(
            RiyaColors.GlassBorderTop,
            accentColor.copy(alpha = 0.30f),
            RiyaColors.GlassBorderBottom,
            RiyaColors.NeonViolet.copy(alpha = 0.22f)
        )
    )
    Surface(
        modifier = modifier,
        shape = shape,
        color = tint,
        border = BorderStroke(borderWidth, borderBrush),
        content = content
    )
}
