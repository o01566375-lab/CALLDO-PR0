package com.calldopro.app

import android.animation.ValueAnimator
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorFilter
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.RectF
import android.graphics.SweepGradient
import android.graphics.drawable.Drawable
import android.view.View
import android.view.animation.LinearInterpolator

object EdgeGlowHelper {

    fun attachSlateEdgeGlow(target: View, cornerRadiusDp: Float = 14f) {
        val density = target.resources.displayMetrics.density
        val radiusPx = cornerRadiusDp * density
        val strokePx = 2.2f * density

        val glowDrawable = object : Drawable() {
            private var angle = 0f
            private val rect = RectF()
            private val matrix = Matrix()
            private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = strokePx
            }

            private val animator = ValueAnimator.ofFloat(0f, 360f).apply {
                duration = 3200L
                repeatCount = ValueAnimator.INFINITE
                interpolator = LinearInterpolator()
                addUpdateListener {
                    angle = it.animatedValue as Float
                    invalidateSelf()
                }
                start()
            }

            override fun draw(canvas: Canvas) {
                val b = bounds
                if (b.isEmpty) return
                val inset = strokePx / 2f + density
                rect.set(b.left + inset, b.top + inset, b.right - inset, b.bottom - inset)

                val cx = rect.centerX()
                val cy = rect.centerY()
                val shader = SweepGradient(
                    cx, cy,
                    intArrayOf(
                        Color.TRANSPARENT,
                        Color.argb(70, 148, 163, 184),
                        Color.argb(235, 241, 245, 249),
                        Color.argb(110, 148, 163, 184),
                        Color.TRANSPARENT
                    ),
                    floatArrayOf(0f, 0.35f, 0.50f, 0.65f, 1f)
                )
                matrix.setRotate(angle, cx, cy)
                shader.setLocalMatrix(matrix)
                paint.shader = shader
                canvas.drawRoundRect(rect, radiusPx, radiusPx, paint)
            }

            override fun setAlpha(alpha: Int) { paint.alpha = alpha }
            override fun setColorFilter(colorFilter: ColorFilter?) { paint.colorFilter = colorFilter }
            @Deprecated("Deprecated in Java")
            override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
        }

        target.overlay.add(glowDrawable)
        target.addOnLayoutChangeListener { _, l, t, r, b, _, _, _, _ ->
            glowDrawable.setBounds(0, 0, r - l, b - t)
        }
    }
}
