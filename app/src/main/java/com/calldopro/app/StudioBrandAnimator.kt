package com.calldopro.app

import android.animation.AnimatorSet
import android.animation.ObjectAnimator
import android.animation.ValueAnimator
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Shader
import android.view.View
import android.view.animation.AccelerateDecelerateInterpolator
import android.widget.TextView

object StudioBrandAnimator {

    fun animateStudioBadge(view: View) {
        val alphaPulse = ObjectAnimator.ofFloat(view, View.ALPHA, 0.72f, 1.0f).apply {
            duration = 1800L
            repeatCount = ValueAnimator.INFINITE
            repeatMode = ValueAnimator.REVERSE
            interpolator = AccelerateDecelerateInterpolator()
        }

        val scaleX = ObjectAnimator.ofFloat(view, View.SCALE_X, 0.985f, 1.015f).apply {
            duration = 1800L
            repeatCount = ValueAnimator.INFINITE
            repeatMode = ValueAnimator.REVERSE
            interpolator = AccelerateDecelerateInterpolator()
        }

        val scaleY = ObjectAnimator.ofFloat(view, View.SCALE_Y, 0.985f, 1.015f).apply {
            duration = 1800L
            repeatCount = ValueAnimator.INFINITE
            repeatMode = ValueAnimator.REVERSE
            interpolator = AccelerateDecelerateInterpolator()
        }

        AnimatorSet().apply {
            playTogether(alphaPulse, scaleX, scaleY)
            start()
        }

        // If it's a TextView, apply a subtle frost-cyan shimmer sweep across the text
        if (view is TextView) {
            view.post {
                val w = view.paint.measureText(view.text.toString()).coerceAtLeast(100f)
                val shader = LinearGradient(
                    0f, 0f, w, 0f,
                    intArrayOf(0xFF94A3B8.toInt(), 0xFF7DD3FC.toInt(), 0xFFFFFFFF.toInt(), 0xFF38BDF8.toInt(), 0xFF94A3B8.toInt()),
                    floatArrayOf(0f, 0.35f, 0.5f, 0.65f, 1f),
                    Shader.TileMode.CLAMP
                )
                view.paint.shader = shader
                val matrix = Matrix()
                ValueAnimator.ofFloat(-w, w * 2f).apply {
                    duration = 3200L
                    repeatCount = ValueAnimator.INFINITE
                    addUpdateListener { anim ->
                        val tx = anim.animatedValue as Float
                        matrix.setTranslate(tx, 0f)
                        shader.setLocalMatrix(matrix)
                        view.invalidate()
                    }
                    start()
                }
            }
        }
    }
}
