package com.calldopro.app

import android.Manifest
import android.app.AlarmManager
import android.app.DatePickerDialog
import android.app.PendingIntent
import android.app.TimePickerDialog
import android.content.Context
import android.content.Intent
import android.media.MediaRecorder
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import com.google.android.material.switchmaterial.SwitchMaterial
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class MainActivity : AppCompatActivity() {

    private var recorder: MediaRecorder? = null
    private var isRecording = false
    private lateinit var audioFilePath: String
    private val selectedCalendar: Calendar = Calendar.getInstance().apply {
        add(Calendar.MINUTE, 1)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        val layoutBootLoader = findViewById<android.view.View>(R.id.layoutBootLoader)
        val viewLoaderRing = findViewById<android.view.View>(R.id.viewLoaderRing)
        val ivLoaderStar = findViewById<android.view.View>(R.id.ivLoaderStar)
        val viewLoaderFill = findViewById<android.view.View>(R.id.viewLoaderFill)

        android.animation.ObjectAnimator.ofFloat(viewLoaderRing, android.view.View.ROTATION, 0f, 360f).apply {
            duration = 1200L
            repeatCount = android.animation.ValueAnimator.INFINITE
            interpolator = android.view.animation.LinearInterpolator()
            start()
        }
        android.animation.ObjectAnimator.ofFloat(ivLoaderStar, android.view.View.ALPHA, 0.4f, 1.0f).apply {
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
                    .withEndAction { layoutBootLoader.visibility = android.view.View.GONE }
                    .start()
            }
            .start()

        audioFilePath = "${filesDir.absolutePath}/custom_voice_note.m4a"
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
        if (java.io.File(filesDir, "caller_bg.jpg").exists()) {
            tvWallpaperStatus.text = "BG: CUSTOM WALLPAPER ACTIVE"
        }

        val pickAudioLauncher = registerForActivityResult(
            androidx.activity.result.contract.ActivityResultContracts.GetContent()
        ) { uri ->
            if (uri != null) {
                val dest = java.io.File(filesDir, "voice_note.m4a")
                contentResolver.openInputStream(uri)?.use { input ->
                    dest.outputStream().use { output -> input.copyTo(output) }
                }
                audioFilePath = dest.absolutePath
                findViewById<TextView>(R.id.tvRecordStatus).text = "AUDIO: IMPORTED DEVICE FILE"
                Toast.makeText(this, "Audio file attached!", Toast.LENGTH_SHORT).show()
            }
        }

        val pickWallpaperLauncher = registerForActivityResult(
            androidx.activity.result.contract.ActivityResultContracts.GetContent()
        ) { uri ->
            if (uri != null) {
                val dest = java.io.File(filesDir, "caller_bg.jpg")
                contentResolver.openInputStream(uri)?.use { input ->
                    dest.outputStream().use { output -> input.copyTo(output) }
                }
                tvWallpaperStatus.text = "BG: CUSTOM WALLPAPER ACTIVE"
                Toast.makeText(this, "Caller background updated!", Toast.LENGTH_SHORT).show()
            }
        }

        findViewById<android.view.View>(R.id.btnPickAudio).setOnClickListener {
            pickAudioLauncher.launch("audio/*")
        }

        findViewById<android.view.View>(R.id.btnPickWallpaper).setOnClickListener {
            pickWallpaperLauncher.launch("image/*")
        }

        findViewById<android.view.View>(R.id.btnSettings).setOnClickListener {
            val prefs = getSharedPreferences("rem_prefs", MODE_PRIVATE)
            val container = android.widget.LinearLayout(this).apply {
                orientation = android.widget.LinearLayout.VERTICAL
                setPadding(60, 36, 60, 20)
            }
            val vibSwitch = com.google.android.material.switchmaterial.SwitchMaterial(this).apply {
                text = "Vibrate on Incoming Call"
                textSize = 16f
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
            container.addView(vibSwitch)
            androidx.appcompat.app.AlertDialog.Builder(this)
                .setTitle("Rem Settings")
                .setView(container)
                .setPositiveButton("Done", null)
                .show()
        }

        findViewById<android.view.View>(R.id.btnPatchNotes).setOnClickListener {
            val notes = """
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
            androidx.appcompat.app.AlertDialog.Builder(this)
                .setTitle("Rem Patch Notes")
                .setMessage(notes)
                .setPositiveButton("Close", null)
                .show()
        }

        val btnScheduleCall = findViewById<Button>(R.id.btnScheduleCall)
        val showStudioInfo = {
            androidx.appcompat.app.AlertDialog.Builder(this)
                .setTitle("The 13th Star Lab Studio")
                .setMessage("Rem v1.2 (Futuristic HUD Edition)\n\nCrafted independently by The 13th Star Lab Studio.")
                .setPositiveButton("Close", null)
                .show()
        }
        findViewById<android.view.View>(R.id.layoutStudioFooter).setOnClickListener { showStudioInfo() }
        findViewById<android.view.View>(R.id.tvTopStudioBadge).setOnClickListener { showStudioInfo() }

        updateDateTimeLabel(tvSelectedDateTime, switchRepeatDaily.isChecked)

        btnRecord.setOnClickListener {
            if (!isRecording) {
                startRecording()
                btnRecord.text = "STOP RECORDING"
                tvRecordStatus.text = "Recording voice note..."
            } else {
                stopRecording()
                btnRecord.text = "RE-RECORD VOICE NOTE"
                tvRecordStatus.text = "Saved: custom_voice_note.m4a"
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
