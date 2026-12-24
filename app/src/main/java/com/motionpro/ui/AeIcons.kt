package com.motionpro.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.motionpro.model.ExportTarget
import com.motionpro.model.KeyframeInterp

/** Clean monochrome-silver "Mo" badge matching MotionPro's calm AE aesthetic. */
@Composable
fun MoLogoBadge(
    size: Dp = 24.dp,
    modifier: Modifier = Modifier
) {
    val sheenPath = remember { PathParser().parsePathString("M0,0h108v54c-28,16 -80,16 -108,0z").toPath() }
    val mPath = remember {
        PathParser().parsePathString("M27,73V35h7.8l9.2,18.2L53.2,35H61v38h-6.8V48.5L46.4,63.8h-4.8L33.8,48.5V73H27z").toPath()
    }
    val oPath = remember {
        PathParser().parsePathString(
            "M74.5,45.5c7.2,0 12,5.3 12,13.9c0,8.7 -4.8,14.1 -12,14.1s-12,-5.4 -12,-14.1c0,-8.6 4.8,-13.9 12,-13.9z" +
                "M74.5,51.8c-3.5,0 -5.4,2.8 -5.4,7.6c0,4.9 1.9,7.8 5.4,7.8s5.4,-2.9 5.4,-7.8c0,-4.8 -1.9,-7.6 -5.4,-7.6z"
        ).toPath()
    }
    Canvas(modifier = modifier.size(size).clip(RoundedCornerShape(size * 0.22f))) {
        val inset = 10f
        val span = 108f - inset * 2f
        val sx = this.size.width / span
        val sy = this.size.height / span
        drawRect(AeTheme.BadgeBg)
        withTransform({
            scale(sx, sy, pivot = Offset.Zero)
            translate(-inset, -inset)
        }) {
            drawPath(sheenPath, AeTheme.BadgeSheen)
            drawRoundRect(
                color = AeTheme.BadgeFrame,
                topLeft = Offset(18f, 18f),
                size = Size(72f, 72f),
                cornerRadius = CornerRadius(6f, 6f),
                style = Stroke(width = 3.5f)
            )
            drawPath(mPath, AeTheme.BadgeFg)
            drawPath(oPath, AeTheme.BadgeFg)
        }
    }
}

/** Crisp silver wireframe icon used inside neutral grey effect cards (no bright thumbnails). */
@Composable
fun EffectWireframeGlyph(
    target: ExportTarget,
    tint: Color = AeTheme.SilverIcon,
    size: Dp = 28.dp,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val st = Stroke(width = 1.6f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        when (target) {
            ExportTarget.EDITPRO_EFFECT_3D -> {
                val p = Path().apply {
                    moveTo(w * 0.50f, h * 0.14f); lineTo(w * 0.84f, h * 0.32f)
                    lineTo(w * 0.84f, h * 0.68f); lineTo(w * 0.50f, h * 0.86f)
                    lineTo(w * 0.16f, h * 0.68f); lineTo(w * 0.16f, h * 0.32f); close()
                }
                drawPath(p, tint, style = st)
                drawLine(tint, Offset(w * 0.16f, h * 0.32f), Offset(w * 0.50f, h * 0.50f), 1.3f)
                drawLine(tint, Offset(w * 0.84f, h * 0.32f), Offset(w * 0.50f, h * 0.50f), 1.3f)
                drawLine(tint, Offset(w * 0.50f, h * 0.50f), Offset(w * 0.50f, h * 0.86f), 1.3f)
            }
            ExportTarget.EDITPRO_TRANSITION_2D -> {
                drawRoundRect(tint, Offset(w * 0.12f, h * 0.24f), Size(w * 0.44f, h * 0.52f), CornerRadius(3f), style = st)
                drawRoundRect(tint.copy(alpha = 0.65f), Offset(w * 0.44f, h * 0.24f), Size(w * 0.44f, h * 0.52f), CornerRadius(3f), style = st)
                drawLine(tint, Offset(w * 0.34f, h * 0.50f), Offset(w * 0.66f, h * 0.50f), 1.4f, cap = StrokeCap.Round)
            }
            ExportTarget.EDITPRO_PRESET -> {
                val p = Path().apply {
                    moveTo(w * 0.16f, h * 0.72f)
                    cubicTo(w * 0.42f, h * 0.72f, w * 0.56f, h * 0.28f, w * 0.84f, h * 0.28f)
                }
                drawPath(p, tint, style = st)
                val d = Path().apply {
                    moveTo(w * 0.18f, h * 0.64f); lineTo(w * 0.26f, h * 0.72f)
                    lineTo(w * 0.18f, h * 0.80f); lineTo(w * 0.10f, h * 0.72f); close()
                }
                drawPath(d, tint)
                val d2 = Path().apply {
                    moveTo(w * 0.82f, h * 0.20f); lineTo(w * 0.90f, h * 0.28f)
                    lineTo(w * 0.82f, h * 0.36f); lineTo(w * 0.74f, h * 0.28f); close()
                }
                drawPath(d2, tint)
            }
            ExportTarget.EDITPRO_LOOK -> {
                drawCircle(tint, w * 0.26f, Offset(w * 0.40f, h * 0.50f), style = st)
                drawCircle(tint.copy(alpha = 0.6f), w * 0.26f, Offset(w * 0.60f, h * 0.50f), style = st)
            }
        }
    }
}

