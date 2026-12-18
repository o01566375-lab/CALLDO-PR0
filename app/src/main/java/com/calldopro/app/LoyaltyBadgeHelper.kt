package com.calldopro.app

import android.app.Activity
import android.app.Dialog
import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.GradientDrawable
import android.os.SystemClock
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast

object LoyaltyBadgeHelper {

    private const val PREFS_NAME = "rem_loyalty_prefs"
    private const val KEY_TOTAL_MS = "total_active_ms"
    private const val KEY_BADGE_UNLOCKED = "badge_2h_unlocked"
    private const val KEY_DEV_UNLOCKED = "badge_dev_unlocked"
    private const val TWO_HOURS_MS = 2L * 60L * 60L * 1000L

    // Secret passcode only you know — change this string anytime
    private const val DEV_PASSCODE = "HARUKI13"
    private const val TAG_HEADER_BADGES = "rem_header_badges_tag"

    private var sessionStartElapsed = 0L

    fun onResume(activity: Activity) {
        sessionStartElapsed = SystemClock.elapsedRealtime()
        checkAndShowUnlock(activity)
        attachHeaderBadges(activity)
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

    fun isDevUnlocked(context: Context): Boolean {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_DEV_UNLOCKED, false)
    }

    fun checkAndShowUnlock(context: Context) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (prefs.getBoolean(KEY_BADGE_UNLOCKED, false)) return

