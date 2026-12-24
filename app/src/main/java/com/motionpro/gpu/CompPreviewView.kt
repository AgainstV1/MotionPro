package com.motionpro.gpu

import android.graphics.Bitmap
import android.opengl.GLSurfaceView
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.motionpro.model.CompEngine
import com.motionpro.model.Composition
import com.motionpro.model.PropId
import com.motionpro.ui.AeTheme
import com.motionpro.ui.AeTool
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

private enum class DragMode { MOVE, SCALE, ROTATE, ORBIT }

/**
 * Interactive OpenGL ES 2.0 Composition Viewer with authentic After Effects direct manipulation:
 * - Blue bounding box with 8 corner/edge scale handles & top rotation knob
 * - Center anchor crosshair
 * - Dotted blue motion path + keyframe knot squares
 * - Single unified pointer handler: 1 finger moves/scales/rotates/orbits; 2 fingers pinch-zoom
 * - Subtle live value HUD shown only while dragging
 */
@Composable
fun CompPreviewView(
    comp: Composition,
    playheadSec: Double,
    activeTool: AeTool,
    swapAB: Boolean,
    showSafeGuides: Boolean,
    showAxisGizmo: Boolean,
    showMotionPath: Boolean,
    customClipA: Bitmap?,
    customClipB: Bitmap?,
    onDragStart: () -> Unit,
    onMoveDelta: (dxPct: Double, dyPct: Double) -> Unit,
    onScaleChange: (scalePct: Double) -> Unit,
    onRotationChange: (rotDeg: Double) -> Unit,
    onOrbitDrag: (dxDeg: Double, dyDeg: Double) -> Unit,
    onPinchZoom: (factor: Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val renderer = remember { MotionGlRenderer() }
    var viewSize by remember { mutableStateOf(IntSize(1, 1)) }
    var dragMode by remember { mutableStateOf<DragMode?>(null) }
    var hudText by remember { mutableStateOf<String?>(null) }

    val latestComp by rememberUpdatedState(comp)
    val latestTime by rememberUpdatedState(playheadSec)
    val latestTool by rememberUpdatedState(activeTool)

    val posX = CompEngine.evalProp(comp, PropId.POS_X, playheadSec).toFloat()
    val posY = CompEngine.evalProp(comp, PropId.POS_Y, playheadSec).toFloat()
    val scalePct = CompEngine.evalProp(comp, PropId.SCALE, playheadSec).toFloat().coerceAtLeast(10f)
    val rotDeg = CompEngine.evalProp(comp, PropId.ROTATION, playheadSec).toFloat()
    val pathPts = remember(comp) { CompEngine.sampleMotionPath(comp) }
    val knots = remember(comp) { CompEngine.motionPathKnots(comp) }

    fun boxGeometry(w: Float, h: Float, px: Float, py: Float, sc: Float): Triple<Offset, Float, Float> {
        val cx = w * 0.5f + (px / 100f) * w * 0.5f
        val cy = h * 0.5f + (py / 100f) * h * 0.5f
        val bw = w * 0.56f * (sc / 100f)
        val bh = h * 0.56f * (sc / 100f)
        return Triple(Offset(cx, cy), bw, bh)
    }

    Box(
        modifier = modifier
            .onSizeChanged { viewSize = it }
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    onDragStart()
                    val start = down.position
                    val w = viewSize.width.toFloat().coerceAtLeast(1f)
                    val h = viewSize.height.toFloat().coerceAtLeast(1f)
                    val curX0 = CompEngine.evalProp(latestComp, PropId.POS_X, latestTime).toFloat()
                    val curY0 = CompEngine.evalProp(latestComp, PropId.POS_Y, latestTime).toFloat()
                    val curS0 = CompEngine.evalProp(latestComp, PropId.SCALE, latestTime).toFloat()
                    val curR0 = CompEngine.evalProp(latestComp, PropId.ROTATION, latestTime).toFloat()
                    val (center0, bw0, bh0) = boxGeometry(w, h, curX0, curY0, curS0)

                    var startAngle = 0.0
                    var startRot = curR0.toDouble()
                    var startDist = 1f
                    var startScale = curS0.toDouble()

                    dragMode = when (latestTool) {
                        AeTool.CAMERA_ORBIT -> DragMode.ORBIT
                        AeTool.ROTATE -> {
                            startAngle = atan2((start.y - center0.y).toDouble(), (start.x - center0.x).toDouble())
                            DragMode.ROTATE
                        }
                        else -> {
                            val rad = Math.toRadians(curR0.toDouble())
                            val rotLocalY = -(bh0 * 0.5f + 28f)
                            val knob = Offset(
                                center0.x + (-sin(rad) * rotLocalY).toFloat(),
                                center0.y + (cos(rad) * rotLocalY).toFloat()
                            )
                            val cornerDist = listOf(
                                Offset(-bw0 * 0.5f, -bh0 * 0.5f),
                                Offset(bw0 * 0.5f, -bh0 * 0.5f),
                                Offset(bw0 * 0.5f, bh0 * 0.5f),
                                Offset(-bw0 * 0.5f, bh0 * 0.5f)
                            ).minOfOrNull { lc ->
                                val wx = center0.x + (lc.x * cos(rad) - lc.y * sin(rad)).toFloat()
                                val wy = center0.y + (lc.x * sin(rad) + lc.y * cos(rad)).toFloat()
                                hypot(start.x - wx, start.y - wy)
                            } ?: 999f

                            when {
                                hypot(start.x - knob.x, start.y - knob.y) < 36f -> {
                                    startAngle = atan2((start.y - center0.y).toDouble(), (start.x - center0.x).toDouble())
                                    DragMode.ROTATE
                                }
                                cornerDist < 38f -> {
                                    startDist = hypot(start.x - center0.x, start.y - center0.y).coerceAtLeast(16f)
                                    startScale = curS0.toDouble()
                                    DragMode.SCALE
                                }
                                else -> DragMode.MOVE
                            }
                        }
                    }

                    do {
                        val event = awaitPointerEvent()
                        val pressed = event.changes.filter { it.pressed }
                        if (pressed.size >= 2) {
                            val zoom = event.calculateZoom()
                            if (zoom != 1f) {
                                if (latestTool == AeTool.CAMERA_ORBIT) {
                                    onPinchZoom(zoom)
                                    hudText = "Dist %.2f".format(latestComp.cameraStart.distance)
                                } else {
                                    val nextS = (CompEngine.evalProp(latestComp, PropId.SCALE, latestTime) * zoom).coerceIn(10.0, 350.0)
                                    onScaleChange(nextS)
                                    hudText = "Scale %.0f%%".format(nextS)
                                }
                            }
                            pressed.forEach { it.consume() }
                        } else if (pressed.size == 1) {
                            val change = pressed.first()
                            val drag = change.positionChange()
                            if (drag != Offset.Zero) {
                                change.consume()
                                val curX = CompEngine.evalProp(latestComp, PropId.POS_X, latestTime).toFloat()
                                val curY = CompEngine.evalProp(latestComp, PropId.POS_Y, latestTime).toFloat()
                                val curS = CompEngine.evalProp(latestComp, PropId.SCALE, latestTime).toFloat()
                                val (center, _, _) = boxGeometry(w, h, curX, curY, curS)

                                when (dragMode) {
                                    DragMode.ORBIT -> {
                                        onOrbitDrag(drag.x * 0.45, drag.y * 0.35)
                                        hudText = "Yaw %.0f°  Pitch %.0f°".format(latestComp.cameraStart.yawDeg, latestComp.cameraStart.pitchDeg)
                                    }
                                    DragMode.MOVE -> {
                                        val dxPct = (drag.x / (w * 0.5f)) * 100.0
                                        val dyPct = (drag.y / (h * 0.5f)) * 100.0
                                        onMoveDelta(dxPct, dyPct)
                                        hudText = "X %.1f%%  Y %.1f%%".format(curX + dxPct, curY + dyPct)
                                    }
                                    DragMode.SCALE -> {
                                        val curDist = hypot(change.position.x - center.x, change.position.y - center.y).coerceAtLeast(10f)
                                        val nextS = (startScale * (curDist / startDist)).coerceIn(10.0, 350.0)
                                        onScaleChange(nextS)
                                        hudText = "Scale %.0f%%".format(nextS)
                                    }
                                    DragMode.ROTATE -> {
                                        val ang = atan2((change.position.y - center.y).toDouble(), (change.position.x - center.x).toDouble())
                                        val nextR = (startRot + Math.toDegrees(ang - startAngle)).coerceIn(-720.0, 720.0)
                                        onRotationChange(nextR)
                                        hudText = "Rot %.1f°".format(nextR)
                                    }
                                    null -> Unit
                                }
                            }
                        }
                    } while (pressed.isNotEmpty())
                    dragMode = null
                    hudText = null
                }
            }
    ) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                GLSurfaceView(ctx).apply {
                    setEGLContextClientVersion(2)
                    preserveEGLContextOnPause = true
                    setRenderer(renderer)
                    renderMode = GLSurfaceView.RENDERMODE_WHEN_DIRTY
                }
            },
            update = { view ->
                renderer.comp = comp
                renderer.playheadSec = playheadSec
                renderer.swapAB = swapAB
                renderer.customClipA = customClipA
                renderer.customClipB = customClipB
                view.requestRender()
            }
        )

        // AE Interactive Selection Overlay + Dotted Motion Path + Guides
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val blue = AeTheme.Blue

            if (showSafeGuides) {
                val dash = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)
                drawRect(Color(0x44B4BBC6), Offset(w * 0.05f, h * 0.05f), Size(w * 0.90f, h * 0.90f), style = Stroke(1f, pathEffect = dash))
                drawRect(Color(0x335B9CF5), Offset(w * 0.10f, h * 0.10f), Size(w * 0.80f, h * 0.80f), style = Stroke(1f, pathEffect = dash))
            }

            // Dotted blue AE motion path (just like reference screenshot)
            if (showMotionPath && pathPts.size >= 2) {
                val path = Path()
                pathPts.forEachIndexed { idx, (px, py) ->
                    val ox = w * 0.5f + (px.toFloat() / 100f) * w * 0.5f
                    val oy = h * 0.5f + (py.toFloat() / 100f) * h * 0.5f
                    if (idx == 0) path.moveTo(ox, oy) else path.lineTo(ox, oy)
                }
                drawPath(path, blue.copy(alpha = 0.85f), style = Stroke(1.8f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(5f, 5f), 0f)))
                knots.forEach { (kx, ky) ->
                    val ox = w * 0.5f + (kx.toFloat() / 100f) * w * 0.5f
                    val oy = h * 0.5f + (ky.toFloat() / 100f) * h * 0.5f
                    drawRect(blue, Offset(ox - 4f, oy - 4f), Size(8f, 8f))
                }
            }

            // Selection bounding box + 8 corner/edge handles + rotation knob + anchor crosshair
            val (center, bw, bh) = boxGeometry(w, h, posX, posY, scalePct)
            if (activeTool != AeTool.CAMERA_ORBIT) {
                withTransform({
                    rotate(degrees = rotDeg, pivot = center)
                }) {
                    val left = center.x - bw * 0.5f
                    val top = center.y - bh * 0.5f
                    drawRect(blue, Offset(left, top), Size(bw, bh), style = Stroke(1.5f))

                    // Rotation stem + knob
                    val stemTop = Offset(center.x, top - 28f)
                    drawLine(blue, Offset(center.x, top), stemTop, strokeWidth = 1.4f)
                    drawCircle(AeTheme.BgWindow, 6f, stemTop)
                    drawCircle(blue, 6f, stemTop, style = Stroke(1.6f))

                    // 8 crisp square handles
                    val hs = 7f
                    val handlePts = listOf(
                        Offset(left, top),
                        Offset(center.x, top),
                        Offset(left + bw, top),
                        Offset(left + bw, center.y),
                        Offset(left + bw, top + bh),
                        Offset(center.x, top + bh),
                        Offset(left, top + bh),
                        Offset(left, center.y)
                    )
                    handlePts.forEach { pt ->
                        drawRect(blue, Offset(pt.x - hs * 0.5f, pt.y - hs * 0.5f), Size(hs, hs))
                    }
                }

                // Anchor crosshair
                drawCircle(blue, 5.5f, center, style = Stroke(1.4f))
                drawLine(blue, Offset(center.x - 9f, center.y), Offset(center.x + 9f, center.y), strokeWidth = 1.2f)
                drawLine(blue, Offset(center.x, center.y - 9f), Offset(center.x, center.y + 9f), strokeWidth = 1.2f)
            }

            if (showAxisGizmo) {
                val ox = 32f
                val oy = h - 30f
                drawLine(Color(0xFFE05252), Offset(ox, oy), Offset(ox + 20f, oy), strokeWidth = 2f)
                drawLine(Color(0xFF34A86B), Offset(ox, oy), Offset(ox, oy - 20f), strokeWidth = 2f)
                drawLine(blue, Offset(ox, oy), Offset(ox - 12f, oy + 10f), strokeWidth = 2f)
                drawCircle(AeTheme.SilverIcon, 2.2f, Offset(ox, oy))
            }
        }

        // Minimal transient drag readout pill (hidden when idle)
        hudText?.let { txt ->
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 10.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(Color(0xCC121218))
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            ) {
                Text(txt, color = AeTheme.TextPrimary, fontSize = 10.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Medium)
            }
        }
    }
}
