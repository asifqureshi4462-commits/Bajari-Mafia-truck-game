package com.example.engine

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.opengl.GLES20
import android.opengl.GLUtils

/**
 * Generates crisp procedural OpenGL ES textures on the GL thread for authentic
 * Tata Signa 4825.TK exterior badging, honeycomb grille mesh, number plate,
 * center console switch fascia, and geometric crimson seat upholstery.
 */
class SignaTextures {
    var numberPlateTex: Int = 0; private set
    var tataTailgateTex: Int = 0; private set
    var tataBrowTex: Int = 0; private set
    var honeycombTex: Int = 0; private set
    var switchPanelTex: Int = 0; private set
    var seatFabricTex: Int = 0; private set
    var doorBadgeTex: Int = 0; private set
    var signaWordTex: Int = 0; private set
    var tunnelMatTex: Int = 0; private set

    private var initialized = false

    fun initIfNeeded() {
        if (initialized) return
        initialized = true
        numberPlateTex = uploadBitmap(drawNumberPlate())
        tataTailgateTex = uploadBitmap(drawTataTailgateBadge())
        tataBrowTex = uploadBitmap(drawTataBrowBadge())
        honeycombTex = uploadBitmap(drawHoneycombGrille())
        switchPanelTex = uploadBitmap(drawSwitchPanel())
        seatFabricTex = uploadBitmap(drawSeatFabric())
        doorBadgeTex = uploadBitmap(drawDoorBadge())
        signaWordTex = uploadBitmap(drawSignaWordmark())
        tunnelMatTex = uploadBitmap(drawTunnelRubberMat())
    }

    fun release() {
        val ids = intArrayOf(
            numberPlateTex, tataTailgateTex, tataBrowTex,
            honeycombTex, switchPanelTex, seatFabricTex,
            doorBadgeTex, signaWordTex, tunnelMatTex
        ).filter { it != 0 }.toIntArray()
        if (ids.isNotEmpty()) GLES20.glDeleteTextures(ids.size, ids, 0)
        numberPlateTex = 0; tataTailgateTex = 0; tataBrowTex = 0
        honeycombTex = 0; switchPanelTex = 0; seatFabricTex = 0
        doorBadgeTex = 0; signaWordTex = 0; tunnelMatTex = 0
        initialized = false
    }

