package com.calldopro.app

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import android.graphics.drawable.BitmapDrawable
import android.content.res.Resources
import kotlin.random.Random

object DistressedTextureHelper {

    private var cachedDrawable: BitmapDrawable? = null

    fun getGrungeBackground(res: Resources): BitmapDrawable {
        cachedDrawable?.let { return it }

        val w = 540
        val h = 960
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val rng = Random(1307) // Fixed seed so the texture looks consistent

        // 1. Deep obsidian-charcoal base
        canvas.drawColor(Color.parseColor("#06070A"))

        // 2. Subtle atmospheric smoke/cloud patches (like worn dark paper)
        val cloudPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        for (i in 0 until 14) {
            val cx = rng.nextFloat() * w
            val cy = rng.nextFloat() * h
            val radius = 140f + rng.nextFloat() * 240f
            cloudPaint.shader = RadialGradient(
                cx, cy, radius,
                intArrayOf(Color.argb(18, 220, 228, 240), Color.TRANSPARENT),
                null,
                Shader.TileMode.CLAMP
            )
            canvas.drawCircle(cx, cy, radius, cloudPaint)
        }

        // 3. Fine film grain & dust specks
        val grainPaint = Paint()
        for (i in 0 until 7500) {
            val x = rng.nextFloat() * w
            val y = rng.nextFloat() * h
            val alpha = rng.nextInt(8, 28)
            grainPaint.color = if (rng.nextBoolean()) {
                Color.argb(alpha, 235, 240, 248)
            } else {
                Color.argb(alpha + 10, 0, 0, 0)
            }
            canvas.drawPoint(x, y, grainPaint)
        }

        // 4. Subtle diagonal & vertical surface scratches (matching Noisead-2)
        val scratchPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            strokeCap = Paint.Cap.ROUND
        }
        for (i in 0 until 26) {
            val x1 = rng.nextFloat() * w
            val y1 = rng.nextFloat() * h
            val len = 18f + rng.nextFloat() * 85f
            val angle = if (i % 4 == 0) 1.52f else -0.65f + (rng.nextFloat() * 0.25f)
            val x2 = x1 + kotlin.math.cos(angle) * len
            val y2 = y1 + kotlin.math.sin(angle) * len
            scratchPaint.strokeWidth = 0.7f + rng.nextFloat() * 1.1f
            scratchPaint.color = Color.argb(rng.nextInt(18, 52), 226, 232, 240)
            canvas.drawLine(x1, y1, x2, y2, scratchPaint)
        }

        // 5. Worn inner edge border & dark vignette
        val edgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2f
            color = Color.argb(34, 203, 213, 225)
        }
        canvas.drawRect(14f, 14f, w - 14f, h - 14f, edgePaint)

        val vignettePaint = Paint()
        vignettePaint.shader = RadialGradient(
            w / 2f, h / 2f, h * 0.65f,
            intArrayOf(Color.TRANSPARENT, Color.argb(135, 2, 3, 5)),
            floatArrayOf(0.55f, 1.0f),
            Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), vignettePaint)

        val drawable = BitmapDrawable(res, bmp)
        cachedDrawable = drawable
        return drawable
    }
}
