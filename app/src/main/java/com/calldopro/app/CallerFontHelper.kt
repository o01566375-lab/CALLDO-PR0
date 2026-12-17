package com.calldopro.app

import android.content.Context
import android.graphics.Typeface
import android.widget.TextView

object CallerFontHelper {

    private const val PREFS_NAME = "rem_prefs"
    private const val KEY_FONT_STYLE = "caller_font_style"

    val FONT_NAMES = arrayOf(
        "Default Modern",
        "Bold Impact",
        "Classic Serif",
        "Cyber Monospace",
        "Script Cursive"
    )

    val FONT_KEYS = arrayOf(
        "default",
        "bold",
        "serif",
        "mono",
        "cursive"
    )

    fun saveFontKey(context: Context, key: String) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_FONT_STYLE, key)
            .apply()
    }

    fun getSavedFontKey(context: Context): String {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_FONT_STYLE, "default") ?: "default"
    }

    fun getTypeface(key: String): Typeface {
        return when (key) {
            "bold" -> Typeface.create("sans-serif", Typeface.BOLD)
            "serif" -> Typeface.SERIF
            "mono" -> Typeface.MONOSPACE
            "cursive" -> Typeface.create("cursive", Typeface.NORMAL)
            else -> Typeface.create("sans-serif-medium", Typeface.NORMAL)
        }
    }

    fun applyToCallerName(context: Context, textView: TextView) {
        textView.typeface = getTypeface(getSavedFontKey(context))
    }
}