    private fun uploadBitmap(bmp: Bitmap): Int {
        val ids = IntArray(1)
        GLES20.glGenTextures(1, ids, 0)
        val id = ids[0]
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, id)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR_MIPMAP_LINEAR)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_CLAMP_TO_EDGE)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_CLAMP_TO_EDGE)
        GLUtils.texImage2D(GLES20.GL_TEXTURE_2D, 0, bmp, 0)
        GLES20.glGenerateMipmap(GLES20.GL_TEXTURE_2D)
        bmp.recycle()
        return id
    }

    private fun drawNumberPlate(): Bitmap {
        val bmp = Bitmap.createBitmap(256, 128, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        c.drawColor(Color.rgb(246, 248, 250))
        // Subtle metallic plate border
        p.style = Paint.Style.STROKE
        p.color = Color.rgb(34, 38, 44)
        p.strokeWidth = 6f
        c.drawRoundRect(RectF(6f, 6f, 250f, 122f), 10f, 10f, p)
        // Corner rivets
        p.style = Paint.Style.FILL
        p.color = Color.rgb(95, 102, 112)
        c.drawCircle(24f, 22f, 5f, p)
        c.drawCircle(232f, 22f, 5f, p)
        // Bold centered SIGNA 4825.TK text
        p.color = Color.rgb(16, 19, 24)
        p.textAlign = Paint.Align.CENTER
        p.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        p.textSize = 44f
        c.drawText("SIGNA", 128f, 58f, p)
        p.textSize = 40f
        c.drawText("4825.TK", 128f, 104f, p)
        return bmp
    }

    private fun drawTataTailgateBadge(): Bitmap {
        val bmp = Bitmap.createBitmap(256, 96, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        // Transparent/white badge stencil (multiplies nicely on sky-blue rock body!)
        c.drawColor(Color.rgb(248, 251, 255))
        p.color = Color.rgb(18, 128, 194)
        p.textAlign = Paint.Align.CENTER
        p.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        p.textSize = 74f
        p.letterSpacing = 0.08f
        c.drawText("TATA", 128f, 74f, p)
        return bmp
    }

    private fun drawTataBrowBadge(): Bitmap {
        val bmp = Bitmap.createBitmap(256, 80, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        c.drawColor(Color.rgb(238, 242, 246))
        p.color = Color.rgb(28, 34, 42)
        p.textAlign = Paint.Align.CENTER
        p.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        p.textSize = 54f
        p.letterSpacing = 0.10f
        c.drawText("TATA", 128f, 59f, p)
        return bmp
    }

    private fun drawSignaWordmark(): Bitmap {
        val bmp = Bitmap.createBitmap(256, 64, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        c.drawColor(Color.rgb(236, 240, 244))
        p.color = Color.rgb(34, 42, 52)
        p.textAlign = Paint.Align.CENTER
        p.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD_ITALIC)
        p.textSize = 42f
        p.letterSpacing = 0.08f
        c.drawText("SIGNA", 128f, 46f, p)
        // Iconic red chevron tick on right
        p.color = Color.rgb(208, 42, 36)
        val path = Path().apply {
            moveTo(212f, 18f); lineTo(234f, 18f); lineTo(222f, 46f); lineTo(202f, 46f); close()
        }
        c.drawPath(path, p)
        return bmp
    }

    private fun drawDoorBadge(): Bitmap {
        val bmp = Bitmap.createBitmap(256, 64, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        c.drawColor(Color.rgb(240, 244, 248))
        p.color = Color.rgb(28, 34, 44)
        p.textAlign = Paint.Align.CENTER
        p.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        p.textSize = 36f
        c.drawText("4825.TK", 128f, 44f, p)
        p.color = Color.rgb(222, 134, 34)
        c.drawRect(14f, 52f, 242f, 59f, p)
        return bmp
    }

    private fun drawHoneycombGrille(): Bitmap {
        val bmp = Bitmap.createBitmap(256, 128, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        c.drawColor(Color.rgb(12, 14, 18))
        val stepX = 16f
        val stepY = 14f
        p.style = Paint.Style.STROKE
        p.strokeWidth = 2.6f
        p.color = Color.rgb(46, 52, 62)
        var row = 0
        var y = 4f
        while (y < 140f) {
            val offset = if (row % 2 == 0) 0f else stepX * 0.5f
            var x = -stepX + offset
            while (x < 270f) {
                val path = Path().apply {
                    moveTo(x, y - 6f)
                    lineTo(x + 7f, y - 2f)
                    lineTo(x + 7f, y + 6f)
                    lineTo(x, y + 10f)
                    lineTo(x - 7f, y + 6f)
                    lineTo(x - 7f, y - 2f)
                    close()
                }
                c.drawPath(path, p)
                x += stepX
            }
            y += stepY
            row++
        }
        // Dark chrome rim sheen along top edge
        p.style = Paint.Style.FILL
        p.shader = LinearGradient(0f, 0f, 0f, 28f, Color.argb(95, 210, 220, 232), Color.TRANSPARENT, Shader.TileMode.CLAMP)
        c.drawRect(0f, 0f, 256f, 28f, p)
        return bmp
    }

    private fun drawSwitchPanel(): Bitmap {
        val bmp = Bitmap.createBitmap(256, 256, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        // Dark charcoal satin console face
        c.drawColor(Color.rgb(24, 27, 32))
        p.style = Paint.Style.STROKE
        p.strokeWidth = 4f
        p.color = Color.rgb(54, 60, 70)
        c.drawRoundRect(RectF(6f, 6f, 250f, 250f), 14f, 14f, p)

        // Top-left 3 rotary AC climate dials
        p.style = Paint.Style.FILL
        for (i in 0..2) {
            val cx = 42f + i * 48f
            val cy = 52f
            p.color = Color.rgb(14, 16, 20)
            c.drawCircle(cx, cy, 19f, p)
            p.style = Paint.Style.STROKE
            p.strokeWidth = 3f
            p.color = when (i) {
                0 -> Color.rgb(66, 165, 245) // blue cold
                1 -> Color.rgb(210, 215, 224) // fan white
                else -> Color.rgb(239, 83, 80) // red warm
            }
            c.drawArc(RectF(cx - 21f, cy - 21f, cx + 21f, cy + 21f), 140f, 260f, false, p)
            p.style = Paint.Style.FILL
            p.color = Color.rgb(68, 74, 84)
            c.drawCircle(cx, cy, 13f, p)
            p.color = Color.WHITE
            c.drawRect(cx - 2f, cy - 12f, cx + 2f, cy - 2f, p)
        }

        // Right-side rocker switch bank (2 columns x 5 rows — exact Signa look!)
        for (r in 0..4) {
            for (col in 0..1) {
                val x0 = 186f + col * 30f
                val y0 = 26f + r * 38f
                p.color = if (r == 4 && col == 0) Color.rgb(198, 42, 36)
                else if (r == 3 && col == 1) Color.rgb(212, 138, 32)
                else Color.rgb(12, 14, 18)
                c.drawRoundRect(RectF(x0, y0, x0 + 24f, y0 + 30f), 4f, 4f, p)
                // Glowing tiny indicator bar
                p.color = when {
                    r == 4 && col == 0 -> Color.rgb(255, 190, 180)
                    r == 0 && col == 0 -> Color.rgb(46, 204, 113)
                    r == 1 && col == 1 -> Color.rgb(245, 176, 65)
                    r == 2 && col == 0 -> Color.rgb(52, 152, 219)
                    else -> Color.rgb(148, 156, 168)
                }
                c.drawRect(x0 + 6f, y0 + 7f, x0 + 18f, y0 + 11f, p)
                c.drawRect(x0 + 5f, y0 + 20f, x0 + 19f, y0 + 24f, p)
            }
        }

        // Mid DIN audio / cubby recess
        p.color = Color.rgb(14, 16, 20)
        c.drawRoundRect(RectF(18f, 96f, 168f, 146f), 6f, 6f, p)
        p.color = Color.rgb(52, 72, 92)
        c.drawRoundRect(RectF(30f, 108f, 156f, 134f), 4f, 4f, p)
        p.color = Color.rgb(140, 210, 255)
        p.textSize = 18f
        p.textAlign = Paint.Align.CENTER
        c.drawText("FM 98.3 • RAJOURI", 93f, 127f, p)

        // Lower ash-tray / utility pocket
        p.color = Color.rgb(16, 18, 22)
        c.drawRoundRect(RectF(18f, 162f, 168f, 228f), 8f, 8f, p)
        p.color = Color.rgb(44, 48, 56)
        c.drawRect(28f, 190f, 158f, 196f, p)

        return bmp
    }

    private fun drawSeatFabric(): Bitmap {
        val bmp = Bitmap.createBitmap(256, 256, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        // Exact Tata Signa terracotta-crimson patterned center upholstery!
        c.drawColor(Color.rgb(138, 52, 50))
        val cell = 32
        for (y in 0 until 256 step cell) {
            for (x in 0 until 256 step cell) {
                val shift = if (((y / cell) % 2) == 0) 0 else cell / 2
                // Diagonal cream/taupe woven diamond clusters matching interior photos
                p.color = Color.rgb(218, 206, 194)
                val cx = (x + shift) % 256
                val cy = y + cell / 2
                val path = Path().apply {
                    moveTo(cx.toFloat(), cy - 9f)
                    lineTo(cx + 9f, cy.toFloat())
                    lineTo(cx.toFloat(), cy + 9f)
                    lineTo(cx - 9f, cy.toFloat())
                    close()
                }
                c.drawPath(path, p)
                p.color = Color.rgb(108, 36, 36)
                c.drawCircle(cx.toFloat(), cy.toFloat(), 3.6f, p)
                // Fine crossweave hatch dots
                p.color = Color.rgb(174, 88, 82)
                c.drawRect((cx + 12) % 256f, (y + 4).toFloat(), ((cx + 12) % 256f) + 5f, (y + 9).toFloat(), p)
            }
        }
        return bmp
    }

    private fun drawTunnelRubberMat(): Bitmap {
        val bmp = Bitmap.createBitmap(256, 256, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        c.drawColor(Color.rgb(24, 26, 30))
        p.color = Color.rgb(42, 46, 52)
        p.strokeWidth = 2.5f
        for (y in 0 until 256 step 16) {
            for (x in 0 until 256 step 16) {
                val off = if ((y / 16) % 2 == 0) 0f else 8f
                c.drawRect(x + off, y.toFloat(), x + off + 6f, y + 6f, p)
            }
        }
        return bmp
    }
}