enum class AeGlyphKind {
    PLAY, PAUSE, STEP_BACK, STEP_FWD, SKIP_START, SKIP_END,
    EYE, LOCK, UNLOCK, CUBE_3D, STOPWATCH, GRAPH, SEARCH,
    PLUS, MINUS, TRASH, UNDO, REDO, SAVE, SEND, SHARE, COPY, FOLDER, HOME,
    CHEVRON_RIGHT, CHEVRON_DOWN, SWAP, GRID, HELP, IMPORT, MENU, RESET,
    MOTION_BLUR, LAYERS, CAMERA_SHOT, DIAMOND_OUTLINE
}

@Composable
fun AeGlyph(
    kind: AeGlyphKind,
    tint: Color,
    size: Dp = 14.dp,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val s = Stroke(width = (w * 0.105f).coerceAtLeast(1.1f), cap = StrokeCap.Round, join = StrokeJoin.Round)
        when (kind) {
            AeGlyphKind.PLAY -> {
                val p = Path().apply { moveTo(w * 0.28f, h * 0.16f); lineTo(w * 0.84f, h * 0.50f); lineTo(w * 0.28f, h * 0.84f); close() }
                drawPath(p, tint)
            }
            AeGlyphKind.PAUSE -> {
                drawRoundRect(tint, Offset(w * 0.24f, h * 0.18f), Size(w * 0.18f, h * 0.64f), CornerRadius(1.2f))
                drawRoundRect(tint, Offset(w * 0.58f, h * 0.18f), Size(w * 0.18f, h * 0.64f), CornerRadius(1.2f))
            }
            AeGlyphKind.STEP_BACK -> {
                drawLine(tint, Offset(w * 0.24f, h * 0.22f), Offset(w * 0.24f, h * 0.78f), s.width, cap = StrokeCap.Round)
                val p = Path().apply { moveTo(w * 0.78f, h * 0.22f); lineTo(w * 0.36f, h * 0.50f); lineTo(w * 0.78f, h * 0.78f); close() }
                drawPath(p, tint)
            }
            AeGlyphKind.STEP_FWD -> {
                drawLine(tint, Offset(w * 0.76f, h * 0.22f), Offset(w * 0.76f, h * 0.78f), s.width, cap = StrokeCap.Round)
                val p = Path().apply { moveTo(w * 0.22f, h * 0.22f); lineTo(w * 0.64f, h * 0.50f); lineTo(w * 0.22f, h * 0.78f); close() }
                drawPath(p, tint)
            }
            AeGlyphKind.SKIP_START -> {
                drawLine(tint, Offset(w * 0.18f, h * 0.20f), Offset(w * 0.18f, h * 0.80f), s.width, cap = StrokeCap.Round)
                val p = Path().apply { moveTo(w * 0.82f, h * 0.22f); lineTo(w * 0.34f, h * 0.50f); lineTo(w * 0.82f, h * 0.78f); close() }
                drawPath(p, tint)
            }
            AeGlyphKind.SKIP_END -> {
                drawLine(tint, Offset(w * 0.82f, h * 0.20f), Offset(w * 0.82f, h * 0.80f), s.width, cap = StrokeCap.Round)
                val p = Path().apply { moveTo(w * 0.18f, h * 0.22f); lineTo(w * 0.66f, h * 0.50f); lineTo(w * 0.18f, h * 0.78f); close() }
                drawPath(p, tint)
            }
            AeGlyphKind.EYE -> {
                val p = Path().apply {
                    moveTo(w * 0.08f, h * 0.50f)
                    quadraticBezierTo(w * 0.50f, h * 0.14f, w * 0.92f, h * 0.50f)
                    quadraticBezierTo(w * 0.50f, h * 0.86f, w * 0.08f, h * 0.50f)
                }
                drawPath(p, tint, style = s)
                drawCircle(tint, radius = w * 0.14f, center = Offset(w * 0.50f, h * 0.50f))
            }
            AeGlyphKind.LOCK, AeGlyphKind.UNLOCK -> {
                drawRoundRect(tint, Offset(w * 0.22f, h * 0.44f), Size(w * 0.56f, h * 0.42f), CornerRadius(1.5f), style = s)
                val topY = if (kind == AeGlyphKind.LOCK) h * 0.18f else h * 0.10f
                val p = Path().apply {
                    moveTo(w * 0.32f, h * 0.44f)
                    lineTo(w * 0.32f, topY + h * 0.12f)
                    quadraticBezierTo(w * 0.50f, topY - h * 0.03f, w * 0.68f, topY + h * 0.12f)
                    if (kind == AeGlyphKind.LOCK) lineTo(w * 0.68f, h * 0.44f)
                }
                drawPath(p, tint, style = s)
            }
            AeGlyphKind.CUBE_3D -> {
                val p = Path().apply {
                    moveTo(w * 0.50f, h * 0.10f); lineTo(w * 0.86f, h * 0.30f)
                    lineTo(w * 0.86f, h * 0.70f); lineTo(w * 0.50f, h * 0.90f)
                    lineTo(w * 0.14f, h * 0.70f); lineTo(w * 0.14f, h * 0.30f); close()
                }
                drawPath(p, tint, style = s)
                drawLine(tint, Offset(w * 0.14f, h * 0.30f), Offset(w * 0.50f, h * 0.50f), s.width * 0.85f)
                drawLine(tint, Offset(w * 0.86f, h * 0.30f), Offset(w * 0.50f, h * 0.50f), s.width * 0.85f)
                drawLine(tint, Offset(w * 0.50f, h * 0.50f), Offset(w * 0.50f, h * 0.90f), s.width * 0.85f)
            }
            AeGlyphKind.STOPWATCH -> {
                drawCircle(tint, radius = w * 0.33f, center = Offset(w * 0.50f, h * 0.57f), style = s)
                drawLine(tint, Offset(w * 0.38f, h * 0.12f), Offset(w * 0.62f, h * 0.12f), s.width, cap = StrokeCap.Round)
                drawLine(tint, Offset(w * 0.50f, h * 0.12f), Offset(w * 0.50f, h * 0.24f), s.width, cap = StrokeCap.Round)
                drawLine(tint, Offset(w * 0.50f, h * 0.57f), Offset(w * 0.66f, h * 0.43f), s.width, cap = StrokeCap.Round)
            }
            AeGlyphKind.GRAPH -> {
                val p = Path().apply {
                    moveTo(w * 0.12f, h * 0.80f)
                    cubicTo(w * 0.42f, h * 0.80f, w * 0.58f, h * 0.20f, w * 0.88f, h * 0.20f)
                }
                drawPath(p, tint, style = s)
                drawCircle(tint, radius = w * 0.08f, center = Offset(w * 0.12f, h * 0.80f))
                drawCircle(tint, radius = w * 0.08f, center = Offset(w * 0.88f, h * 0.20f))
            }
            AeGlyphKind.SEARCH -> {
                drawCircle(tint, radius = w * 0.28f, center = Offset(w * 0.44f, h * 0.44f), style = s)
                drawLine(tint, Offset(w * 0.65f, h * 0.65f), Offset(w * 0.88f, h * 0.88f), s.width, cap = StrokeCap.Round)
            }
            AeGlyphKind.PLUS -> {
                drawLine(tint, Offset(w * 0.50f, h * 0.18f), Offset(w * 0.50f, h * 0.82f), s.width, cap = StrokeCap.Round)
                drawLine(tint, Offset(w * 0.18f, h * 0.50f), Offset(w * 0.82f, h * 0.50f), s.width, cap = StrokeCap.Round)
            }
            AeGlyphKind.MINUS -> {
                drawLine(tint, Offset(w * 0.20f, h * 0.50f), Offset(w * 0.80f, h * 0.50f), s.width, cap = StrokeCap.Round)
            }
            AeGlyphKind.TRASH -> {
                drawLine(tint, Offset(w * 0.18f, h * 0.26f), Offset(w * 0.82f, h * 0.26f), s.width, cap = StrokeCap.Round)
                drawRect(tint, Offset(w * 0.28f, h * 0.26f), Size(w * 0.44f, h * 0.58f), style = s)
                drawLine(tint, Offset(w * 0.40f, h * 0.14f), Offset(w * 0.60f, h * 0.14f), s.width, cap = StrokeCap.Round)
            }
            AeGlyphKind.UNDO -> {
                val p = Path().apply {
                    moveTo(w * 0.30f, h * 0.38f); lineTo(w * 0.14f, h * 0.38f); lineTo(w * 0.26f, h * 0.22f)
                    moveTo(w * 0.18f, h * 0.38f); lineTo(w * 0.60f, h * 0.38f)
                    quadraticBezierTo(w * 0.86f, h * 0.38f, w * 0.86f, h * 0.60f)
                    quadraticBezierTo(w * 0.86f, h * 0.80f, w * 0.60f, h * 0.80f)
                    lineTo(w * 0.34f, h * 0.80f)
                }
                drawPath(p, tint, style = s)
            }
            AeGlyphKind.REDO -> {
                val p = Path().apply {
                    moveTo(w * 0.70f, h * 0.38f); lineTo(w * 0.86f, h * 0.38f); lineTo(w * 0.74f, h * 0.22f)
                    moveTo(w * 0.82f, h * 0.38f); lineTo(w * 0.40f, h * 0.38f)
                    quadraticBezierTo(w * 0.14f, h * 0.38f, w * 0.14f, h * 0.60f)
                    quadraticBezierTo(w * 0.14f, h * 0.80f, w * 0.40f, h * 0.80f)
                    lineTo(w * 0.66f, h * 0.80f)
                }
                drawPath(p, tint, style = s)
            }
            AeGlyphKind.SAVE -> {
                drawRoundRect(tint, Offset(w * 0.16f, h * 0.16f), Size(w * 0.68f, h * 0.68f), CornerRadius(1.5f), style = s)
                drawRect(tint, Offset(w * 0.32f, h * 0.16f), Size(w * 0.36f, h * 0.24f), style = s)
                drawRect(tint, Offset(w * 0.30f, h * 0.56f), Size(w * 0.40f, h * 0.28f), style = s)
            }
            AeGlyphKind.SEND -> {
                val p = Path().apply {
                    moveTo(w * 0.12f, h * 0.48f); lineTo(w * 0.88f, h * 0.14f)
                    lineTo(w * 0.56f, h * 0.88f); lineTo(w * 0.44f, h * 0.56f); close()
                }
                drawPath(p, tint, style = s)
            }
            AeGlyphKind.SHARE, AeGlyphKind.IMPORT -> {
                val dir = if (kind == AeGlyphKind.IMPORT) 1f else -1f
                drawLine(tint, Offset(w * 0.50f, h * 0.18f), Offset(w * 0.50f, h * 0.68f), s.width, cap = StrokeCap.Round)
                val tipY = if (dir > 0) h * 0.68f else h * 0.18f
                val wingY = tipY - dir * h * 0.20f
                drawLine(tint, Offset(w * 0.30f, wingY), Offset(w * 0.50f, tipY), s.width, cap = StrokeCap.Round)
                drawLine(tint, Offset(w * 0.70f, wingY), Offset(w * 0.50f, tipY), s.width, cap = StrokeCap.Round)
                drawLine(tint, Offset(w * 0.20f, h * 0.82f), Offset(w * 0.80f, h * 0.82f), s.width, cap = StrokeCap.Round)
            }
            AeGlyphKind.COPY -> {
                drawRoundRect(tint, Offset(w * 0.16f, h * 0.16f), Size(w * 0.48f, h * 0.54f), CornerRadius(1.5f), style = s)
                drawRoundRect(tint, Offset(w * 0.36f, h * 0.30f), Size(w * 0.48f, h * 0.54f), CornerRadius(1.5f), style = s)
            }
            AeGlyphKind.FOLDER -> {
                val p = Path().apply {
                    moveTo(w * 0.12f, h * 0.28f); lineTo(w * 0.40f, h * 0.28f); lineTo(w * 0.50f, h * 0.38f)
                    lineTo(w * 0.88f, h * 0.38f); lineTo(w * 0.88f, h * 0.80f); lineTo(w * 0.12f, h * 0.80f); close()
                }
                drawPath(p, tint, style = s)
            }
            AeGlyphKind.HOME -> {
                val p = Path().apply {
                    moveTo(w * 0.14f, h * 0.50f); lineTo(w * 0.50f, h * 0.18f); lineTo(w * 0.86f, h * 0.50f)
                    moveTo(w * 0.24f, h * 0.46f); lineTo(w * 0.24f, h * 0.84f); lineTo(w * 0.76f, h * 0.84f); lineTo(w * 0.76f, h * 0.46f)
                }
                drawPath(p, tint, style = s)
            }
            AeGlyphKind.CHEVRON_RIGHT -> {
                val p = Path().apply { moveTo(w * 0.34f, h * 0.20f); lineTo(w * 0.68f, h * 0.50f); lineTo(w * 0.34f, h * 0.80f) }
                drawPath(p, tint, style = s)
            }
            AeGlyphKind.CHEVRON_DOWN -> {
                val p = Path().apply { moveTo(w * 0.20f, h * 0.34f); lineTo(w * 0.50f, h * 0.68f); lineTo(w * 0.80f, h * 0.34f) }
                drawPath(p, tint, style = s)
            }
            AeGlyphKind.SWAP -> {
                drawLine(tint, Offset(w * 0.18f, h * 0.34f), Offset(w * 0.82f, h * 0.34f), s.width, cap = StrokeCap.Round)
                drawLine(tint, Offset(w * 0.66f, h * 0.18f), Offset(w * 0.82f, h * 0.34f), s.width, cap = StrokeCap.Round)
                drawLine(tint, Offset(w * 0.82f, h * 0.66f), Offset(w * 0.18f, h * 0.66f), s.width, cap = StrokeCap.Round)
                drawLine(tint, Offset(w * 0.34f, h * 0.82f), Offset(w * 0.18f, h * 0.66f), s.width, cap = StrokeCap.Round)
            }
            AeGlyphKind.GRID -> {
                drawRect(tint, Offset(w * 0.16f, h * 0.16f), Size(w * 0.68f, h * 0.68f), style = s)
                drawLine(tint, Offset(w * 0.50f, h * 0.16f), Offset(w * 0.50f, h * 0.84f), s.width * 0.8f)
                drawLine(tint, Offset(w * 0.16f, h * 0.50f), Offset(w * 0.84f, h * 0.50f), s.width * 0.8f)
            }
            AeGlyphKind.HELP -> {
                drawCircle(tint, radius = w * 0.38f, center = Offset(w * 0.50f, h * 0.50f), style = s)
                drawCircle(tint, radius = w * 0.06f, center = Offset(w * 0.50f, h * 0.69f))
                val p = Path().apply {
                    moveTo(w * 0.38f, h * 0.38f)
                    quadraticBezierTo(w * 0.50f, h * 0.24f, w * 0.62f, h * 0.38f)
                    quadraticBezierTo(w * 0.62f, h * 0.48f, w * 0.50f, h * 0.54f)
                }
                drawPath(p, tint, style = s)
            }
            AeGlyphKind.MENU -> {
                drawLine(tint, Offset(w * 0.18f, h * 0.28f), Offset(w * 0.82f, h * 0.28f), s.width, cap = StrokeCap.Round)
                drawLine(tint, Offset(w * 0.18f, h * 0.50f), Offset(w * 0.82f, h * 0.50f), s.width, cap = StrokeCap.Round)
                drawLine(tint, Offset(w * 0.18f, h * 0.72f), Offset(w * 0.82f, h * 0.72f), s.width, cap = StrokeCap.Round)
            }
            AeGlyphKind.RESET -> {
                drawArc(tint, -40f, 280f, useCenter = false, topLeft = Offset(w * 0.18f, h * 0.18f), size = Size(w * 0.64f, h * 0.64f), style = s)
                drawLine(tint, Offset(w * 0.66f, h * 0.14f), Offset(w * 0.80f, h * 0.30f), s.width, cap = StrokeCap.Round)
                drawLine(tint, Offset(w * 0.62f, h * 0.34f), Offset(w * 0.80f, h * 0.30f), s.width, cap = StrokeCap.Round)
            }
            AeGlyphKind.MOTION_BLUR -> {
                drawCircle(tint.copy(alpha = 0.28f), w * 0.20f, Offset(w * 0.28f, h * 0.50f))
                drawCircle(tint.copy(alpha = 0.55f), w * 0.20f, Offset(w * 0.48f, h * 0.50f))
                drawCircle(tint, w * 0.22f, Offset(w * 0.70f, h * 0.50f))
            }
            AeGlyphKind.LAYERS -> {
                val p = Path().apply { moveTo(w * 0.50f, h * 0.16f); lineTo(w * 0.86f, h * 0.38f); lineTo(w * 0.50f, h * 0.58f); lineTo(w * 0.14f, h * 0.38f); close() }
                drawPath(p, tint, style = s)
                drawLine(tint, Offset(w * 0.14f, h * 0.56f), Offset(w * 0.50f, h * 0.76f), s.width, cap = StrokeCap.Round)
                drawLine(tint, Offset(w * 0.50f, h * 0.76f), Offset(w * 0.86f, h * 0.56f), s.width, cap = StrokeCap.Round)
            }
            AeGlyphKind.CAMERA_SHOT -> {
                drawRoundRect(tint, Offset(w * 0.12f, h * 0.26f), Size(w * 0.76f, h * 0.54f), CornerRadius(2f), style = s)
                drawCircle(tint, w * 0.16f, Offset(w * 0.50f, h * 0.53f), style = s)
                drawRect(tint, Offset(w * 0.34f, h * 0.18f), Size(w * 0.32f, h * 0.08f))
            }
            AeGlyphKind.DIAMOND_OUTLINE -> {
                val p = Path().apply {
                    moveTo(w * 0.50f, h * 0.12f); lineTo(w * 0.88f, h * 0.50f)
                    lineTo(w * 0.50f, h * 0.88f); lineTo(w * 0.12f, h * 0.50f); close()
                }
                drawPath(p, tint, style = s)
            }
        }
    }
}

