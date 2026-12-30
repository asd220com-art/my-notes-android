package com.mynotes.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.mynotes.app.ui.theme.EditorBackgroundPreset
import com.mynotes.app.ui.theme.LocalAppPalette
import kotlin.math.PI
import kotlin.math.sin

@Composable
fun AmbientScaffoldBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val palette = LocalAppPalette.current
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(palette.bg)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            // Subtle teal ambient glow at top corner (signature look from notes.html)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(palette.glow, Color.Transparent),
                    center = Offset(size.width * 0.08f, size.height * 0.13f),
                    radius = size.maxDimension * 0.55f
                ),
                radius = size.maxDimension * 0.55f,
                center = Offset(size.width * 0.08f, size.height * 0.13f)
            )
            // Subtle star dust points in dark theme
            if (palette.isDark) {
                drawCircle(Color.White.copy(alpha = 0.28f), 1.5.dp.toPx(), Offset(size.width * 0.22f, size.height * 0.12f))
                drawCircle(Color.White.copy(alpha = 0.20f), 1.3.dp.toPx(), Offset(size.width * 0.78f, size.height * 0.27f))
                drawCircle(Color.White.copy(alpha = 0.24f), 1.6.dp.toPx(), Offset(size.width * 0.10f, size.height * 0.42f))
                drawCircle(Color.White.copy(alpha = 0.15f), 1.1.dp.toPx(), Offset(size.width * 0.64f, size.height * 0.09f))
            }
        }
        content()
    }
}

@Composable
fun GoldDotDivider(modifier: Modifier = Modifier) {
    val palette = LocalAppPalette.current
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 10.dp)
            .height(16.dp)
    ) {
        val cy = size.height / 2f
        val cx = size.width / 2f
        drawLine(
            brush = Brush.horizontalGradient(
                0f to Color.Transparent,
                0.15f to palette.accent.copy(alpha = 0.55f),
                0.85f to palette.accent.copy(alpha = 0.55f),
                1f to Color.Transparent
            ),
            start = Offset(0f, cy),
            end = Offset(size.width, cy),
            strokeWidth = 1.dp.toPx()
        )
        // Outer glow
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0x88F0D78C), Color.Transparent),
                center = Offset(cx, cy),
                radius = 13.dp.toPx()
            ),
            radius = 13.dp.toPx(),
            center = Offset(cx, cy)
        )
        // Ring mask matching bg
        drawCircle(color = palette.bg, radius = 9.dp.toPx(), center = Offset(cx, cy))
        // Gold pearl dot
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFFFFFBE6), Color(0xFFE9D79F), Color(0xFFB39A52)),
                center = Offset(cx - 2.dp.toPx(), cy - 2.dp.toPx()),
                radius = 8.dp.toPx()
            ),
            radius = 6.dp.toPx(),
            center = Offset(cx, cy)
        )
    }
}

@Composable
fun EditorPatternBackground(
    preset: EditorBackgroundPreset?,
    modifier: Modifier = Modifier
) {
    val palette = LocalAppPalette.current
    if (preset == null) {
        AmbientScaffoldBackground(modifier = modifier) {}
        return
    }

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.linearGradient(preset.colors))
    ) {
        when (preset.pattern) {
            "stars" -> {
                val points = listOf(
                    0.12f to 0.08f, 0.45f to 0.14f, 0.82f to 0.09f,
                    0.28f to 0.25f, 0.68f to 0.29f, 0.90f to 0.36f,
                    0.15f to 0.48f, 0.54f to 0.52f, 0.76f to 0.64f,
                    0.33f to 0.76f, 0.12f to 0.88f, 0.85f to 0.84f
                )
                points.forEachIndexed { idx, (fx, fy) ->
                    val r = if (idx % 3 == 0) 2.dp.toPx() else 1.2.dp.toPx()
                    drawCircle(
                        color = Color.White.copy(alpha = if (idx % 2 == 0) 0.7f else 0.4f),
                        radius = r,
                        center = Offset(size.width * fx, size.height * fy)
                    )
                }
            }
            "dots" -> {
                val step = 22.dp.toPx()
                var x = step / 2
                while (x < size.width) {
                    var y = step / 2
                    while (y < size.height) {
                        drawCircle(Color.White.copy(alpha = 0.12f), 1.4.dp.toPx(), Offset(x, y))
                        y += step
                    }
                    x += step
                }
            }
            "grid" -> {
                val step = 26.dp.toPx()
                val lineColor = Color.Black.copy(alpha = 0.06f)
                var x = 0f
                while (x < size.width) {
                    drawLine(lineColor, Offset(x, 0f), Offset(x, size.height), 1.dp.toPx())
                    x += step
                }
                var y = 0f
                while (y < size.height) {
                    drawLine(lineColor, Offset(0f, y), Offset(size.width, y), 1.dp.toPx())
                    y += step
                }
            }
            "paper" -> {
                val lineColor = Color(0x55D75050)
                val x = 44.dp.toPx()
                drawLine(lineColor, Offset(x, 0f), Offset(x, size.height), 1.5.dp.toPx())
                drawLine(lineColor, Offset(x + 3.dp.toPx(), 0f), Offset(x + 3.dp.toPx(), size.height), 1.dp.toPx())
            }
            "waves" -> {
                val waveColor = Color.White.copy(alpha = 0.10f)
                val rowHeight = 32.dp.toPx()
                val path = Path()
                var y = rowHeight
                while (y < size.height + rowHeight) {
                    path.reset()
                    path.moveTo(0f, y)
                    var x = 0f
                    while (x <= size.width) {
                        val dy = sin(x / 30f * PI).toFloat() * 6.dp.toPx()
                        path.lineTo(x, y + dy)
                        x += 8f
                    }
                    drawPath(path, waveColor, style = Stroke(width = 1.6.dp.toPx()))
                    y += rowHeight
                }
            }
        }
    }
}
