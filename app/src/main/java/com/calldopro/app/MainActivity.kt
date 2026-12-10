package com.calldopro.app

import android.Manifest
import android.app.AlarmManager
import android.app.DatePickerDialog
import android.app.PendingIntent
import android.app.TimePickerDialog
import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.media.MediaRecorder
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.OpenableColumns
import android.provider.Settings
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import com.google.android.material.switchmaterial.SwitchMaterial
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class MainActivity : AppCompatActivity() {

    private var recorder: MediaRecorder? = null
    private var isRecording = false
    private lateinit var audioFilePath: String
    private var settingsRingtoneStatusView: TextView? = null
    private val selectedCalendar: Calendar = Calendar.getInstance().apply {
        add(Calendar.MINUTE, 1)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        val layoutBootLoader = findViewById<View>(R.id.layoutBootLoader)
        val viewLoaderRing = findViewById<View>(R.id.viewLoaderRing)
        val ivLoaderStar = findViewById<View>(R.id.ivLoaderStar)
        val viewLoaderFill = findViewById<View>(R.id.viewLoaderFill)

        android.animation.ObjectAnimator.ofFloat(viewLoaderRing, View.ROTATION, 0f, 360f).apply {
            duration = 1200L
            repeatCount = android.animation.ValueAnimator.INFINITE
            interpolator = android.view.animation.LinearInterpolator()
            start()
        }
        android.animation.ObjectAnimator.ofFloat(ivLoaderStar, View.ALPHA, 0.4f, 1.0f).apply {
            duration = 500L
            repeatCount = android.animation.ValueAnimator.INFINITE
            repeatMode = android.animation.ValueAnimator.REVERSE
            start()
        }
        viewLoaderFill.pivotX = 0f
        viewLoaderFill.animate()
            .scaleX(1f)
            .setDuration(1050L)
            .withEndAction {
                layoutBootLoader.animate()
                    .alpha(0f)
                    .setDuration(260L)
                    .withEndAction { layoutBootLoader.visibility = View.GONE }
                    .start()
            }
            .start()

        val prefs = getSharedPreferences("rem_prefs", MODE_PRIVATE)
        audioFilePath = prefs.getString("active_audio_path", "${filesDir.absolutePath}/custom_voice_note.m4a")
            ?: "${filesDir.absolutePath}/custom_voice_note.m4a"
        requestAppPermissions()

        val etCallerName = findViewById<EditText>(R.id.etCallerName)
        val etCallerNumber = findViewById<EditText>(R.id.etCallerNumber)
        val btnRecord = findViewById<Button>(R.id.btnRecord)
        val tvRecordStatus = findViewById<TextView>(R.id.tvRecordStatus)
        val btnPickDate = findViewById<Button>(R.id.btnPickDate)
        val btnPickTime = findViewById<Button>(R.id.btnPickTime)
        val tvSelectedDateTime = findViewById<TextView>(R.id.tvSelectedDateTime)
        val switchRepeatDaily = findViewById<SwitchMaterial>(R.id.switchRepeatDaily)
        val tvWallpaperStatus = findViewById<TextView>(R.id.tvWallpaperStatus)
        val ivSelectedWallpaperPreview = findViewById<ImageView>(R.id.ivSelectedWallpaperPreview)

        refreshWallpaperPreview(ivSelectedWallpaperPreview, tvWallpaperStatus)
        refreshAudioStatus(tvRecordStatus)
        refreshActiveReminderCard()

        findViewById<View>(R.id.btnCancelActiveReminder).setOnClickListener {
            cancelActiveReminder()
        }

        val pickAudioLauncher = registerForActivityResult(
            ActivityResultContracts.OpenDocument()
        ) { uri ->
            if (uri != null) {
                val displayName = resolveDisplayName(uri) ?: "imported_media"
                val dest = File(filesDir, "voice_note.m4a")
                contentResolver.openInputStream(uri)?.use { input ->
                    dest.outputStream().use { output -> input.copyTo(output) }
                }
                audioFilePath = dest.absolutePath
                prefs.edit()
                    .putString("active_audio_path", audioFilePath)
                    .putString("active_audio_label", displayName)
                    .apply()
                refreshAudioStatus(tvRecordStatus)
                Toast.makeText(this, "Attached: $displayName", Toast.LENGTH_SHORT).show()
            }
        }

        val pickWallpaperLauncher = registerForActivityResult(
            ActivityResultContracts.GetContent()
        ) { uri ->
            if (uri != null) {
                val displayName = resolveDisplayName(uri) ?: "caller_bg.jpg"
                val dest = File(filesDir, "caller_bg.jpg")
                contentResolver.openInputStream(uri)?.use { input ->
                    dest.outputStream().use { output -> input.copyTo(output) }
                }
                prefs.edit().putString("active_wallpaper_label", displayName).apply()
                refreshWallpaperPreview(ivSelectedWallpaperPreview, tvWallpaperStatus)
                Toast.makeText(this, "Caller image: $displayName", Toast.LENGTH_SHORT).show()
            }
        }

        val pickRingtoneLauncher = registerForActivityResult(
            ActivityResultContracts.OpenDocument()
        ) { uri ->
            if (uri != null) {
                val displayName = resolveDisplayName(uri) ?: "custom_ringtone"
                val dest = File(filesDir, "custom_ringtone.m4a")
                contentResolver.openInputStream(uri)?.use { input ->
                    dest.outputStream().use { output -> input.copyTo(output) }
                }
                prefs.edit().putString("custom_ringtone_label", displayName).apply()
                settingsRingtoneStatusView?.text = "Active Tone: $displayName"
                Toast.makeText(this, "Incoming tone updated!", Toast.LENGTH_SHORT).show()
            }
        }

        findViewById<View>(R.id.btnPickAudio).setOnClickListener {
            pickAudioLauncher.launch(arrayOf("audio/*", "video/mp4"))
        }

        findViewById<View>(R.id.btnPickWallpaper).setOnClickListener {
            pickWallpaperLauncher.launch("image/*")
        }

        findViewById<View>(R.id.btnSettings).setOnClickListener {
            val container = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(60, 36, 60, 20)
            }
            val vibSwitch = SwitchMaterial(this).apply {
                text = "Vibrate on Incoming Call"
                textSize = 15f
                isChecked = prefs.getBoolean("vibrate_enabled", true)
                setOnCheckedChangeListener { _, isChecked ->
                    prefs.edit().putBoolean("vibrate_enabled", isChecked).apply()
                    Toast.makeText(
                        this@MainActivity,
                        if (isChecked) "Call vibration ON" else "Call vibration OFF",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
            val toneTitle = TextView(this).apply {
                text = "\nIncoming Caller Ringtone"
                textSize = 15f
                setTypeface(null, android.graphics.Typeface.BOLD)
            }
            val toneLabel = prefs.getString("custom_ringtone_label", "System Default Ringtone")
            val toneStatus = TextView(this).apply {
                text = "Active Tone: $toneLabel"
                textSize = 12f
                setPadding(0, 6, 0, 14)
            }
            settingsRingtoneStatusView = toneStatus

            val btnChangeTone = Button(this).apply {
                text = "CHOOSE CUSTOM RINGTONE"
                setOnClickListener { pickRingtoneLauncher.launch(arrayOf("audio/*", "video/mp4")) }
            }
            val btnResetTone = Button(this).apply {
                text = "RESET TO DEFAULT RINGTONE"
                setOnClickListener {
                    File(filesDir, "custom_ringtone.m4a").delete()
                    prefs.edit().remove("custom_ringtone_label").apply()
                    toneStatus.text = "Active Tone: System Default Ringtone"
                    Toast.makeText(this@MainActivity, "Reset to default ringtone", Toast.LENGTH_SHORT).show()
                }
            }

            container.addView(vibSwitch)
            container.addView(toneTitle)
            container.addView(toneStatus)
            container.addView(btnChangeTone)
            container.addView(btnResetTone)

            AlertDialog.Builder(this)
                .setTitle("Rem Settings")
                .setView(container)
                .setPositiveButton("Done") { _, _ -> settingsRingtoneStatusView = null }
                .setOnDismissListener { settingsRingtoneStatusView = null }
                .show()
        }

        findViewById<View>(R.id.btnPatchNotes).setOnClickListener {
            val notes = """
                REM v1.3 — LIVE MONITOR & RINGTONE UPDATE
                • Added Active Reminder card with live status & one-tap Cancel
                • Added active MP3 / MP4 / Voice Recording file indicator
                • Added live Caller Image thumbnail & filename preview
                • Added customizable Incoming Caller Ringtone in Settings
                • Upgraded incoming call screen with sonar waves & chevron shimmer

                REM v1.2 — DARK SKETCH EDITION
                • Added MP3 / M4A device audio import
                • Added custom caller background wallpaper
                • Added horizontal slide-to-answer/decline receiver
                • Added black sketchbook canvas with corner pencil hatching
                • Added Patch Notes reader icon

                REM v1.1 — HOTFIX & REBRAND
                • Renamed app to Rem with custom character icon
                • Fixed lock screen & home screen wake-up triggers
                • Fixed radar animation square clipping
                • Replaced emojis with hand-drawn vector icons

                REM v1.0 — INITIAL LAUNCH
                • Custom caller ID, voice note recording & daily repeat alarms
            """.trimIndent()
            AlertDialog.Builder(this)
                .setTitle("Rem Patch Notes")
                .setMessage(notes)
                .setPositiveButton("Close", null)
                .show()
        }

        val btnScheduleCall = findViewById<Button>(R.id.btnScheduleCall)
        val showStudioInfo = {
            AlertDialog.Builder(this)
                .setTitle("The 13th Star Lab Studio")
                .setMessage("Rem v1.3 (Futuristic HUD Edition)\n\nCrafted independently by The 13th Star Lab Studio.")
                .setPositiveButton("Close", null)
                .show()
        }
        findViewById<View>(R.id.layoutStudioFooter).setOnClickListener { showStudioInfo() }
        findViewById<View>(R.id.tvTopStudioBadge).setOnClickListener { showStudioInfo() }

        updateDateTimeLabel(tvSelectedDateTime, switchRepeatDaily.isChecked)

        btnRecord.setOnClickListener {
            if (!isRecording) {
                audioFilePath = "${filesDir.absolutePath}/custom_voice_note.m4a"
                startRecording()
                btnRecord.text = "STOP RECORDING"
                tvRecordStatus.text = "AUDIO: RECORDING LIVE VOICE NOTE..."
            } else {
                stopRecording()
                btnRecord.text = "RE-RECORD"
                prefs.edit()
                    .putString("active_audio_path", audioFilePath)
                    .putString("active_audio_label", "Voice Recording (custom_voice_note.m4a)")
                    .apply()
                refreshAudioStatus(tvRecordStatus)
            }
        }

        btnPickDate.setOnClickListener {
            DatePickerDialog(
                this,
                { _, year, month, dayOfMonth ->
                    selectedCalendar.set(Calendar.YEAR, year)
                    selectedCalendar.set(Calendar.MONTH, month)
                    selectedCalendar.set(Calendar.DAY_OF_MONTH, dayOfMonth)
                    updateDateTimeLabel(tvSelectedDateTime, switchRepeatDaily.isChecked)
                },
                selectedCalendar.get(Calendar.YEAR),
                selectedCalendar.get(Calendar.MONTH),
                selectedCalendar.get(Calendar.DAY_OF_MONTH)
            ).apply {
                datePicker.minDate = System.currentTimeMillis() - 1000
                show()
            }
        }

        btnPickTime.setOnClickListener {
            TimePickerDialog(
                this,
                { _, hourOfDay, minute ->
                    selectedCalendar.set(Calendar.HOUR_OF_DAY, hourOfDay)
                    selectedCalendar.set(Calendar.MINUTE, minute)
                    selectedCalendar.set(Calendar.SECOND, 0)
                    selectedCalendar.set(Calendar.MILLISECOND, 0)
                    updateDateTimeLabel(tvSelectedDateTime, switchRepeatDaily.isChecked)
                },
                selectedCalendar.get(Calendar.HOUR_OF_DAY),
                selectedCalendar.get(Calendar.MINUTE),
                false
            ).show()
        }

        switchRepeatDaily.setOnCheckedChangeListener { _, isChecked ->
            btnPickDate.isEnabled = !isChecked
            btnPickDate.alpha = if (isChecked) 0.5f else 1.0f
            updateDateTimeLabel(tvSelectedDateTime, isChecked)
        }

        btnScheduleCall.setOnClickListener {
            val name = etCallerName.text.toString().ifBlank { "Reminder Call" }
            val number = etCallerNumber.text.toString().ifBlank { "Priority Alert" }
            val isDaily = switchRepeatDaily.isChecked

            val triggerCal = selectedCalendar.clone() as Calendar
            if (isDaily) {
                val now = Calendar.getInstance()
                triggerCal.set(Calendar.YEAR, now.get(Calendar.YEAR))
                triggerCal.set(Calendar.MONTH, now.get(Calendar.MONTH))
                triggerCal.set(Calendar.DAY_OF_MONTH, now.get(Calendar.DAY_OF_MONTH))
                if (triggerCal.timeInMillis <= System.currentTimeMillis()) {
                    triggerCal.add(Calendar.DAY_OF_YEAR, 1)
                }
            } else if (triggerCal.timeInMillis <= System.currentTimeMillis()) {
                Toast.makeText(this, "Please select a future date and time", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            scheduleCall(name, number, audioFilePath, triggerCal.timeInMillis, isDaily)
        }
    }

    override fun onResume() {
        super.onResume()
        refreshActiveReminderCard()
    }

    private fun resolveDisplayName(uri: Uri): String? {
        contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0) return cursor.getString(idx)
            }
        }
        return uri.lastPathSegment
    }

    private fun refreshWallpaperPreview(preview: ImageView, status: TextView) {
        val prefs = getSharedPreferences("rem_prefs", MODE_PRIVATE)
        val bgFile = File(filesDir, "caller_bg.jpg")
        if (bgFile.exists() && bgFile.length() > 0L) {
            val bmp = BitmapFactory.decodeFile(bgFile.absolutePath)
            if (bmp != null) preview.setImageBitmap(bmp)
            val label = prefs.getString("active_wallpaper_label", "caller_bg.jpg")
            status.text = "BG: $label"
        } else {
            preview.setImageResource(R.mipmap.ic_launcher_round)
            status.text = "BG: DEFAULT DARK SKETCHBOOK"
        }
    }

    private fun refreshAudioStatus(status: TextView) {
        val prefs = getSharedPreferences("rem_prefs", MODE_PRIVATE)
        val file = File(audioFilePath)
        if (file.exists() && file.length() > 0L) {
            val label = prefs.getString("active_audio_label", file.name)
            status.text = "ACTIVE AUDIO: $label"
        } else {
            status.text = "AUDIO: NONE (RECORD OR PICK MP3/MP4)"
        }
    }

    private fun refreshActiveReminderCard() {
        val prefs = getSharedPreferences("rem_prefs", MODE_PRIVATE)
        val tvTitle = findViewById<TextView>(R.id.tvActiveReminderTitle)
        val tvDetails = findViewById<TextView>(R.id.tvActiveReminderDetails)
        val btnCancel = findViewById<View>(R.id.btnCancelActiveReminder)

        val hasActive = prefs.getBoolean("has_active_reminder", false)
        val triggerTime = prefs.getLong("active_trigger_time", 0L)
        val isDaily = prefs.getBoolean("active_is_daily", false)

        if (hasActive && (isDaily || triggerTime > System.currentTimeMillis())) {
            val name = prefs.getString("active_caller_name", "Reminder Call") ?: "Reminder Call"
            val audioLabel = prefs.getString("active_audio_short", "No Audio") ?: "No Audio"
            val fmt = if (isDaily) {
                "Daily at " + SimpleDateFormat("hh:mm a", Locale.getDefault()).format(triggerTime)
            } else {
                SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault()).format(triggerTime)
            }
            tvTitle.text = "ACTIVE: $name"
            tvDetails.text = "$fmt • Audio: $audioLabel"
            btnCancel.visibility = View.VISIBLE
        } else {
            if (hasActive) prefs.edit().putBoolean("has_active_reminder", false).apply()
            tvTitle.text = "NO ACTIVE REMINDER"
            tvDetails.text = "Schedule a call below to activate"
            btnCancel.visibility = View.GONE
        }
    }

    private fun cancelActiveReminder() {
        val alarmManager = getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(this, CallAlarmReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            this,
            1001,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.cancel(pendingIntent)
        getSharedPreferences("rem_prefs", MODE_PRIVATE)
            .edit()
            .putBoolean("has_active_reminder", false)
            .apply()
        refreshActiveReminderCard()
        Toast.makeText(this, "Active reminder cancelled", Toast.LENGTH_SHORT).show()
    }

    private fun updateDateTimeLabel(label: TextView, isDaily: Boolean) {
        if (isDaily) {
            val timeFormat = SimpleDateFormat("hh:mm a", Locale.getDefault())
            label.text = "Repeats Daily at ${timeFormat.format(selectedCalendar.time)}"
        } else {
            val dateTimeFormat = SimpleDateFormat("EEE, dd MMM yyyy • hh:mm a", Locale.getDefault())
            label.text = "Scheduled: ${dateTimeFormat.format(selectedCalendar.time)}"
        }
    }

    private fun startRecording() {
        recorder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            MediaRecorder(this)
        } else {
            @Suppress("DEPRECATION")
            MediaRecorder()
        }.apply {
            setAudioSource(MediaRecorder.AudioSource.MIC)
            setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            setOutputFile(audioFilePath)
            prepare()
            start()
        }
        isRecording = true
    }

    private fun stopRecording() {
        recorder?.apply {
            stop()
            release()
        }
        recorder = null
        isRecording = false
    }

    private fun scheduleCall(
        name: String,
        number: String,
        audioPath: String,
        triggerTimeMillis: Long,
        isDaily: Boolean
    ) {
        val alarmManager = getSystemService(Context.ALARM_SERVICE) as AlarmManager

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !alarmManager.canScheduleExactAlarms()) {
            startActivity(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM))
            Toast.makeText(this, "Please allow Exact Alarms and try again", Toast.LENGTH_LONG).show()
            return
        }

        val intent = Intent(this, CallAlarmReceiver::class.java).apply {
            putExtra("CALLER_NAME", name)
            putExtra("CALLER_NUMBER", number)
            putExtra("AUDIO_PATH", audioPath)
            putExtra("IS_DAILY", isDaily)
            putExtra("TRIGGER_TIME", triggerTimeMillis)
        }

        val pendingIntent = PendingIntent.getBroadcast(
            this,
            1001,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerTimeMillis, pendingIntent)

        val prefs = getSharedPreferences("rem_prefs", MODE_PRIVATE)
        val file = File(audioPath)
        val audioShort = if (file.exists() && file.length() > 0L) {
            prefs.getString("active_audio_label", file.name) ?: file.name
        } else {
            "None"
        }

        prefs.edit()
            .putBoolean("has_active_reminder", true)
            .putString("active_caller_name", name)
            .putLong("active_trigger_time", triggerTimeMillis)
            .putBoolean("active_is_daily", isDaily)
            .putString("active_audio_short", audioShort)
            .apply()

        refreshActiveReminderCard()

        val formatted = SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault()).format(triggerTimeMillis)
        val suffix = if (isDaily) " (Repeats Daily)" else ""
        Toast.makeText(this, "Call set for $formatted$suffix", Toast.LENGTH_LONG).show()
    }

    private fun requestAppPermissions() {
        val permissions = mutableListOf(Manifest.permission.RECORD_AUDIO)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            permissions.add(Manifest.permission.POST_NOTIFICATIONS)
        }
        ActivityCompat.requestPermissions(this, permissions.toTypedArray(), 200)
    }
}