        val totalMs = prefs.getLong(KEY_TOTAL_MS, 0L)
        if (totalMs >= TWO_HOURS_MS) {
            prefs.edit().putBoolean(KEY_BADGE_UNLOCKED, true).apply()
            showUnlockDialog(
                context,
                tag = "✦ HIDDEN BADGE UNLOCKED",
                symbol = "★",
                title = "13TH STAR LOYALIST",
                message = "You've spent over 2 hours inside Rem.\nYour badge is now live beside REM in the header.",
                accentColor = 0xFF7DD3FC.toInt()
            )
            if (context is Activity) attachHeaderBadges(context)
        }
    }

    fun promptDevUnlock(context: Context) {
        val dialog = Dialog(context).apply {
            window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
        }

        val root = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setBackgroundResource(R.drawable.bg_rem_sheet_dark)
            setPadding(44, 42, 44, 38)
        }

        root.addView(TextView(context).apply {
            text = "✦ RESTRICTED ACCESS"
            textSize = 11f
            setTextColor(0xFFF59E0B.toInt())
            letterSpacing = 0.16f
        })

        root.addView(TextView(context).apply {
            text = "Studio Dev Verification"
            textSize = 18f
            setTextColor(0xFFF8FAFC.toInt())
            setTypeface(typeface, Typeface.BOLD)
            setPadding(0, 8, 0, 18)
        })

        val input = EditText(context).apply {
            hint = "Enter dev key"
            setHintTextColor(0xFF64748B.toInt())
            setTextColor(0xFFF8FAFC.toInt())
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
            gravity = Gravity.CENTER
            setBackgroundResource(R.drawable.bg_rem_card_dark)
            setPadding(24, 24, 24, 24)
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = 20 }
        }
        root.addView(input)

        val btnVerify = TextView(context).apply {
            text = "UNLOCK DEV BADGE"
            textSize = 13f
            setTextColor(0xFFFDE68A.toInt())
            gravity = Gravity.CENTER
            setBackgroundResource(R.drawable.bg_rem_button_frost)
            setPadding(24, 26, 24, 26)
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
            setOnClickListener {
                if (input.text.toString().trim() == DEV_PASSCODE) {
                    context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                        .edit()
                        .putBoolean(KEY_DEV_UNLOCKED, true)
                        .putBoolean(KEY_BADGE_UNLOCKED, true)
                        .apply()
                    dialog.dismiss()
                    showUnlockDialog(
                        context,
                        tag = "✦ FOUNDER VERIFIED",
                        symbol = "❖",
                        title = "DEV • HARUKI",
                        message = "Welcome back, boss.\nYour exclusive DEV badge & Star Loyalist badge are now active in the header.",
                        accentColor = 0xFFFBBF24.toInt()
                    )
                    if (context is Activity) attachHeaderBadges(context)
                } else {
                    Toast.makeText(context, "Invalid dev key", Toast.LENGTH_SHORT).show()
                }
            }
        }
        root.addView(btnVerify)

        dialog.setContentView(root)
        dialog.window?.setLayout(
            (context.resources.displayMetrics.widthPixels * 0.86f).toInt(),
            ViewGroup.LayoutParams.WRAP_CONTENT
        )
        dialog.show()
    }

    fun attachHeaderBadges(activity: Activity) {
        val showLoyalist = isUnlocked(activity)
        val showDev = isDevUnlocked(activity)
        if (!showLoyalist && !showDev) return

        val root = activity.findViewById<ViewGroup>(android.R.id.content) ?: return
        root.post {
            val remTitle = findTextView(root) { it.trim().equals("REM", ignoreCase = true) } ?: return@post
            val parent = remTitle.parent as? ViewGroup ?: return@post

            // Remove old badge container if refreshing
            parent.findViewWithTag<View>(TAG_HEADER_BADGES)?.let { parent.removeView(it) }

            val badgeRow = LinearLayout(activity).apply {
                tag = TAG_HEADER_BADGES
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(16, 4, 0, 0)
            }

            if (showDev) {
                badgeRow.addView(makeHeaderPill(activity, "❖ DEV", 0xFFFBBF24.toInt(), 0xFF1F1605.toInt(), 0x99F59E0B.toInt()))
            }

            if (showLoyalist) {
                badgeRow.addView(makeHeaderPill(activity, "★ 13TH", 0xFF7DD3FC.toInt(), 0xFF071626.toInt(), 0x9938BDF8.toInt()).apply {
                    layoutParams = LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.WRAP_CONTENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                    ).apply { leftMargin = if (showDev) 8 else 0 }
                })
            }

            if (parent is LinearLayout) {
                val index = parent.indexOfChild(remTitle)
                parent.addView(badgeRow, (index + 1).coerceAtMost(parent.childCount))
            } else {
                parent.addView(badgeRow)
            }
        }
    }

    private fun makeHeaderPill(
        context: Context,
        label: String,
        textColor: Int,
        fillColor: Int,
        strokeColor: Int
    ): TextView {
        return TextView(context).apply {
            text = label
            textSize = 9.5f
            setTextColor(textColor)
            setTypeface(typeface, Typeface.BOLD)
            letterSpacing = 0.08f
            setPadding(14, 5, 14, 5)
            background = GradientDrawable().apply {
                setColor(fillColor)
                setStroke(2, strokeColor)
                cornerRadius = 30f
            }
        }
    }

    private fun findTextView(view: View, match: (String) -> Boolean): TextView? {
        if (view is TextView && match(view.text.toString())) return view
        if (view is ViewGroup) {
            for (i in 0 until view.childCount) {
                val found = findTextView(view.getChildAt(i), match)
                if (found != null) return found
            }
        }
        return null
    }

    private fun showUnlockDialog(
        context: Context,
        tag: String,
        symbol: String,
        title: String,
        message: String,
        accentColor: Int
    ) {
        val dialog = Dialog(context).apply {
            window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
        }

        val root = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setBackgroundResource(R.drawable.bg_rem_sheet_dark)
            setPadding(48, 46, 48, 42)
        }

        root.addView(TextView(context).apply {
            text = tag
            textSize = 11f
            setTextColor(accentColor)
            letterSpacing = 0.16f
            gravity = Gravity.CENTER
        })

        root.addView(TextView(context).apply {
            text = symbol
            textSize = 42f
            setTextColor(accentColor)
            gravity = Gravity.CENTER
            setPadding(0, 16, 0, 8)
        })

        root.addView(TextView(context).apply {
            text = title
            textSize = 20f
            setTextColor(0xFFF8FAFC.toInt())
            setTypeface(typeface, Typeface.BOLD)
            gravity = Gravity.CENTER
            setPadding(0, 4, 0, 12)
        })

        root.addView(TextView(context).apply {
            text = message
            textSize = 13f
            setTextColor(0xFFCBD5E1.toInt())
            gravity = Gravity.CENTER
            setLineSpacing(4f, 1.2f)
            setPadding(0, 0, 0, 24)
        })

        root.addView(TextView(context).apply {
            text = "CLAIM"
            textSize = 13f
            setTextColor(0xFFF1F5F9.toInt())
            gravity = Gravity.CENTER
            setBackgroundResource(R.drawable.bg_rem_button_frost)
            setPadding(28, 26, 28, 26)
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
            setOnClickListener { dialog.dismiss() }
        })

        dialog.setContentView(root)
        dialog.window?.setLayout(
            (context.resources.displayMetrics.widthPixels * 0.88f).toInt(),
            ViewGroup.LayoutParams.WRAP_CONTENT
        )
        dialog.show()
    }
}
