package com.calldopro.app

import android.app.Dialog
import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.ColorDrawable
import android.os.SystemClock
import android.view.Gravity
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView

object LoyaltyBadgeHelper {

    private const val PREFS_NAME = "rem_loyalty_prefs"
    private const val KEY_TOTAL_MS = "total_active_ms"
    private const val KEY_BADGE_UNLOCKED = "badge_2h_unlocked"
    private const val TWO_HOURS_MS = 2L * 60L * 60L * 1000L

    private var sessionStartElapsed = 0L

    fun onResume(context: Context) {
        sessionStartElapsed = SystemClock.elapsedRealtime()
        checkAndShowUnlock(context)
    }

    fun onPause(context: Context) {
        if (sessionStartElapsed == 0L) return
        val elapsed = (SystemClock.elapsedRealtime() - sessionStartElapsed).coerceAtLeast(0L)
        sessionStartElapsed = 0L

        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val totalMs = prefs.getLong(KEY_TOTAL_MS, 0L) + elapsed
        prefs.edit().putLong(KEY_TOTAL_MS, totalMs).apply()
    }

    fun isUnlocked(context: Context): Boolean {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_BADGE_UNLOCKED, false)
    }

    fun getTotalMinutes(context: Context): Long {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val saved = prefs.getLong(KEY_TOTAL_MS, 0L)
        val current = if (sessionStartElapsed > 0L) {
            (SystemClock.elapsedRealtime() - sessionStartElapsed).coerceAtLeast(0L)
        } else 0L
        return (saved + current) / 60_000L
    }

    fun checkAndShowUnlock(context: Context) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (prefs.getBoolean(KEY_BADGE_UNLOCKED, false)) return

        val totalMs = prefs.getLong(KEY_TOTAL_MS, 0L)
        if (totalMs >= TWO_HOURS_MS) {
            prefs.edit().putBoolean(KEY_BADGE_UNLOCKED, true).apply()
            showUnlockDialog(context)
        }
    }

    fun forceUnlock(context: Context) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putBoolean(KEY_BADGE_UNLOCKED, true).apply()
        showUnlockDialog(context)
    }

    private fun showUnlockDialog(context: Context) {
        val dialog = Dialog(context).apply {
            window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
        }

        val root = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setBackgroundResource(R.drawable.bg_rem_sheet_dark)
            setPadding(48, 48, 48, 44)
        }

        root.addView(TextView(context).apply {
            text = "✦ HIDDEN BADGE UNLOCKED"
            textSize = 11f
            setTextColor(0xFF38BDF8.toInt())
            letterSpacing = 0.16f
            gravity = Gravity.CENTER
        })

        root.addView(TextView(context).apply {
            text = "★"
            textSize = 44f
            setTextColor(0xFF7DD3FC.toInt())
            gravity = Gravity.CENTER
            setPadding(0, 18, 0, 8)
        })

        root.addView(TextView(context).apply {
            text = "13TH STAR LOYALIST"
            textSize = 20f
            setTextColor(0xFFF8FAFC.toInt())
            setTypeface(typeface, Typeface.BOLD)
            gravity = Gravity.CENTER
            setPadding(0, 4, 0, 12)
        })

        root.addView(TextView(context).apply {
            text = "You've spent over 2 hours inside Rem.\nThanks for sticking with The 13th Star Lab Studio."
            textSize = 13f
            setTextColor(0xFFCBD5E1.toInt())
            gravity = Gravity.CENTER
            setLineSpacing(4f, 1.2f)
            setPadding(0, 0, 0, 26)
        })

        val btnClaim = TextView(context).apply {
            text = "CLAIM BADGE"
            textSize = 13f
            setTextColor(0xFFF1F5F9.toInt())
            gravity = Gravity.CENTER
            setBackgroundResource(R.drawable.bg_rem_button_frost)
            setPadding(28, 28, 28, 28)
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
            setOnClickListener { dialog.dismiss() }
        }
        root.addView(btnClaim)

        dialog.setContentView(root)
        dialog.window?.setLayout(
            (context.resources.displayMetrics.widthPixels * 0.88f).toInt(),
            ViewGroup.LayoutParams.WRAP_CONTENT
        )
        dialog.show()
    }
}
