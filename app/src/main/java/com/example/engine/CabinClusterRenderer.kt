package com.example.engine

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.opengl.GLES20
import android.opengl.GLUtils
import com.example.game.WeatherMode
import kotlin.math.cos
import kotlin.math.sin

/**
 * Generates and updates a live 512x256 OpenGL ES 2.0 instrument cluster texture
 * rendered directly onto the 3D dashboard screen inside the truck cabin.
 * Pre-allocates all Paint/RectF/Bitmap objects for smooth zero-GC updates.
 */
class CabinClusterRenderer {
    private val width = 512
    private val height = 256
    private val bitmap: Bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    private val canvas: Canvas = Canvas(bitmap)
    var textureId: Int = 0
        private set

    private var updateAccum = 1f // force draw on first cabin frame

    private val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val tickPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { strokeCap = Paint.Cap.ROUND }
    private val needlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { strokeCap = Paint.Cap.ROUND }
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        textAlign = Paint.Align.CENTER
    }
    private val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        textAlign = Paint.Align.LEFT
    }
    private val arcRect = RectF()
    private val barRect = RectF()
    private val frameRect = RectF(4f, 4f, width - 4f, height - 4f)
    private val oledRect = RectF(186f, 24f, 326f, 232f)

    fun ensureUploaded(): Int {
        if (textureId != 0) return textureId
        val ids = IntArray(1)
        GLES20.glGenTextures(1, ids, 0)
        textureId = ids[0]
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, textureId)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_CLAMP_TO_EDGE)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_CLAMP_TO_EDGE)
        GLUtils.texImage2D(GLES20.GL_TEXTURE_2D, 0, bitmap, 0)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, 0)
        return textureId
    }

    fun updateIfDue(
        dt: Float,
        truck: TruckPhysics,
        wantedStars: Int,
        handbrakeOn: Boolean,
        hornActive: Boolean,
        wipersActive: Boolean,
        weather: WeatherMode,
        isNight: Boolean,
        flashPhase: Float
    ): Int {
        ensureUploaded()
        updateAccum += dt
        if (updateAccum < 0.05f) return textureId // ~20 Hz crisp needle updates
        updateAccum = 0f

        renderBitmap(truck, wantedStars, handbrakeOn, hornActive, wipersActive, weather, isNight, flashPhase)

        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, textureId)
        GLUtils.texSubImage2D(GLES20.GL_TEXTURE_2D, 0, 0, 0, bitmap)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, 0)
        return textureId
    }

    private fun renderBitmap(
        truck: TruckPhysics,
        wantedStars: Int,
        handbrakeOn: Boolean,
        hornActive: Boolean,
        wipersActive: Boolean,
        weather: WeatherMode,
        isNight: Boolean,
        flashPhase: Float
    ) {
        val c = canvas
        c.drawColor(Color.rgb(9, 12, 18))

        // Glossy curved instrument housing bezel
        bgPaint.shader = LinearGradient(
            0f, 0f, 0f, height.toFloat(),
            Color.rgb(18, 25, 36), Color.rgb(6, 8, 12), Shader.TileMode.CLAMP
        )
        c.drawRoundRect(frameRect, 24f, 24f, bgPaint)
        bgPaint.shader = null

        ringPaint.color = if (isNight) Color.rgb(64, 168, 255) else Color.rgb(52, 134, 214)
        ringPaint.strokeWidth = 4f
        c.drawRoundRect(frameRect, 24f, 24f, ringPaint)

        // Left Analog Speedometer (0..80 km/h)
        val speedKmh = truck.speedKmh().coerceIn(0f, 88f)
        drawDial(
            cx = 98f,
            cy = 132f,
            r = 80f,
            fraction = (speedKmh / 80f).coerceIn(0f, 1f),
            valueText = speedKmh.toInt().toString(),
            unitText = "KM/H",
            maxLabel = 80,
            stepMajor = 20,
            isTach = false,
            isNight = isNight
        )

        // Right Analog Tachometer (0..30 x100 RPM)
        val rpmFrac = truck.rpm.coerceIn(0.12f, 1f)
        drawDial(
            cx = 414f,
            cy = 132f,
            r = 80f,
            fraction = rpmFrac,
            valueText = "%.1f".format(rpmFrac * 3.0f),
            unitText = "RPM x1000",
            maxLabel = 30,
            stepMajor = 5,
            isTach = true,
            isNight = isNight
        )

        // Center OLED Multi-Info Display
        fillPaint.color = Color.rgb(10, 17, 28)
        c.drawRoundRect(oledRect, 14f, 14f, fillPaint)
        ringPaint.color = if (wantedStars > 0 && sin(flashPhase * 2f) > 0f) Color.rgb(255, 68, 68) else Color.rgb(48, 126, 198)
        ringPaint.strokeWidth = 2.5f
        c.drawRoundRect(oledRect, 14f, 14f, ringPaint)

        // Top warning icon row
        drawIndicator(208f, 46f, "HL", truck.headlightsOn, Color.rgb(70, 175, 255))
        drawIndicator(244f, 46f, "P", handbrakeOn, Color.rgb(255, 64, 64))
        drawIndicator(276f, 46f, "W", wipersActive || weather == WeatherMode.RAIN, Color.rgb(92, 224, 198))
        drawIndicator(304f, 46f, "!", truck.offroad || truck.damage > 60f, Color.rgb(255, 196, 48))

        // Active Gear badge (large luminous readout)
        val gearText = truck.gearLabel()
        val gearColor = when (truck.gear) {
            -1 -> Color.rgb(255, 82, 82)
            0 -> Color.rgb(94, 194, 255)
            5 -> Color.rgb(98, 232, 134)
            else -> Color.rgb(255, 206, 68)
        }
        fillPaint.color = Color.argb(46, Color.red(gearColor), Color.green(gearColor), Color.blue(gearColor))
        barRect.set(222f, 64f, 290f, 126f)
        c.drawRoundRect(barRect, 12f, 12f, fillPaint)
        ringPaint.color = gearColor
        ringPaint.strokeWidth = 2.2f
        c.drawRoundRect(barRect, 12f, 12f, ringPaint)

        textPaint.color = gearColor
        textPaint.textSize = 44f
        c.drawText(gearText, 256f, 111f, textPaint)

        // Fuel, Air Brake Pressure, and Engine Health bars
        val fuelPct = (truck.fuelLiters / truck.maxFuelLiters.coerceAtLeast(1f)).coerceIn(0f, 1f)
        val airPct = (truck.airBrakePressureBar / 10f).coerceIn(0f, 1f)
        val healthPct = (1f - truck.damage / 100f).coerceIn(0f, 1f)

        drawBar("FUEL", fuelPct, 146f, if (fuelPct < 0.2f) Color.rgb(255, 76, 76) else Color.rgb(245, 190, 56))
        drawBar("AIR", airPct, 174f, if (truck.airBrakePressureBar < 5.5f) Color.rgb(255, 72, 66) else Color.rgb(82, 198, 255))
        drawBar("ENG", healthPct, 202f, if (healthPct < 0.35f) Color.rgb(255, 92, 64) else Color.rgb(82, 224, 122))

        // Subtle Horn / Police status banner at bottom center
        if (hornActive) {
            textPaint.color = Color.rgb(255, 214, 72)
            textPaint.textSize = 11f
            c.drawText("AIR HORN", 256f, 224f, textPaint)
        } else if (wantedStars > 0) {
            textPaint.color = Color.rgb(255, 86, 86)
            textPaint.textSize = 11f
            c.drawText("POLICE ★$wantedStars", 256f, 224f, textPaint)
        }
    }

    private fun drawIndicator(x: Float, y: Float, text: String, on: Boolean, activeColor: Int) {
        fillPaint.color = if (on) activeColor else Color.rgb(34, 42, 54)
        canvas.drawCircle(x, y, 11f, fillPaint)
        textPaint.color = if (on) Color.rgb(10, 14, 20) else Color.rgb(74, 86, 102)
        textPaint.textSize = 10f
        canvas.drawText(text, x, y + 4f, textPaint)
    }

    private fun drawBar(label: String, pct: Float, y: Float, barColor: Int) {
        labelPaint.color = Color.rgb(176, 196, 218)
        labelPaint.textSize = 10f
        canvas.drawText(label, 196f, y + 9f, labelPaint)

        barRect.set(232f, y, 316f, y + 12f)
        fillPaint.color = Color.rgb(28, 36, 48)
        canvas.drawRoundRect(barRect, 4f, 4f, fillPaint)

        if (pct > 0.02f) {
            barRect.set(232f, y, 232f + 84f * pct, y + 12f)
            fillPaint.color = barColor
            canvas.drawRoundRect(barRect, 4f, 4f, fillPaint)
        }
    }

    private fun drawDial(
        cx: Float,
        cy: Float,
        r: Float,
        fraction: Float,
        valueText: String,
        unitText: String,
        maxLabel: Int,
        stepMajor: Int,
        isTach: Boolean,
        isNight: Boolean
    ) {
        // Dial background
        fillPaint.color = Color.rgb(12, 16, 24)
        canvas.drawCircle(cx, cy, r, fillPaint)

        // Glowing blue outer halo ring
        ringPaint.color = if (isNight) Color.rgb(46, 168, 255) else Color.rgb(44, 132, 224)
        ringPaint.strokeWidth = 6f
        canvas.drawCircle(cx, cy, r - 3f, ringPaint)

        arcRect.set(cx - r + 10f, cy - r + 10f, cx + r - 10f, cy + r - 10f)
        ringPaint.strokeWidth = 7f
        val startAngle = 135f
        val sweepTotal = 270f

        if (isTach) {
            ringPaint.color = Color.rgb(46, 196, 108)
            canvas.drawArc(arcRect, startAngle, sweepTotal * 0.56f, false, ringPaint)
            ringPaint.color = Color.rgb(245, 184, 48)
            canvas.drawArc(arcRect, startAngle + sweepTotal * 0.56f, sweepTotal * 0.22f, false, ringPaint)
            ringPaint.color = Color.rgb(238, 64, 58)
            canvas.drawArc(arcRect, startAngle + sweepTotal * 0.78f, sweepTotal * 0.22f, false, ringPaint)
        } else {
            ringPaint.color = Color.rgb(54, 162, 248)
            canvas.drawArc(arcRect, startAngle, sweepTotal * 0.72f, false, ringPaint)
            ringPaint.color = Color.rgb(245, 184, 48)
            canvas.drawArc(arcRect, startAngle + sweepTotal * 0.72f, sweepTotal * 0.14f, false, ringPaint)
            ringPaint.color = Color.rgb(238, 64, 58)
            canvas.drawArc(arcRect, startAngle + sweepTotal * 0.86f, sweepTotal * 0.14f, false, ringPaint)
        }

        // Major & minor tick marks + labels
        val totalTicks = 16
        for (i in 0..totalTicks) {
            val f = i.toFloat() / totalTicks
            val deg = startAngle + sweepTotal * f
            val rad = Math.toRadians(deg.toDouble()).toFloat()
            val major = (i % 2 == 0)
            val innerR = if (major) r - 22f else r - 16f
            val outerR = r - 10f
            tickPaint.color = if (f >= 0.82f) Color.rgb(255, 86, 86) else Color.rgb(228, 236, 246)
            tickPaint.strokeWidth = if (major) 3f else 1.5f
            canvas.drawLine(
                cx + cos(rad) * innerR, cy + sin(rad) * innerR,
                cx + cos(rad) * outerR, cy + sin(rad) * outerR,
                tickPaint
            )
            if (major && (i % 4 == 0)) {
                val lbl = ((maxLabel * f).toInt() / stepMajor * stepMajor).toString()
                textPaint.color = Color.rgb(222, 232, 244)
                textPaint.textSize = 13f
                canvas.drawText(lbl, cx + cos(rad) * (r - 34f), cy + sin(rad) * (r - 34f) + 5f, textPaint)
            }
        }

        // Digital value readout
        textPaint.color = Color.WHITE
        textPaint.textSize = 24f
        canvas.drawText(valueText, cx, cy + 38f, textPaint)
        textPaint.color = Color.rgb(142, 184, 224)
        textPaint.textSize = 10f
        canvas.drawText(unitText, cx, cy + 52f, textPaint)

        // Sweeping crimson needle
        val needleDeg = startAngle + sweepTotal * fraction.coerceIn(0f, 1f)
        val nRad = Math.toRadians(needleDeg.toDouble()).toFloat()
        needlePaint.color = Color.rgb(255, 62, 52)
        needlePaint.strokeWidth = 4.5f
        canvas.drawLine(
            cx - cos(nRad) * 14f, cy - sin(nRad) * 14f,
            cx + cos(nRad) * (r - 14f), cy + sin(nRad) * (r - 14f),
            needlePaint
        )
        fillPaint.color = Color.rgb(200, 208, 218)
        canvas.drawCircle(cx, cy, 8f, fillPaint)
        fillPaint.color = Color.rgb(32, 36, 44)
        canvas.drawCircle(cx, cy, 4f, fillPaint)
    }

    fun release() {
        if (textureId != 0) {
            GLES20.glDeleteTextures(1, intArrayOf(textureId), 0)
            textureId = 0
        }
        if (!bitmap.isRecycled) {
            bitmap.recycle()
        }
    }
}