/** Authentic After Effects keyframe shapes: Linear diamond, Easy Ease hourglass, Hold square. */
@Composable
fun AeKeyframeIcon(
    interp: KeyframeInterp,
    selected: Boolean,
    filled: Boolean = true,
    size: Dp = 10.dp,
    modifier: Modifier = Modifier
) {
    val color = when {
        selected -> AeTheme.KeyframeSelected
        !filled -> AeTheme.TextMuted
        interp == KeyframeInterp.HOLD -> AeTheme.KeyframeHold
        interp == KeyframeInterp.BEZIER -> AeTheme.KeyframeEasyEase
        else -> AeTheme.KeyframeLinear
    }
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        if (!filled) {
            val p = Path().apply {
                moveTo(w * 0.50f, h * 0.10f); lineTo(w * 0.90f, h * 0.50f)
                lineTo(w * 0.50f, h * 0.90f); lineTo(w * 0.10f, h * 0.50f); close()
            }
            drawPath(p, color, style = Stroke(width = 1.4f))
            return@Canvas
        }
        when (interp) {
            KeyframeInterp.HOLD -> drawRect(color, Offset(w * 0.18f, h * 0.18f), Size(w * 0.64f, h * 0.64f))
            KeyframeInterp.BEZIER -> {
                val p = Path().apply {
                    moveTo(w * 0.18f, h * 0.10f); lineTo(w * 0.82f, h * 0.10f)
                    lineTo(w * 0.56f, h * 0.50f); lineTo(w * 0.82f, h * 0.90f)
                    lineTo(w * 0.18f, h * 0.90f); lineTo(w * 0.44f, h * 0.50f); close()
                }
                drawPath(p, color)
            }
            KeyframeInterp.LINEAR -> {
                val p = Path().apply {
                    moveTo(w * 0.50f, h * 0.08f); lineTo(w * 0.92f, h * 0.50f)
                    lineTo(w * 0.50f, h * 0.92f); lineTo(w * 0.08f, h * 0.50f); close()
                }
                drawPath(p, color)
            }
        }
    }
}

