package com.calldopro.app

import android.Manifest
import android.animation.ObjectAnimator
import android.animation.ValueAnimator
import android.app.AlarmManager
import android.app.DatePickerDialog
import android.app.PendingIntent
import android.app.TimePickerDialog
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.OpenableColumns
import android.provider.Settings
import android.view.View
import android.view.animation.AccelerateDecelerateInterpolator
import android.view.animation.DecelerateInterpolator
import android.view.animation.LinearInterpolator
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.google.android.material.switchmaterial.SwitchMaterial
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class MainActivity : AppCompatActivity() {

    private var mediaRecorder: MediaRecorder? = null
    private var previewPlayer: MediaPlayer? = null
    private var isRecording = false
    private var audioFilePath: String = ""
    private val selectedCalendar: Calendar = Calendar.getInstance()
    private var isDatePickedManually = false
    private var isDateTimeSelected = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        // Apply distressed dark film texture
        findViewById<View>(R.id.rootMainLayout).background =
            DistressedTextureHelper.getGrungeBackground(resources)

        val prefs = getSharedPreferences("rem_prefs", MODE_PRIVATE)
        audioFilePath = prefs.getString("last_audio_path", "") ?: ""

        // "Rem is Chasing" Boot Animation
        val layoutBootLoader = findViewById<View>(R.id.layoutBootLoader)
        val ivChasingRem = findViewById<View>(R.id.ivChasingRem)
        val ivChaseStar = findViewById<View>(R.id.ivChaseStar)

        val hopAnim = ObjectAnimator.ofFloat(ivChasingRem, View.TRANSLATION_Y, 0f, -14f).apply {
            duration = 170L
            repeatCount = ValueAnimator.INFINITE
            repeatMode = ValueAnimator.REVERSE
            start()
        }
        val starBob = ObjectAnimator.ofFloat(ivChaseStar, View.TRANSLATION_X, 0f, 12f).apply {
            duration = 250L
            repeatCount = ValueAnimator.INFINITE
            repeatMode = ValueAnimator.REVERSE
            start()
        }
        ivChasingRem.animate()
            .translationX(185f)
            .setDuration(1000L)
            .setInterpolator(AccelerateDecelerateInterpolator())
            .withEndAction {
                hopAnim.cancel()
                starBob.cancel()
                layoutBootLoader.animate()
                    .alpha(0f)
                    .setDuration(220L)
                    .withEndAction {
                        layoutBootLoader.visibility = View.GONE
                        animateHomeCards()
                    }
                    .start()
            }
            .start()

        // Animate status star & attach traveling slate edge-glow to primary button
        ObjectAnimator.ofFloat(findViewById<View>(R.id.ivStatusStar), View.ROTATION, 0f, 360f).apply {
            duration = 9000L
            repeatCount = ValueAnimator.INFINITE
            interpolator = LinearInterpolator()
            start()
        }

        val btnScheduleCall = findViewById<Button>(R.id.btnScheduleCall)
        EdgeGlowHelper.attachSlateEdgeGlow(btnScheduleCall, 14f)

        requestNeededPermissions()

        val etCallerName = findViewById<EditText>(R.id.etCallerName)
        val etCallerNumber = findViewById<EditText>(R.id.etCallerNumber)
        val btnRecord = findViewById<Button>(R.id.btnRecord)
        val tvRecordStatus = findViewById<TextView>(R.id.tvRecordStatus)
        val btnPickDate = findViewById<Button>(R.id.btnPickDate)
        val btnPickTime = findViewById<Button>(R.id.btnPickTime)
        val tvSelectedDateTime = findViewById<TextView>(R.id.tvSelectedDateTime)
        val tvWallpaperStatus = findViewById<TextView>(R.id.tvWallpaperStatus)
        val ivHomeBgThumb = findViewById<ImageView>(R.id.ivHomeBgThumb)

        fun refreshMediaLabels() {
            val bgFile = File(filesDir, "caller_bg.jpg")
            if (bgFile.exists()) {
                val bgName = prefs.getString("last_bg_name", "Custom Wallpaper") ?: "Custom Wallpaper"
                tvWallpaperStatus.text = "BG: $bgName"
                ivHomeBgThumb.setImageURI(null)
                ivHomeBgThumb.setImageURI(Uri.fromFile(bgFile))
                ivHomeBgThumb.visibility = View.VISIBLE
            } else {
                tvWallpaperStatus.text = "BG: DISTRESSED SLATE CANVAS"
                ivHomeBgThumb.visibility = View.GONE
            }

            if (audioFilePath.isNotEmpty() && File(audioFilePath).exists()) {
                val audioName = prefs.getString("last_audio_name", File(audioFilePath).name) ?: "Selected Audio"
                tvRecordStatus.text = "AUDIO: $audioName"
            } else {
                tvRecordStatus.text = "AUDIO: NONE SELECTED"
            }
        }

        refreshMediaLabels()

        val pickAudioLauncher = registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
            if (uri != null) {
                val displayName = resolveFileName(uri)
                val dest = File(filesDir, "audio_${System.currentTimeMillis()}.m4a")
                contentResolver.openInputStream(uri)?.use { input ->
                    dest.outputStream().use { output -> input.copyTo(output) }
                }
                audioFilePath = dest.absolutePath
                prefs.edit()
                    .putString("last_audio_path", audioFilePath)
                    .putString("last_audio_name", displayName)
                    .apply()
                refreshMediaLabels()
                Toast.makeText(this, "Selected: $displayName", Toast.LENGTH_SHORT).show()
            }
        }

        val pickWallpaperLauncher = registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
            if (uri != null) {
                val displayName = resolveFileName(uri)
                val dest = File(filesDir, "caller_bg.jpg")
                contentResolver.openInputStream(uri)?.use { input ->
                    dest.outputStream().use { output -> input.copyTo(output) }
                }
                prefs.edit().putString("last_bg_name", displayName).apply()
                refreshMediaLabels()
                Toast.makeText(this, "Wallpaper set: $displayName", Toast.LENGTH_SHORT).show()
            }
        }

        val pickRingtoneLauncher = registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
            if (uri != null) {
                val displayName = resolveFileName(uri)
                val dest = File(filesDir, "custom_ringtone.m4a")
                contentResolver.openInputStream(uri)?.use { input ->
                    dest.outputStream().use { output -> input.copyTo(output) }
                }
                prefs.edit()
                    .putString("custom_ringtone_path", dest.absolutePath)
                    .putString("custom_ringtone_name", displayName)
                    .apply()
                Toast.makeText(this, "Ringtone saved: $displayName", Toast.LENGTH_SHORT).show()
            }
        }

        findViewById<View>(R.id.btnPickAudio).setOnClickListener { pickAudioLauncher.launch("audio/*") }
        findViewById<View>(R.id.btnPickWallpaper).setOnClickListener { pickWallpaperLauncher.launch("image/*") }

        // Settings & Media Preview Dialog
        findViewById<View>(R.id.btnSettings).setOnClickListener {
            stopPreviewPlayer()
            val scroll = ScrollView(this)
            val container = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(56, 32, 56, 24)
            }
            scroll.addView(container)

            val vibSwitch = SwitchMaterial(this).apply {
                text = "Vibrate on Incoming Call"
                textSize = 15f
                isChecked = prefs.getBoolean("vibrate_enabled", true)
                setOnCheckedChangeListener { _, isChecked ->
                    prefs.edit().putBoolean("vibrate_enabled", isChecked).apply()
                }
            }
            container.addView(vibSwitch)

            val bgFile = File(filesDir, "caller_bg.jpg")
            val bgTitle = TextView(this).apply {
                text = if (bgFile.exists()) {
                    "Wallpaper Preview (${prefs.getString("last_bg_name", "Custom Image")})"
                } else {
                    "Wallpaper Preview: Distressed Slate Canvas"
                }
                setTextColor(0xFFCBD5E1.toInt())
                textSize = 13f
                setPadding(0, 24, 0, 10)
            }
            container.addView(bgTitle)

            if (bgFile.exists()) {
                val bgPreviewImg = ImageView(this).apply {
                    layoutParams = LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        280
                    )
                    scaleType = ImageView.ScaleType.CENTER_CROP
                    setImageURI(Uri.fromFile(bgFile))
                }
                val btnClearBg = Button(this).apply {
                    text = "Remove Custom Wallpaper"
                    setOnClickListener {
                        bgFile.delete()
                        prefs.edit().remove("last_bg_name").apply()
                        bgPreviewImg.visibility = View.GONE
                        bgTitle.text = "Wallpaper Preview: Distressed Slate Canvas"
                        refreshMediaLabels()
                    }
                }
                container.addView(bgPreviewImg)
                container.addView(btnClearBg)
            }

            val hasAudio = audioFilePath.isNotEmpty() && File(audioFilePath).exists()
            val audioTitle = TextView(this).apply {
                text = if (hasAudio) {
                    "Selected Audio: ${prefs.getString("last_audio_name", "Voice Note")}"
                } else {
                    "Selected Audio: None"
                }
                setTextColor(0xFF94A3B8.toInt())
                textSize = 13f
                setPadding(0, 24, 0, 10)
            }
            container.addView(audioTitle)

            if (hasAudio) {
                val btnPlayAudioPreview = Button(this).apply {
                    text = "Play Selected Audio Preview"
                    setOnClickListener {
                        if (previewPlayer?.isPlaying == true) {
                            stopPreviewPlayer()
                            text = "Play Selected Audio Preview"
                        } else {
                            stopPreviewPlayer()
                            previewPlayer = MediaPlayer().apply {
                                setDataSource(audioFilePath)
                                prepare()
                                start()
                                setOnCompletionListener { text = "Play Selected Audio Preview" }
                            }
                            text = "Stop Audio Preview"
                        }
                    }
                }
                container.addView(btnPlayAudioPreview)
            }

            val ringPath = prefs.getString("custom_ringtone_path", "") ?: ""
            val hasCustomRing = ringPath.isNotEmpty() && File(ringPath).exists()
            val ringStatus = TextView(this).apply {
                text = if (hasCustomRing) {
                    "Ringtone: ${prefs.getString("custom_ringtone_name", "Custom Ringtone")}"
                } else {
                    "Ringtone: System Default"
                }
                setTextColor(0xFFCBD5E1.toInt())
                textSize = 13f
                setPadding(0, 24, 0, 10)
            }
            val btnPreviewRing = Button(this).apply {
                text = "Preview Ringtone"
                setOnClickListener {
                    if (previewPlayer?.isPlaying == true) {
                        stopPreviewPlayer()
                        text = "Preview Ringtone"
                    } else {
                        stopPreviewPlayer()
                        val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
                        previewPlayer = MediaPlayer().apply {
                            if (hasCustomRing) setDataSource(ringPath) else setDataSource(applicationContext, uri)
                            prepare()
                            start()
                            setOnCompletionListener { text = "Preview Ringtone" }
                        }
                        text = "Stop Ringtone Preview"
                    }
                }
            }
            val btnSetRing = Button(this).apply {
                text = "Select Custom Ringtone (MP3/M4A)"
                setOnClickListener { pickRingtoneLauncher.launch("audio/*") }
            }
            val btnResetRing = Button(this).apply {
                text = "Reset Ringtone to Default"
                setOnClickListener {
                    stopPreviewPlayer()
                    File(filesDir, "custom_ringtone.m4a").delete()
                    prefs.edit().remove("custom_ringtone_path").remove("custom_ringtone_name").apply()
                    ringStatus.text = "Ringtone: System Default"
                }
            }
            container.addView(ringStatus)
            container.addView(btnPreviewRing)
            container.addView(btnSetRing)
            container.addView(btnResetRing)
            val btnCheckUpdate = Button(this).apply {
                text = "Check for App Updates"
                setOnClickListener { AppUpdater.checkForUpdates(this@MainActivity, manualCheck = true) }
            }
            container.addView(btnCheckUpdate)
            val btnToggleSnow = Button(this).apply {
                val enabled = winterPrefs.getBoolean("winter_snow_enabled", true)
                text = if (enabled) "❄ Winter Snowfall: ON" else "❄ Winter Snowfall: OFF"
                setOnClickListener {
                    val next = !winterPrefs.getBoolean("winter_snow_enabled", true)
                    winterPrefs.edit().putBoolean("winter_snow_enabled", next).apply()
                    snowView?.snowEnabled = next
                    text = if (next) "❄ Winter Snowfall: ON" else "❄ Winter Snowfall: OFF"
                }
            }
            container.addView(btnToggleSnow)

            AlertDialog.Builder(this)
                .setTitle("Settings & Media Preview")
                .setView(scroll)
                .setOnDismissListener { stopPreviewPlayer() }
                .setPositiveButton("Done", null)
                .show()
        }

        findViewById<View>(R.id.btnPatchNotes).setOnClickListener {
            val notes = """
                REM v1.5 — SLATE EDGE-GLOW & DEPTH EDITION
                • Unified Slate monochrome theme over distressed film canvas
                • Added animated Slate edge-glow & 3D tactile press depth on all buttons
                • Added smooth card entrance & status animations
                • Fixed past-time scheduling glitch with smart next-day rollover
                • Added GitHub Releases in-app auto-updater & manual update check
                • Winter Update v1.6: Added falling snow particle overlay & frost accents

                REM v1.4.2 — CLEAN UI & MEDIA PREVIEW
                • Removed sketch/hatch borders and added Settings Media Preview
                • Added live wallpaper thumbnail & audio filename indicators

                REM v1.4 — MULTI-REMINDER & SLIDER UPDATE
                • Multiple reminder queue with one-tap cancel
                • Vertical call slide receiver & 6-button dialer screen
                • "Rem is Chasing" boot animation & AlarmClock awake-screen fix

                REM v1.3 — AUDIO & RADAR POLISH
                • Custom incoming call ringtone selector in Settings

                REM v1.2 — DARK SKETCHBOOK EDITION
                • MP3/M4A audio import, custom caller wallpaper & Patch Notes reader

                REM v1.1 — REBRAND & LOCK SCREEN FIX
                • Renamed app to Rem with custom character icon & lock screen wake-up

                REM v1.0 — INITIAL LAUNCH
                • Custom caller ID, live voice recording & daily repeat alarms
            """.trimIndent()
            AlertDialog.Builder(this)
                .setTitle("Rem Patch Notes")
                .setMessage(notes)
                .setPositiveButton("Close", null)
                .show()
        }

        btnRecord.setOnClickListener {
            if (!isRecording) {
                if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
                    ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.RECORD_AUDIO), 101)
                    return@setOnClickListener
                }
                val fileName = "Voice_Rec_${SimpleDateFormat("HHmmss", Locale.getDefault()).format(System.currentTimeMillis())}.m4a"
                audioFilePath = File(filesDir, fileName).absolutePath
                mediaRecorder = MediaRecorder().apply {
                    setAudioSource(MediaRecorder.AudioSource.MIC)
                    setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                    setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                    setOutputFile(audioFilePath)
                    prepare()
                    start()
                }
                isRecording = true
                btnRecord.text = "STOP"
                tvRecordStatus.text = "RECORDING LIVE AUDIO..."
            } else {
                mediaRecorder?.stop()
                mediaRecorder?.release()
                mediaRecorder = null
                isRecording = false
                btnRecord.text = "RECORD"
                val recName = File(audioFilePath).name
                prefs.edit()
                    .putString("last_audio_path", audioFilePath)
                    .putString("last_audio_name", recName)
                    .apply()
                refreshMediaLabels()
            }
        }

        btnPickDate.setOnClickListener {
            DatePickerDialog(
                this,
                { _, y, m, d ->
                    selectedCalendar.set(Calendar.YEAR, y)
                    selectedCalendar.set(Calendar.MONTH, m)
                    selectedCalendar.set(Calendar.DAY_OF_MONTH, d)
                    isDatePickedManually = true
                    isDateTimeSelected = true
                    updateDateTimeLabel(tvSelectedDateTime)
                },
                selectedCalendar.get(Calendar.YEAR),
                selectedCalendar.get(Calendar.MONTH),
                selectedCalendar.get(Calendar.DAY_OF_MONTH)
            ).show()
        }

        btnPickTime.setOnClickListener {
            val now = Calendar.getInstance()
            TimePickerDialog(
                this,
                { _, h, min ->
                    if (!isDatePickedManually) {
                        selectedCalendar.set(Calendar.YEAR, now.get(Calendar.YEAR))
                        selectedCalendar.set(Calendar.MONTH, now.get(Calendar.MONTH))
                        selectedCalendar.set(Calendar.DAY_OF_MONTH, now.get(Calendar.DAY_OF_MONTH))
                    }
                    selectedCalendar.set(Calendar.HOUR_OF_DAY, h)
                    selectedCalendar.set(Calendar.MINUTE, min)
                    selectedCalendar.set(Calendar.SECOND, 0)
                    selectedCalendar.set(Calendar.MILLISECOND, 0)

                    // Smart rollover: if user didn't pick a past date manually and the clock time already passed today, roll to tomorrow
                    if (!isDatePickedManually && selectedCalendar.timeInMillis <= System.currentTimeMillis()) {
                        selectedCalendar.add(Calendar.DAY_OF_MONTH, 1)
                        Toast.makeText(this, "Time passed today — set for tomorrow", Toast.LENGTH_SHORT).show()
                    }
                    isDateTimeSelected = true
                    updateDateTimeLabel(tvSelectedDateTime)
                },
                now.get(Calendar.HOUR_OF_DAY),
                now.get(Calendar.MINUTE),
                false
            ).show()
        }

        btnScheduleCall.setOnClickListener {
            if (!isDateTimeSelected) {
                Toast.makeText(this, "Pick a date or time first!", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            // Allow past-dated or earlier-today reminders by rolling forward 24h if needed instead of blocking the user
            if (selectedCalendar.timeInMillis <= System.currentTimeMillis()) {
                while (selectedCalendar.timeInMillis <= System.currentTimeMillis()) {
                    selectedCalendar.add(Calendar.DAY_OF_MONTH, 1)
                }
                updateDateTimeLabel(tvSelectedDateTime)
            }

            val name = etCallerName.text.toString().trim().ifEmpty { "Rem" }
            val sub = etCallerNumber.text.toString().trim().ifEmpty { "Reminder Call" }
            val reqId = (System.currentTimeMillis() and 0x7FFFFFFF).toInt()

            if (scheduleExactAlarm(reqId, selectedCalendar.timeInMillis, name, sub, audioFilePath)) {
                saveReminder(reqId, name, sub, selectedCalendar.timeInMillis)
                val snowView = findViewById<WinterSnowView?>(R.id.winterSnowView)
        val winterPrefs = getSharedPreferences("rem_winter_prefs", MODE_PRIVATE)
        snowView?.snowEnabled = winterPrefs.getBoolean("winter_snow_enabled", true)
        renderReminders()
                isDatePickedManually = false
                Toast.makeText(this, "Reminder scheduled for $name!", Toast.LENGTH_SHORT).show()
            }
        }

        val snowView = findViewById<WinterSnowView?>(R.id.winterSnowView)
        val winterPrefs = getSharedPreferences("rem_winter_prefs", MODE_PRIVATE)
        snowView?.snowEnabled = winterPrefs.getBoolean("winter_snow_enabled", true)
        renderReminders()
        AppUpdater.checkForUpdates(this)
    }

    private fun animateHomeCards() {
        val cards = listOf(
            findViewById<View>(R.id.cardSection1),
            findViewById<View>(R.id.cardSection2),
            findViewById<View>(R.id.cardSection3),
            findViewById<View>(R.id.btnScheduleCall),
            findViewById<View>(R.id.cardSection4)
        )
        cards.forEachIndexed { index, view ->
            view.alpha = 0f
            view.translationY = 26f
            view.animate()
                .alpha(1f)
                .translationY(0f)
                .setStartDelay(index * 55L)
                .setDuration(260L)
                .setInterpolator(DecelerateInterpolator())
                .start()
        }
    }

    private fun resolveFileName(uri: Uri): String {
        contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (idx >= 0 && cursor.moveToFirst()) {
                return cursor.getString(idx) ?: "Selected File"
            }
        }
        return uri.lastPathSegment ?: "Selected File"
    }

    private fun stopPreviewPlayer() {
        previewPlayer?.stop()
        previewPlayer?.release()
        previewPlayer = null
    }

    private fun scheduleExactAlarm(reqId: Int, triggerAt: Long, name: String, sub: String, audio: String): Boolean {
        val alarmManager = getSystemService(Context.ALARM_SERVICE) as AlarmManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !alarmManager.canScheduleExactAlarms()) {
            AlertDialog.Builder(this)
                .setTitle("Allow Exact Alarms")
                .setMessage("Enable \"Alarms & reminders\" for Rem so scheduled calls fire on time.")
                .setPositiveButton("Open Settings") { _, _ ->
                    startActivity(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:$packageName")))
                }
                .setNegativeButton("Cancel", null)
                .show()
            return false
        }

        val intent = Intent(this, CallAlarmReceiver::class.java).apply {
            putExtra("CALLER_NAME", name)
            putExtra("CALLER_NUMBER", sub)
            putExtra("AUDIO_PATH", audio)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            this,
            reqId,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val showIntent = PendingIntent.getActivity(
            this,
            reqId,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return try {
            alarmManager.setAlarmClock(AlarmManager.AlarmClockInfo(triggerAt, showIntent), pendingIntent)
            true
        } catch (_: SecurityException) {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent)
            true
        } catch (e: Exception) {
            Toast.makeText(this, "Alarm error: ${e.message}", Toast.LENGTH_LONG).show()
            false
        }
    }

    private fun saveReminder(reqId: Int, name: String, sub: String, timeMs: Long) {
        val prefs = getSharedPreferences("rem_prefs", MODE_PRIVATE)
        val arr = JSONArray(prefs.getString("reminders_json", "[]"))
        arr.put(JSONObject().apply {
            put("id", reqId)
            put("name", name)
            put("sub", sub)
            put("time", timeMs)
        })
        prefs.edit().putString("reminders_json", arr.toString()).apply()
    }

    private fun val snowView = findViewById<WinterSnowView?>(R.id.winterSnowView)
        val winterPrefs = getSharedPreferences("rem_winter_prefs", MODE_PRIVATE)
        snowView?.snowEnabled = winterPrefs.getBoolean("winter_snow_enabled", true)
        renderReminders() {
        val prefs = getSharedPreferences("rem_prefs", MODE_PRIVATE)
        val arr = JSONArray(prefs.getString("reminders_json", "[]"))
        val listLayout = findViewById<LinearLayout>(R.id.layoutReminderList)
        val banner = findViewById<TextView>(R.id.tvActiveCountBanner)
        listLayout.removeAllViews()
        banner.text = "ACTIVE REMINDERS: ${arr.length()}"

        if (arr.length() == 0) {
            listLayout.addView(TextView(this).apply {
                text = "No reminders queued yet."
                setTextColor(0xFF64748B.toInt())
                textSize = 12f
            })
            return
        }

        val fmt = SimpleDateFormat("dd MMM • hh:mm a", Locale.getDefault())
        for (i in 0 until arr.length()) {
            val obj = arr.getJSONObject(i)
            val id = obj.getInt("id")
            val row = TextView(this).apply {
                text = "• ${obj.getString("name")} — ${fmt.format(obj.getLong("time"))}   [✕]"
                setTextColor(0xFFE2E8F0.toInt())
                textSize = 13f
                setPadding(12, 14, 12, 14)
                setOnClickListener {
                    val am = getSystemService(Context.ALARM_SERVICE) as AlarmManager
                    val pi = PendingIntent.getBroadcast(
                        this@MainActivity,
                        id,
                        Intent(this@MainActivity, CallAlarmReceiver::class.java),
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )
                    am.cancel(pi)
                    val updated = JSONArray()
                    for (j in 0 until arr.length()) {
                        if (j != i) updated.put(arr.getJSONObject(j))
                    }
                    prefs.edit().putString("reminders_json", updated.toString()).apply()
                    val snowView = findViewById<WinterSnowView?>(R.id.winterSnowView)
        val winterPrefs = getSharedPreferences("rem_winter_prefs", MODE_PRIVATE)
        snowView?.snowEnabled = winterPrefs.getBoolean("winter_snow_enabled", true)
        renderReminders()
                    Toast.makeText(this@MainActivity, "Reminder cancelled", Toast.LENGTH_SHORT).show()
                }
            }
            listLayout.addView(row)
        }
    }

    private fun updateDateTimeLabel(tv: TextView) {
        val fmt = SimpleDateFormat("EEE, dd MMM yyyy • hh:mm a", Locale.getDefault())
        tv.text = "Scheduled: ${fmt.format(selectedCalendar.time)}"
    }

    private fun requestNeededPermissions() {
        val perms = mutableListOf(Manifest.permission.RECORD_AUDIO)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            perms.add(Manifest.permission.POST_NOTIFICATIONS)
        }
        ActivityCompat.requestPermissions(this, perms.toTypedArray(), 100)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && !Settings.canDrawOverlays(this)) {
            startActivity(
                Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName"))
            )
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        stopPreviewPlayer()
    }
}
