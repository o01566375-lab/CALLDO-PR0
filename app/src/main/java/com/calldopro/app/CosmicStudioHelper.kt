package com.calldopro.app

import android.animation.ValueAnimator
import android.app.Activity
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Shader
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.animation.LinearInterpolator
import android.widget.FrameLayout
import android.widget.TextView
import kotlin.math.sin
import kotlin.random.Random

object CosmicStudioHelper {

    private const val TAG_COSMIC = "cosmic_studio_overlay_tag"

    fun attachCosmicAnimation(activity: Activity) {
        val root = activity.findViewById<ViewGroup>(android.R.id.content) ?: return
        root.post {
            val studioText = findTextView(root) {
                it.contains("13TH STAR LAB", ignoreCase = true) && !it.contains("ACTIVE", ignoreCase = true)
            } ?: return@post

            // 1. Add sweeping cosmic cyan-indigo-white shimmer to the text itself
            val textWidth = studioText.paint.measureText(studioText.text.toString()).coerceAtLeast(180f)
            val shader = LinearGradient(
                0f, 0f, textWidth, 0f,
                intArrayOf(
                    0xFF64748B.toInt(),
                    0xFF818CF8.toInt(),
                    0xFF38BDF8.toInt(),
                    0xFFFFFFFF.toInt(),
                    0xFF38BDF8.toInt(),
                    0xFF64748B.toInt()
                ),
                floatArrayOf(0f, 0.2f, 0.4f, 0.5f, 0.65f, 1f),
                Shader.TileMode.CLAMP
            )
            studioText.paint.shader = shader
            val matrix = Matrix()

            ValueAnimator.ofFloat(-textWidth, textWidth * 2f).apply {
                duration = 3600L
                repeatCount = ValueAnimator.INFINITE
                interpolator = LinearInterpolator()
                addUpdateListener { anim ->
                    val tx = anim.animatedValue as Float
                    matrix.setTranslate(tx, 0f)
                    shader.setLocalMatrix(matrix)
                    studioText.invalidate()
                }
                start()
            }

            // 2. Wrap/layer subtle twinkling cosmic stars behind the bottom studio banner
            val parent = studioText.parent as? ViewGroup ?: return@post
            if (parent.findViewWithTag<View>(TAG_COSMIC) != null) return@post

            val starView = CosmicStarFieldView(activity).apply {
                tag = TAG_COSMIC
                isClickable = false
                isFocusable = false
                layoutParams = FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    120,
                    Gravity.BOTTOM
                )
            }

            if (parent is FrameLayout) {
                parent.addView(starView, 0)
            } else {
                // Fallback: float non-blocking cosmic stars at the bottom of content root
                root.addView(starView)
            }
        }
    }

    private fun findTextView(view: View, match: (String) -> Boolean): TextView? {
        if (view is TextView && match(view.text.toString())) return view
        if (view is ViewGroup) {
            for (i in view.childCount - 1 downTo 0) {
                val found = findTextView(view.getChildAt(i), match)
                if (found != null) return found
            }
        }
        return null
    }

    private class CosmicStarFieldView(context: android.content.Context) : View(context) {
        private data class Star(
            var x: Float,
            var y: Float,
            val radius: Float,
            val phase: Float,
            val speed: Float,
            val color: Int
        )

        private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        private val stars = ArrayList<Star>()
        private var time = 0f

        init {
            val colors = intArrayOf(
                0xFFFFFFFF.toInt(),
                0xFF7DD3FC.toInt(),
                0xFFA5B4FC.toInt(),
                0xFF38BDF8.toInt()
            )
            repeat(28) {
                stars.add(
                    Star(
                        x = Random.nextFloat(),
                        y = Random.nextFloat(),
                        radius = 1.6f + Random.nextFloat() * 3.0f,
                        phase = Random.nextFloat() * 6.28f,
                        speed = 0.04f + Random.nextFloat() * 0.06f,
                        color = colors[Random.nextInt(colors.size)]
                    )
                )
            }
            ValueAnimator.ofFloat(0f, 1f).apply {
                duration = 2000L
                repeatCount = ValueAnimator.INFINITE
                addUpdateListener {
                    time += 0.08f
                    invalidate()
                }
                start()
            }
        }

        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            val w = width.toFloat()
            val h = height.toFloat()
            for (s in stars) {
                val twinkle = 0.25f + 0.75f * ((sin(time * s.speed * 18f + s.phase) + 1f) / 2f)
                paint.color = s.color
                paint.alpha = (twinkle * 210).toInt().coerceIn(0, 255)
                val cx = s.x * w
                val cy = s.y * h
                canvas.drawCircle(cx, cy, s.radius, paint)
                if (s.radius > 3.2f) {
                    // Subtle cosmic cross-flare on brighter stars
                    paint.alpha = (twinkle * 120).toInt()
                    val flare = s.radius * 2.6f
                    canvas.drawLine(cx - flare, cy, cx + flare, cy, paint)
                    canvas.drawLine(cx, cy - flare, cx, cy + flare, paint)
                }
            }
        }
    }
}
