package com.motionpro.gpu

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Shader

/**
 * Generates crisp, cinematic procedural A/B preview frames so MotionPro looks vivid
 * and makes every blur, glitch, 3D turn, and grade crystal clear out-of-the-box.
 */
object SampleMediaGenerator {

    fun makeClipA(w: Int = 720, h: Int = 720): Bitmap = drawScene(
        w = w,
        h = h,
        title = "CLIP A",
        subtitle = "OUTGOING SHOT",
        topColor = Color.rgb(18, 28, 58),
        midColor = Color.rgb(220, 92, 68),
        botColor = Color.rgb(252, 186, 78),
        accent = Color.rgb(255, 226, 150),
        shapeVariant = 0
    )

    fun makeClipB(w: Int = 720, h: Int = 720): Bitmap = drawScene(
        w = w,
        h = h,
        title = "CLIP B",
        subtitle = "INCOMING SHOT",
        topColor = Color.rgb(14, 18, 42),
        midColor = Color.rgb(74, 62, 178),
        botColor = Color.rgb(34, 196, 192),
        accent = Color.rgb(165, 243, 252),
        shapeVariant = 1
    )

    private fun drawScene(
        w: Int, h: Int,
        title: String, subtitle: String,
        topColor: Int, midColor: Int, botColor: Int,
        accent: Int, shapeVariant: Int
    ): Bitmap {
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)

        p.shader = LinearGradient(
            0f, 0f, w * 0.25f, h.toFloat(),
            intArrayOf(topColor, midColor, botColor),
            floatArrayOf(0f, 0.56f, 1f),
            Shader.TileMode.CLAMP
        )
        c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), p)
        p.shader = null

        // Subtle optical calibration grid so distortion / blur / RGB split are immediately visible
        p.color = Color.argb(38, 255, 255, 255)
        p.strokeWidth = 2f
        val step = w / 8f
        var x = step
        while (x < w) {
            c.drawLine(x, 0f, x, h.toFloat(), p)
            x += step
        }
        var y = step
        while (y < h) {
            c.drawLine(0f, y, w.toFloat(), y, p)
            y += step
        }

        // Stylized horizon / focal sun-or-prism graphic
        if (shapeVariant == 0) {
            p.color = Color.argb(225, 255, 232, 180)
            c.drawCircle(w * 0.5f, h * 0.42f, w * 0.17f, p)
            p.color = Color.argb(180, 26, 20, 48)
            val m = Path().apply {
                moveTo(0f, h * 0.72f)
                lineTo(w * 0.28f, h * 0.50f)
                lineTo(w * 0.52f, h * 0.65f)
                lineTo(w * 0.76f, h * 0.46f)
                lineTo(w.toFloat(), h * 0.68f)
                lineTo(w.toFloat(), h.toFloat())
                lineTo(0f, h.toFloat())
                close()
            }
            c.drawPath(m, p)
        } else {
            p.color = Color.argb(90, 255, 255, 255)
            p.style = Paint.Style.STROKE
            p.strokeWidth = 10f
            c.drawCircle(w * 0.5f, h * 0.44f, w * 0.21f, p)
            p.strokeWidth = 4f
            c.drawCircle(w * 0.5f, h * 0.44f, w * 0.29f, p)
            p.style = Paint.Style.FILL
            p.color = Color.argb(200, 120, 240, 255)
            val d = Path().apply {
                moveTo(w * 0.5f, h * 0.27f)
                lineTo(w * 0.63f, h * 0.44f)
                lineTo(w * 0.5f, h * 0.61f)
                lineTo(w * 0.37f, h * 0.44f)
                close()
            }
            c.drawPath(d, p)
        }

        // Corner framing ticks
        p.color = Color.argb(170, 255, 255, 255)
        p.strokeWidth = 5f
        val pad = 34f
        val arm = 36f
        c.drawLine(pad, pad, pad + arm, pad, p); c.drawLine(pad, pad, pad, pad + arm, p)
        c.drawLine(w - pad, pad, w - pad - arm, pad, p); c.drawLine(w - pad, pad, w - pad, pad + arm, p)
        c.drawLine(pad, h - pad, pad + arm, h - pad, p); c.drawLine(pad, h - pad, pad, h - pad - arm, p)
        c.drawLine(w - pad, h - pad, w - pad - arm, h - pad, p); c.drawLine(w - pad, h - pad, w - pad, h - pad - arm, p)

        // Crisp label pill
        p.color = Color.argb(185, 12, 12, 20)
        c.drawRoundRect(w * 0.22f, h * 0.76f, w * 0.78f, h * 0.90f, 18f, 18f, p)
        p.color = accent
        p.textAlign = Paint.Align.CENTER
        p.textSize = w * 0.082f
        p.isFakeBoldText = true
        c.drawText(title, w * 0.5f, h * 0.835f, p)
        p.color = Color.argb(215, 236, 236, 245)
        p.isFakeBoldText = false
        p.textSize = w * 0.032f
        c.drawText(subtitle, w * 0.5f, h * 0.878f, p)
        return bmp
    }
}