@Composable
fun AeToolGlyph(
    tool: AeTool,
    tint: Color,
    size: Dp = 15.dp,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val s = Stroke(width = (w * 0.095f).coerceAtLeast(1.1f), cap = StrokeCap.Round, join = StrokeJoin.Round)
        when (tool) {
            AeTool.SELECT -> {
                val p = Path().apply {
                    moveTo(w * 0.26f, h * 0.12f); lineTo(w * 0.26f, h * 0.84f)
                    lineTo(w * 0.46f, h * 0.66f); lineTo(w * 0.62f, h * 0.90f)
                    lineTo(w * 0.72f, h * 0.84f); lineTo(w * 0.56f, h * 0.60f)
                    lineTo(w * 0.80f, h * 0.58f); close()
                }
                drawPath(p, tint)
            }
            AeTool.HAND -> {
                drawRoundRect(tint, Offset(w * 0.26f, h * 0.44f), Size(w * 0.48f, h * 0.40f), CornerRadius(4f), style = s)
                drawLine(tint, Offset(w * 0.34f, h * 0.44f), Offset(w * 0.34f, h * 0.20f), s.width, cap = StrokeCap.Round)
                drawLine(tint, Offset(w * 0.50f, h * 0.44f), Offset(w * 0.50f, h * 0.12f), s.width, cap = StrokeCap.Round)
                drawLine(tint, Offset(w * 0.66f, h * 0.44f), Offset(w * 0.66f, h * 0.22f), s.width, cap = StrokeCap.Round)
            }
            AeTool.ZOOM -> {
                drawCircle(tint, radius = w * 0.28f, center = Offset(w * 0.44f, h * 0.44f), style = s)
                drawLine(tint, Offset(w * 0.65f, h * 0.65f), Offset(w * 0.88f, h * 0.88f), s.width, cap = StrokeCap.Round)
            }
            AeTool.ROTATE -> {
                drawArc(tint, 20f, 290f, useCenter = false, topLeft = Offset(w * 0.16f, h * 0.16f), size = Size(w * 0.68f, h * 0.68f), style = s)
                drawLine(tint, Offset(w * 0.62f, h * 0.14f), Offset(w * 0.78f, h * 0.24f), s.width, cap = StrokeCap.Round)
                drawLine(tint, Offset(w * 0.74f, h * 0.08f), Offset(w * 0.78f, h * 0.24f), s.width, cap = StrokeCap.Round)
            }
            AeTool.CAMERA_ORBIT -> {
                drawCircle(tint, radius = w * 0.34f, center = Offset(w * 0.50f, h * 0.50f), style = s)
                drawOval(tint, Offset(w * 0.14f, h * 0.36f), Size(w * 0.72f, h * 0.28f), style = s)
            }
            AeTool.ANCHOR -> {
                drawCircle(tint, radius = w * 0.20f, center = Offset(w * 0.50f, h * 0.50f), style = s)
                drawLine(tint, Offset(w * 0.50f, h * 0.10f), Offset(w * 0.50f, h * 0.30f), s.width, cap = StrokeCap.Round)
                drawLine(tint, Offset(w * 0.50f, h * 0.70f), Offset(w * 0.50f, h * 0.90f), s.width, cap = StrokeCap.Round)
                drawLine(tint, Offset(w * 0.10f, h * 0.50f), Offset(w * 0.30f, h * 0.50f), s.width, cap = StrokeCap.Round)
                drawLine(tint, Offset(w * 0.70f, h * 0.50f), Offset(w * 0.90f, h * 0.50f), s.width, cap = StrokeCap.Round)
            }
            AeTool.GRAPH -> {
                val p = Path().apply {
                    moveTo(w * 0.12f, h * 0.80f)
                    cubicTo(w * 0.42f, h * 0.80f, w * 0.58f, h * 0.20f, w * 0.88f, h * 0.20f)
                }
                drawPath(p, tint, style = s)
            }
        }
    }
}
