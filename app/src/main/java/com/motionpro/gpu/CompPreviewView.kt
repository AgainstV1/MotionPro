package com.motionpro.gpu

import android.graphics.Bitmap
import android.opengl.GLSurfaceView
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.viewinterop.AndroidView
import com.motionpro.model.Composition

/**
 * Compose-hosted OpenGL ES 2.0 Composition Viewer with optional AE safe-area crosshair,
 * 3D axis gizmo overlay, and direct touch camera orbiting when the Camera tool (`C`) is active.
 */
@Composable
fun CompPreviewView(
    comp: Composition,
    playheadSec: Double,
    swapAB: Boolean,
    showSafeGuides: Boolean,
    showAxisGizmo: Boolean,
    orbitEnabled: Boolean,
    customClipA: Bitmap?,
    customClipB: Bitmap?,
    onOrbitDrag: (dxDeg: Double, dyDeg: Double) -> Unit,
    modifier: Modifier = Modifier
) {
    val renderer = remember { MotionGlRenderer() }

    Box(
        modifier = modifier.pointerInput(orbitEnabled) {
            if (!orbitEnabled) return@pointerInput
            detectDragGestures { change, drag ->
                change.consume()
                onOrbitDrag(drag.x * 0.45, drag.y * 0.35)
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

        if (showSafeGuides || showAxisGizmo) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                if (showSafeGuides) {
                    val dash = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f)
                    val guideColor = Color(0x66A78BFA)
                    // Action safe (90%) & Title safe (80%)
                    drawRect(
                        color = guideColor,
                        topLeft = Offset(w * 0.05f, h * 0.05f),
                        size = Size(w * 0.90f, h * 0.90f),
                        style = Stroke(width = 1.2f, pathEffect = dash)
                    )
                    drawRect(
                        color = Color(0x4438BDF8),
                        topLeft = Offset(w * 0.10f, h * 0.10f),
                        size = Size(w * 0.80f, h * 0.80f),
                        style = Stroke(width = 1f, pathEffect = dash)
                    )
                    drawLine(guideColor, Offset(w * 0.5f - 14f, h * 0.5f), Offset(w * 0.5f + 14f, h * 0.5f), strokeWidth = 1.2f)
                    drawLine(guideColor, Offset(w * 0.5f, h * 0.5f - 14f), Offset(w * 0.5f, h * 0.5f + 14f), strokeWidth = 1.2f)
                }
                if (showAxisGizmo) {
                    val ox = 42f
                    val oy = h - 42f
                    // AE RGB axis gizmo (X red, Y green, Z blue)
                    drawLine(Color(0xFFEF4444), Offset(ox, oy), Offset(ox + 26f, oy), strokeWidth = 2.6f)
                    drawLine(Color(0xFF22C55E), Offset(ox, oy), Offset(ox, oy - 26f), strokeWidth = 2.6f)
                    drawLine(Color(0xFF38BDF8), Offset(ox, oy), Offset(ox - 16f, oy + 14f), strokeWidth = 2.6f)
                    drawCircle(Color.White, radius = 3f, center = Offset(ox, oy))
                }
            }
        }
    }
}
