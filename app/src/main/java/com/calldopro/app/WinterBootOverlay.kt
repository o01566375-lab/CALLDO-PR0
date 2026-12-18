package com.calldopro.app

import android.animation.ObjectAnimator
import android.animation.ValueAnimator
import android.app.Activity
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.animation.AccelerateDecelerateInterpolator
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView

object WinterBootOverlay {

    fun show(activity: Activity) {
        val root = activity.findViewById<ViewGroup>(android.R.id.content) ?: return

        val overlay = FrameLayout(activity).apply {
            setBackgroundColor(Color.parseColor("#04060A"))
            isClickable = true
            isFocusable = true
            elevation = 100f
            layoutParams = FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        }

        val center = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            layoutParams = FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                Gravity.CENTER
            )
        }

        val title = TextView(activity).apply {
            text = "R E M"
            textSize = 36f
            setTextColor(0xFFF8FAFC.toInt())
            typeface = Typeface.create("sans-serif-light", Typeface.BOLD)
            letterSpacing = 0.35f
            gravity = Gravity.CENTER
            alpha = 0f
        }

        val badge = TextView(activity).apply {
            text = "WINTER EDITION // v1.6"
            textSize = 11f
            setTextColor(0xFF38BDF8.toInt())
            letterSpacing = 0.2f
            gravity = Gravity.CENTER
            setPadding(0, 10, 0, 28)
            alpha = 0f
        }

        val barTrack = FrameLayout(activity).apply {
            background = GradientDrawable().apply {
                setColor(0xFF1E293B.toInt())
                cornerRadius = 20f
            }
            layoutParams = LinearLayout.LayoutParams(360, 6)
        }

        val barFill = View(activity).apply {
            background = GradientDrawable(
                GradientDrawable.Orientation.LEFT_RIGHT,
                intArrayOf(0xFF0EA5E9.toInt(), 0xFF7DD3FC.toInt(), 0xFFE0F2FE.toInt())
            ).apply {
                cornerRadius = 20f
            }
            layoutParams = FrameLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT)
        }
        barTrack.addView(barFill)

        val studio = TextView(activity).apply {
            text = "THE 13TH STAR LAB STUDIO"
            textSize = 10f
            setTextColor(0xFF64748B.toInt())
            letterSpacing = 0.22f
            gravity = Gravity.CENTER
            setPadding(0, 32, 0, 0)
            alpha = 0f
        }

        center.addView(title)
        center.addView(badge)
        center.addView(barTrack)
        center.addView(studio)
        overlay.addView(center)
        root.addView(overlay)

        // Animate title, badge, studio & glowing progress bar
        title.animate().alpha(1f).translationYBy(-10f).setDuration(450).start()
        badge.animate().alpha(1f).setStartDelay(150).setDuration(450).start()
        studio.animate().alpha(0.9f).setStartDelay(300).setDuration(450).start()

        ValueAnimator.ofInt(0, 360).apply {
            duration = 1250L
            interpolator = AccelerateDecelerateInterpolator()
            addUpdateListener { anim ->
                barFill.layoutParams = barFill.layoutParams.apply {
                    width = anim.animatedValue as Int
                }
                barFill.requestLayout()
            }
            start()
        }

        ObjectAnimator.ofFloat(badge, View.ALPHA, 0.6f, 1.0f).apply {
            duration = 600L
            repeatCount = 2
            repeatMode = ValueAnimator.REVERSE
            start()
        }

        Handler(Looper.getMainLooper()).postDelayed({
            overlay.animate()
                .alpha(0f)
                .setDuration(380L)
                .withEndAction {
                    root.removeView(overlay)
                }
                .start()
        }, 1450L)
    }
}
