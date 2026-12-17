package com.calldopro.app

import android.app.Dialog
import android.content.Context
import android.graphics.Color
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
            setPadding(48, 44, 48, 40)
        }

        root.addView(TextView(context).apply {
            text = "✦ PATCH NOTES"
            textSize = 11f
            setTextColor(0xFF38BDF8.toInt())
            letterSpacing = 0.14f
        })

        root.addView(TextView(context).apply {
            text = "Rem v1.6 — Winter Edition"
            textSize = 20f
            setTextColor(0xFFF8FAFC.toInt())
            setTypeface(typeface, android.graphics.Typeface.BOLD)
            setPadding(0, 6, 0, 24)
        })

        val scroll = ScrollView(context).apply {
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                0,
                1f
            )
        }

        val notesContainer = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
        }

        val entries = listOf(
            "v1.6 — Winter Edition (Current)" to listOf(
                "❄ Added live falling snowfall overlay (WinterSnowView) with Settings toggle.",
                "✨ Added animated shimmer & breathing glow to The 13th Star Lab Studio section.",
                "🔁 Fixed daily auto-repeat rescheduling via AutoRepeatHelper.",
                "🔤 Added Caller Name font customizer (Default, Bold, Serif, Monospace, Cursive).",
                "🛡 Added Display Over Other Apps permission check & Settings prompt.",
                "🎨 Redesigned Settings & Patch Notes with dark Slate & Frost-Cyan theme."
            ),
            "v1.5.1 — Earlier" to listOf(
                "🔄 Added GitHub Releases in-app auto-updater & manual update check.",
                "⏰ Added Android 12+ exact alarm crash protection."
            )
        )

        entries.forEach { (versionTitle, bullets) ->
            val card = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                setBackgroundResource(R.drawable.bg_rem_card_dark)
                setPadding(32, 26, 32, 26)
                val lp = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                )
                lp.bottomMargin = 20
                layoutParams = lp
            }
            card.addView(TextView(context).apply {
                text = versionTitle
                textSize = 14f
                setTextColor(0xFF7DD3FC.toInt())
                setTypeface(typeface, android.graphics.Typeface.BOLD)
                setPadding(0, 0, 0, 10)
            })
            bullets.forEach { line ->
                card.addView(TextView(context).apply {
                    text = line
                    textSize = 13f
                    setTextColor(0xFFE2E8F0.toInt())
                    setLineSpacing(4f, 1.15f)
                    setPadding(0, 4, 0, 4)
                })
            }
            notesContainer.addView(card)
        }

        scroll.addView(notesContainer)
        root.addView(scroll)

        root.addView(makeFrostButton(context, "CLOSE") { dialog.dismiss() }.apply {
            val lp = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
            lp.topMargin = 22
            layoutParams = lp
        })

        dialog.setContentView(root)
        dialog.window?.setLayout(
            (context.resources.displayMetrics.widthPixels * 0.92f).toInt(),
            ViewGroup.LayoutParams.WRAP_CONTENT
        )
        dialog.show()
    }

    fun showFontPicker(context: Context, onSelected: (String) -> Unit) {
        val dialog = Dialog(context).apply {
            window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
        }

        val root = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundResource(R.drawable.bg_rem_sheet_dark)
            setPadding(48, 44, 48, 40)
        }

        root.addView(TextView(context).apply {
            text = "CALLER NAME FONT"
            textSize = 11f
            setTextColor(0xFF38BDF8.toInt())
            letterSpacing = 0.14f
        })

        val previewText = TextView(context).apply {
            text = "Haruki Calling..."
            textSize = 24f
            setTextColor(0xFFF8FAFC.toInt())
            gravity = Gravity.CENTER
            setBackgroundResource(R.drawable.bg_rem_card_dark)
            setPadding(24, 34, 24, 34)
            typeface = CallerFontHelper.getTypeface(CallerFontHelper.getSavedFontKey(context))
            val lp = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
            lp.topMargin = 16
            lp.bottomMargin = 20
            layoutParams = lp
        }
        root.addView(previewText)

        CallerFontHelper.FONT_KEYS.forEachIndexed { idx, key ->
            val label = CallerFontHelper.FONT_NAMES[idx]
            val btn = makeFrostButton(context, label) {
                CallerFontHelper.saveFontKey(context, key)
                previewText.typeface = CallerFontHelper.getTypeface(key)
                onSelected(key)
            }.apply {
                typeface = CallerFontHelper.getTypeface(key)
                val lp = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                )
                lp.bottomMargin = 12
                layoutParams = lp
            }
            root.addView(btn)
        }

        root.addView(makeFrostButton(context, "DONE") { dialog.dismiss() }.apply {
            val lp = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
            lp.topMargin = 10
            layoutParams = lp
        })

        dialog.setContentView(root)
        dialog.window?.setLayout(
            (context.resources.displayMetrics.widthPixels * 0.90f).toInt(),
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
            setPadding(48, 44, 48, 40)
        }

        root.addView(TextView(context).apply {
            text = "✦ REM SETTINGS"
            textSize = 11f
            setTextColor(0xFF38BDF8.toInt())
            letterSpacing = 0.14f
        })

        root.addView(TextView(context).apply {
            text = "Control Center • v1.6"
            textSize = 19f
            setTextColor(0xFFF8FAFC.toInt())
            setTypeface(typeface, android.graphics.Typeface.BOLD)
            setPadding(0, 6, 0, 22)
        })

        // Snowfall Toggle
        val snowEnabledInit = winterPrefs.getBoolean("winter_snow_enabled", true)
        lateinit var btnSnow: TextView
        btnSnow = makeFrostButton(context, if (snowEnabledInit) "❄ Winter Snowfall: ON" else "❄ Winter Snowfall: OFF") {
            val next = !winterPrefs.getBoolean("winter_snow_enabled", true)
            winterPrefs.edit().putBoolean("winter_snow_enabled", next).apply()
            snowView?.snowEnabled = next
            btnSnow.text = if (next) "❄ Winter Snowfall: ON" else "❄ Winter Snowfall: OFF"
        }
        root.addView(btnSnow.withBottomMargin(14))

        // Caller Name Font Picker
        root.addView(makeFrostButton(context, "🔤 Customize Caller Name Font") {
            showFontPicker(context) {}
        }.withBottomMargin(14))

        // Display Over Other Apps Status
        val overlayOk = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.M) {
            Settings.canDrawOverlays(context)
        } else true
        root.addView(makeFrostButton(context, if (overlayOk) "🛡 Display Over Apps: ENABLED" else "⚠ Display Over Apps: TAP TO ALLOW") {
            onOpenOverlaySettings()
        }.withBottomMargin(14))

        // Patch Notes
        root.addView(makeFrostButton(context, "📋 View Patch Notes (v1.6)") {
            showPatchNotes(context)
        }.withBottomMargin(14))

        // Check Updates
        root.addView(makeFrostButton(context, "🔄 Check for App Updates") {
            dialog.dismiss()
            onCheckUpdate()
        }.withBottomMargin(18))

        root.addView(makeFrostButton(context, "CLOSE") { dialog.dismiss() })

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
            textSize = 14f
            setTextColor(0xFFF1F5F9.toInt())
            gravity = Gravity.CENTER
            setBackgroundResource(R.drawable.bg_rem_button_frost)
            setPadding(28, 30, 28, 30)
            setOnClickListener { onClick() }
        }
    }

    private fun TextView.withBottomMargin(px: Int): TextView {
        layoutParams = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply { bottomMargin = px }
        return this
    }
}
