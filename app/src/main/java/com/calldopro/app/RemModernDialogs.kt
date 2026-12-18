package com.calldopro.app

import android.app.Dialog
import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.ColorDrawable
import android.provider.Settings
import android.view.Gravity
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

object RemModernDialogs {

    fun showPatchNotes(context: Context) {
        val dialog = Dialog(context).apply {
            window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
        }

        val root = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundResource(R.drawable.bg_rem_sheet_dark)
            setPadding(44, 40, 44, 36)
        }

        root.addView(TextView(context).apply {
            text = "✦ CHANGELOG"
            textSize = 11f
            setTextColor(0xFF38BDF8.toInt())
            letterSpacing = 0.16f
        })

        root.addView(TextView(context).apply {
            text = "Rem Patch Notes"
            textSize = 20f
            setTextColor(0xFFF8FAFC.toInt())
            setTypeface(typeface, Typeface.BOLD)
            setPadding(0, 6, 0, 20)
        })

        val scroll = ScrollView(context).apply {
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                (context.resources.displayMetrics.heightPixels * 0.58f).toInt()
            )
        }

        val list = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }

        val entries = listOf(
            "REM v1.6 — WINTER EDITION (CURRENT)" to listOf(
                "• Live falling snowfall overlay (WinterSnowView) with Settings toggle",
                "• Pitch-black modern UI with cyan edge-glow borders for Settings & Patch Notes",
                "• Updated header badge to WINTER EDITION // v1.6",
                "• Added animated glow for The 13th Star Lab Studio branding",
                "• Added Caller Name font customizer & daily auto-repeat helper"
            ),
            "REM v1.5 — SLATE EDGE-GLOW & DEPTH EDITION" to listOf(
                "• Unified Slate monochrome theme over distressed film canvas",
                "• Animated Slate edge-glow & 3D tactile press depth on buttons",
                "• Fixed past-time scheduling glitch with smart next-day rollover",
                "• Added GitHub Releases in-app auto-updater & manual update check"
            ),
            "REM v1.4 — MULTI-REMINDER & SLIDER UPDATE" to listOf(
                "• Multiple reminder queue with one-tap cancel",
                "• Vertical call slide receiver & 6-button dialer screen",
                "• \"Rem is Chasing\" boot animation & AlarmClock awake-screen fix"
            ),
            "REM v1.3 — AUDIO & RADAR POLISH" to listOf(
                "• Custom incoming call ringtone selector in Settings"
            ),
            "REM v1.2 — DARK SKETCHBOOK EDITION" to listOf(
                "• MP3/M4A audio import, custom caller wallpaper & Patch Notes reader"
            ),
            "REM v1.1 — REBRAND & LOCK SCREEN FIX" to listOf(
                "• Renamed app to Rem with custom character icon & lock screen wake-up"
            ),
            "REM v1.0 — INITIAL LAUNCH" to listOf(
                "• Custom caller ID, live voice recording & daily repeat alarms"
            )
        )

        entries.forEachIndexed { idx, (title, bullets) ->
            val card = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                setBackgroundResource(R.drawable.bg_rem_card_dark)
                setPadding(30, 22, 30, 22)
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply { bottomMargin = 16 }
            }
            card.addView(TextView(context).apply {
                text = title
                textSize = 13f
                setTextColor(if (idx == 0) 0xFF38BDF8.toInt() else 0xFFCBD5E1.toInt())
                setTypeface(typeface, Typeface.BOLD)
                setPadding(0, 0, 0, 8)
            })
            bullets.forEach { b ->
                card.addView(TextView(context).apply {
                    text = b
                    textSize = 12.5f
                    setTextColor(0xFFE2E8F0.toInt())
                    setPadding(0, 3, 0, 3)
                })
            }
            list.addView(card)
        }

        scroll.addView(list)
        root.addView(scroll)

        root.addView(makeFrostButton(context, "CLOSE") { dialog.dismiss() }.apply {
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = 20 }
        })

        dialog.setContentView(root)
        dialog.window?.setLayout(
            (context.resources.displayMetrics.widthPixels * 0.92f).toInt(),
            ViewGroup.LayoutParams.WRAP_CONTENT
        )
        dialog.show()
    }

    fun showModernSettings(
        context: Context,
        snowView: WinterSnowView?,
        onCheckUpdate: () -> Unit,
        onOpenOverlaySettings: () -> Unit
    ) {
        val dialog = Dialog(context).apply {
            window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
        }
        val winterPrefs = context.getSharedPreferences("rem_winter_prefs", Context.MODE_PRIVATE)

        val root = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundResource(R.drawable.bg_rem_sheet_dark)
            setPadding(44, 40, 44, 36)
        }

        root.addView(TextView(context).apply {
            text = "✦ CONTROL CENTER"
            textSize = 11f
            setTextColor(0xFF38BDF8.toInt())
            letterSpacing = 0.16f
        })

        var devTaps = 0
        root.addView(TextView(context).apply {
            text = "Settings • v1.6 Winter"
            textSize = 19f
            setTextColor(0xFFF8FAFC.toInt())
            setTypeface(typeface, Typeface.BOLD)
            setPadding(0, 6, 0, 20)
            setOnClickListener {
                if (!LoyaltyBadgeHelper.isUnlocked(context)) {
                    devTaps++
                    if (devTaps >= 7) {
                        devTaps = 0
                        LoyaltyBadgeHelper.forceUnlock(context)
                    }
                }
            }
        })

        val snowInit = winterPrefs.getBoolean("winter_snow_enabled", true)
        lateinit var btnSnow: TextView
        btnSnow = makeFrostButton(context, if (snowInit) "❄  WINTER SNOWFALL: ON" else "❄  WINTER SNOWFALL: OFF") {
            val next = !winterPrefs.getBoolean("winter_snow_enabled", true)
            winterPrefs.edit().putBoolean("winter_snow_enabled", next).apply()
            snowView?.snowEnabled = next
            btnSnow.text = if (next) "❄  WINTER SNOWFALL: ON" else "❄  WINTER SNOWFALL: OFF"
        }
        if (LoyaltyBadgeHelper.isUnlocked(context)) {
            root.addView(TextView(context).apply {
                text = "★ 13TH STAR LOYALIST  •  UNLOCKED"
                textSize = 12f
                setTextColor(0xFF7DD3FC.toInt())
                gravity = Gravity.CENTER
                setBackgroundResource(R.drawable.bg_rem_card_dark)
                setPadding(24, 22, 24, 22)
            }.withMarginBottom(12))
        }
        root.addView(btnSnow.withMarginBottom(12))

        val overlayOk = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.M) {
            Settings.canDrawOverlays(context)
        } else true
        root.addView(makeFrostButton(context, if (overlayOk) "🛡  DISPLAY OVER APPS: ON" else "⚠  ALLOW DISPLAY OVER APPS") {
            onOpenOverlaySettings()
        }.withMarginBottom(12))

        root.addView(makeFrostButton(context, "📋  PATCH NOTES (v1.6)") {
            showPatchNotes(context)
        }.withMarginBottom(12))

        root.addView(makeFrostButton(context, "🔄  CHECK FOR APP UPDATES") {
            dialog.dismiss()
            onCheckUpdate()
        }.withMarginBottom(18))

        root.addView(makeFrostButton(context, "DONE") { dialog.dismiss() })

        dialog.setContentView(root)
        dialog.window?.setLayout(
            (context.resources.displayMetrics.widthPixels * 0.90f).toInt(),
            ViewGroup.LayoutParams.WRAP_CONTENT
        )
        dialog.show()
    }

    private fun makeFrostButton(context: Context, label: String, onClick: () -> Unit): TextView {
        return TextView(context).apply {
            text = label
            textSize = 13f
            setTextColor(0xFFF1F5F9.toInt())
            gravity = Gravity.CENTER
            setBackgroundResource(R.drawable.bg_rem_button_frost)
            setPadding(24, 28, 24, 28)
            setOnClickListener { onClick() }
        }
    }

    private fun TextView.withMarginBottom(px: Int): TextView {
        layoutParams = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply { bottomMargin = px }
        return this
    }
}
