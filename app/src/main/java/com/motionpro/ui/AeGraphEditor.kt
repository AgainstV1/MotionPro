package com.motionpro.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.motionpro.model.BezierCurve
import com.motionpro.model.CompEngine
import com.motionpro.model.EasePreset
import com.motionpro.model.EasePresets
import com.motionpro.model.PropId
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max

/**
 * Interactive After Effects-style Graph Editor with draggable cubic-bezier tangent handles,
 * Value & Speed curve modes, and one-tap Easy Ease / Expo / Overshoot / Spring presets.
 */
@Composable
fun AeGraphEditor(
    curve: BezierCurve,
    speedMode: Boolean,
    activeProp: PropId,
    playheadNorm: Float,
    onSpeedModeChange: (Boolean) -> Unit,
    onCurveChange: (BezierCurve) -> Unit,
    onPresetSelected: (EasePreset) -> Unit,
    modifier: Modifier = Modifier
) {
    val latestCurve by rememberUpdatedState(curve)
    var canvasSize by remember { mutableStateOf(IntSize(1, 1)) }
    var draggingHandle by remember { mutableStateOf<Int?>(null) } // 1 or 2

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(AeTheme.BgPanelDeep)
            .padding(horizontal = 8.dp, vertical = 5.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        // Header strip: Mode toggle + active curve readout
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                "GRAPH · ${activeProp.label}",
                color = AeTheme.TextSecondary,
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.5.sp
            )
            Spacer(Modifier.weight(1f))
            Text(
                "cubic-bezier(%.2f, %.2f, %.2f, %.2f)".format(curve.x1, curve.y1, curve.x2, curve.y2),
                color = AeTheme.BlueTimecode,
                fontSize = 9.5.sp,
                fontFamily = FontFamily.Monospace
            )
            GraphPill("Value", active = !speedMode) { onSpeedModeChange(false) }
            GraphPill("Speed", active = speedMode) { onSpeedModeChange(true) }
        }

        // Interactive Bezier Canvas
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .clip(RoundedCornerShape(AeTheme.RadiusControl))
                .background(Color(0xFF101016))
                .border(AeTheme.Hairline, AeTheme.Border, RoundedCornerShape(AeTheme.RadiusControl))
                .onSizeChanged { canvasSize = it }
                .pointerInput(Unit) {
                    detectDragGestures(
                        onDragStart = { start ->
                            val w = canvasSize.width.toFloat().coerceAtLeast(1f)
                            val h = canvasSize.height.toFloat().coerceAtLeast(1f)
                            val padX = w * 0.08f
                            val padY = h * 0.22f
                            val plotW = (w - padX * 2f).coerceAtLeast(1f)
                            val plotH = (h - padY * 2f).coerceAtLeast(1f)
                            val h1 = Offset(padX + latestCurve.x1.toFloat() * plotW, padY + (1f - latestCurve.y1.toFloat()) * plotH)
                            val h2 = Offset(padX + latestCurve.x2.toFloat() * plotW, padY + (1f - latestCurve.y2.toFloat()) * plotH)
                            val d1 = hypot(start.x - h1.x, start.y - h1.y)
                            val d2 = hypot(start.x - h2.x, start.y - h2.y)
                            draggingHandle = if (d1 <= d2 && d1 < 72f) 1 else if (d2 < 72f) 2 else null
                        },
                        onDragEnd = { draggingHandle = null },
                        onDragCancel = { draggingHandle = null },
                        onDrag = { change, _ ->
                            val which = draggingHandle ?: return@detectDragGestures
                            change.consume()
                            val w = canvasSize.width.toFloat().coerceAtLeast(1f)
                            val h = canvasSize.height.toFloat().coerceAtLeast(1f)
                            val padX = w * 0.08f
                            val padY = h * 0.22f
                            val plotW = (w - padX * 2f).coerceAtLeast(1f)
                            val plotH = (h - padY * 2f).coerceAtLeast(1f)
                            val nx = ((change.position.x - padX) / plotW).toDouble().coerceIn(0.0, 1.0)
                            val ny = (1.0 - (change.position.y - padY) / plotH).coerceIn(-0.6, 1.6)
                            val next = if (which == 1) latestCurve.copy(x1 = nx, y1 = ny) else latestCurve.copy(x2 = nx, y2 = ny)
                            onCurveChange(next)
                        }
                    )
                }
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val padX = w * 0.08f
                val padY = h * 0.22f
                val plotW = w - padX * 2f
                val plotH = h - padY * 2f

                fun toPx(x: Double, y: Double): Offset =
                    Offset(padX + x.toFloat() * plotW, padY + (1f - y.toFloat()) * plotH)

                // Subtle AE grid lines
                val gridColor = Color(0x1FFFFFFF)
                for (i in 0..4) {
                    val f = i / 4.0
                    drawLine(gridColor, toPx(f, 0.0), toPx(f, 1.0), strokeWidth = 1f)
                    drawLine(gridColor, toPx(0.0, f), toPx(1.0, f), strokeWidth = 1f)
                }

                // Reference diagonal
                drawLine(
                    color = Color(0x289999FF),
                    start = toPx(0.0, 0.0),
                    end = toPx(1.0, 1.0),
                    strokeWidth = 1.2f,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)
                )

                // Playhead vertical line
                val pxX = padX + playheadNorm.coerceIn(0f, 1f) * plotW
                drawLine(AeTheme.BlueTimecode.copy(alpha = 0.65f), Offset(pxX, 0f), Offset(pxX, h), strokeWidth = 1.5f)

                if (speedMode) {
                    // Speed curve (derivative dy/dx)
                    val path = Path()
                    val samples = 60
                    val speeds = DoubleArray(samples + 1)
                    var maxS = 1.0
                    for (i in 0..samples) {
                        val t = i.toDouble() / samples
                        val t0 = (t - 0.015).coerceAtLeast(0.0)
                        val t1 = (t + 0.015).coerceAtMost(1.0)
                        val dy = CompEngine.evalCubicBezier(t1, curve) - CompEngine.evalCubicBezier(t0, curve)
                        val sp = abs(dy / max(1e-4, t1 - t0))
                        speeds[i] = sp
                        if (sp > maxS) maxS = sp
                    }
                    for (i in 0..samples) {
                        val pt = toPx(i.toDouble() / samples, speeds[i] / maxS)
                        if (i == 0) path.moveTo(pt.x, pt.y) else path.lineTo(pt.x, pt.y)
                    }
                    drawPath(path, AeTheme.VioletBright, style = Stroke(width = 3f, cap = StrokeCap.Round))
                } else {
                    // Value cubic-bezier curve
                    val path = Path()
                    val p0 = toPx(0.0, 0.0)
                    val p1 = toPx(curve.x1, curve.y1)
                    val p2 = toPx(curve.x2, curve.y2)
                    val p3 = toPx(1.0, 1.0)
                    path.moveTo(p0.x, p0.y)
                    path.cubicTo(p1.x, p1.y, p2.x, p2.y, p3.x, p3.y)
                    drawPath(path, AeTheme.KeyframeEasyEase, style = Stroke(width = 3f, cap = StrokeCap.Round))

                    // Tangent arms + draggable yellow/violet AE handles
                    drawLine(Color(0x99FBBF24), p0, p1, strokeWidth = 1.8f)
                    drawLine(Color(0x99C084FC), p3, p2, strokeWidth = 1.8f)

                    drawCircle(Color(0xFFFBBF24), radius = 8f, center = p1)
                    drawCircle(Color(0xFF121216), radius = 3.5f, center = p1)

                    drawCircle(Color(0xFFC084FC), radius = 8f, center = p2)
                    drawCircle(Color(0xFF121216), radius = 3.5f, center = p2)

                    drawCircle(Color.White, radius = 5f, center = p0)
                    drawCircle(Color.White, radius = 5f, center = p3)
                }
            }
        }

        // Preset Curve Chips
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
        ) {
            EasePresets.ALL.forEach { preset ->
                val active = abs(curve.x1 - preset.curve.x1) < 0.02 &&
                    abs(curve.y1 - preset.curve.y1) < 0.02 &&
                    abs(curve.x2 - preset.curve.x2) < 0.02 &&
                    abs(curve.y2 - preset.curve.y2) < 0.02
                GraphPill(preset.label, active = active) { onPresetSelected(preset) }
            }
            Spacer(Modifier.width(4.dp))
            Text("F9 Easy Ease", color = AeTheme.TextDim, fontSize = 9.sp, fontFamily = FontFamily.Monospace)
        }
    }
}

@Composable
private fun GraphPill(label: String, active: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(4.dp))
            .background(if (active) AeTheme.BlueSoft else AeTheme.BgControl)
            .border(0.75.dp, if (active) AeTheme.BlueBright else AeTheme.BorderSubtle, RoundedCornerShape(4.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 3.dp)
    ) {
        Text(
            label,
            color = if (active) AeTheme.BlueTimecode else AeTheme.TextSecondary,
            fontSize = 9.5.sp,
            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
            maxLines = 1
        )
    }
}
