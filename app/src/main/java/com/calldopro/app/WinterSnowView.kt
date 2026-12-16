package com.calldopro.app

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.util.AttributeSet
import android.view.View
import kotlin.math.sin
import kotlin.random.Random

class WinterSnowView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {

    private data class Flake(
        var x: Float,
        var y: Float,
        val radius: Float,
        val speedY: Float,
        val driftX: Float,
        val phase: Float,
        val alpha: Int,
        val isFrostCyan: Boolean
    )

    private val flakes = mutableListOf<Flake>()
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    var snowEnabled: Boolean = true
        set(value) {
            field = value
            visibility = if (value) VISIBLE else GONE
            if (value) postInvalidateOnAnimation()
        }

    init {
        isClickable = false
        isFocusable = false
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        if (w <= 0 || h <= 0) return
        flakes.clear()
        val rng = Random(2026)
        for (i in 0 until 65) {
            flakes.add(
                Flake(
                    x = rng.nextFloat() * w,
                    y = rng.nextFloat() * h,
                    radius = 2.0f + rng.nextFloat() * 4.2f,
                    speedY = 1.1f + rng.nextFloat() * 2.4f,
                    driftX = (rng.nextFloat() - 0.5f) * 0.8f,
                    phase = rng.nextFloat() * 6.28f,
                    alpha = 85 + rng.nextInt(155),
                    isFrostCyan = i % 4 == 0
                )
            )
        }
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (!snowEnabled) return
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return

        for (f in flakes) {
            f.y += f.speedY
            f.x += f.driftX + sin((f.y / 48f) + f.phase) * 0.55f

            if (f.y > h + 12f) {
                f.y = -12f
                f.x = Random.nextFloat() * w
            }
            if (f.x < -12f) f.x += w + 24f else if (f.x > w + 12f) f.x -= w + 24f

            paint.color = if (f.isFrostCyan) {
                Color.argb(f.alpha, 125, 211, 252)
            } else {
                Color.argb(f.alpha, 241, 245, 249)
            }
            canvas.drawCircle(f.x, f.y, f.radius, paint)
        }

        postInvalidateOnAnimation()
    }
}
