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
import android.media.MediaRecorder
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.View
import android.view.animation.AccelerateDecelerateInterpolator
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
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
    private var isRecording = false
    private var audioFilePath: String = ""
    private val selectedCalendar: Calendar = Calendar.getInstance()
    private var isDateTimeSelected = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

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
            .setDuration(1150L)
            .setInterpolator(AccelerateDecelerateInterpolator())
            .withEndAction {
                hopAnim.cancel()
                starBob.cancel()
                layoutBootLoader.animate()
                    .alpha(0f)
                    .setDuration(240L)
                    .withEndAction { layoutBootLoader.visibility = View.GONE }
                    .start()
            }
            .start()

        requestNeededPermissions()

        val etCallerName = findViewById<EditText>(R.id.etCallerName)
        val etCallerNumber = findViewById<EditText>(R.id.etCallerNumber)
        val btnRecord = findViewById<Button>(R.id.btnRecord)
        val tvRecordStatus = findViewById<TextView>(R.id.tvRecordStatus)
        val btnPickDate = findViewById<Button>(R.id.btnPickDate)
        val btnPickTime = findViewById<Button>(R.id.btnPickTime)
        val tvSelectedDateTime = findViewById<TextView>(R.id.tvSelectedDateTime)
        val switchRepeatDaily = findViewById<SwitchMaterial>(R.id.switchRepeatDaily)
        val btnScheduleCall = findViewById<Button>(R.id.btnScheduleCall)
        val tvWallpaperStatus = findViewById<TextView>(R.id.tvWallpaperStatus)

        if (File(filesDir, "caller_bg.jpg").exists()) {
            tvWallpaperStatus.text = "BG: CUSTOM WALLPAPER ACTIVE"
        }

        val pickAudioLauncher = registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
            if (uri != null) {
                val dest = File(filesDir, "audio_${System.currentTimeMillis()}.m4a")
                contentResolver.openInputStream(uri)?.use { input ->
                    dest.outputStream().use { output -> input.copyTo(output) }
                }
                audioFilePath = dest.absolutePath
                tvRecordStatus.text = "AUDIO: IMPORTED DEVICE FILE"
                Toast.makeText(this, "Audio attached!", Toast.LENGTH_SHORT).show()
            }
        }

        val pickWallpaperLauncher = registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
            if (uri != null) {
                val dest = File(filesDir, "caller_bg.jpg")
                contentResolver.openInputStream(uri)?.use { input ->
                    dest.outputStream().use { output -> input.copyTo(output) }
                }
                tvWallpaperStatus.text = "BG: CUSTOM WALLPAPER ACTIVE"
                Toast.makeText(this, "Caller background updated!", Toast.LENGTH_SHORT).show()
            }
        }

        val pickRingtoneLauncher = registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
            if (uri != null) {
                val dest = File(filesDir, "custom_ringtone.m4a")
                contentResolver.openInputStream(uri)?.use { input ->
                    dest.outputStream().use { output -> input.copyTo(output) }
                }
                getSharedPreferences("rem_prefs", MODE_PRIVATE).edit()
                    .putString("custom_ringtone_path", dest.absolutePath)
                    .apply()
                Toast.makeText(this, "Custom ringtone saved!", Toast.LENGTH_SHORT).show()
            }
        }

        findViewById<View>(R.id.btnPickAudio).setOnClickListener { pickAudioLauncher.launch("audio/*") }
        findViewById<View>(R.id.btnPickWallpaper).setOnClickListener { pickWallpaperLauncher.launch("image/*") }

        findViewById<View>(R.id.btnSettings).setOnClickListener {
            val prefs = getSharedPreferences("rem_prefs", MODE_PRIVATE)
            val container = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(60, 36, 60, 20)
            }
            val vibSwitch = SwitchMaterial(this).apply {
                text = "Vibrate on Incoming Call"
                textSize = 16f
                isChecked = prefs.getBoolean("vibrate_enabled", true)
                setOnCheckedChangeListener { _, isChecked ->
                    prefs.edit().putBoolean("vibrate_enabled", isChecked).apply()
                }
            }
            container.addView(vibSwitch)
            val prefsRing = prefs.getString("custom_ringtone_path", "") ?: ""
            val ringStatus = TextView(this).apply {
                text = if (prefsRing.isNotEmpty() && File(prefsRing).exists()) "Ringtone: Custom Audio Active" else "Ringtone: System Default"
                setTextColor(0xFF7DD3FC.toInt())
                textSize = 13f
                setPadding(0, 24, 0, 12)
            }
            val btnSetRing = Button(this).apply {
                text = "Select Custom Ringtone (MP3/M4A)"
                setOnClickListener { pickRingtoneLauncher.launch("audio/*") }
            }
            val btnResetRing = Button(this).apply {
                text = "Reset Ringtone to Default"
                setOnClickListener {
                    File(filesDir, "custom_ringtone.m4a").delete()
                    prefs.edit().remove("custom_ringtone_path").apply()
                    ringStatus.text = "Ringtone: System Default"
                    Toast.makeText(this@MainActivity, "Reset to default ringtone", Toast.LENGTH_SHORT).show()
                }
            }
            container.addView(ringStatus)
            container.addView(btnSetRing)
            container.addView(btnResetRing)
            AlertDialog.Builder(this)
                .setTitle("Rem Settings")
                .setView(container)
                .setPositiveButton("Done", null)
                .show()
        }

        findViewById<View>(R.id.btnPatchNotes).setOnClickListener {
            val notes = """
                REM v1.4 — MULTI-REMINDER & SLIDER UPDATE
                • Added multiple reminder queue with one-tap cancel
                • Added vertical call slide receiver & 6-button dialer screen
                • Added "Rem is Chasing" boot loading animation
                • Refreshed home header with live active reminder count
                • Hotfix: Upgraded to AlarmClock scheduling for awake-screen calls

                REM v1.3 — AUDIO & RADAR POLISH
                • Added custom incoming call ringtone selector in Settings
                • Added active status indicators for audio, wallpaper & alarms
                • Added concentric pulsing sonar rings & shimmer cue

                REM v1.2 — DARK SKETCHBOOK EDITION
                • Charcoal-black sketchbook UI with corner pencil shading
                • MP3/M4A audio import & custom caller wallpaper
                • Horizontal slide receiver & in-app Patch Notes reader

                REM v1.1 — REBRAND & LOCK SCREEN FIX
                • Renamed app to Rem with custom character icon
                • Fixed lock screen wake-up & replaced emojis with line vectors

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
                audioFilePath = File(filesDir, "rec_${System.currentTimeMillis()}.m4a").absolutePath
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
                tvRecordStatus.text = "VOICE NOTE SAVED"
            }
        }

        btnPickDate.setOnClickListener {
            DatePickerDialog(
                this,
                { _, y, m, d ->
                    selectedCalendar.set(Calendar.YEAR, y)
                    selectedCalendar.set(Calendar.MONTH, m)
                    selectedCalendar.set(Calendar.DAY_OF_MONTH, d)
                    isDateTimeSelected = true
                    updateDateTimeLabel(tvSelectedDateTime)
                },
                selectedCalendar.get(Calendar.YEAR),
                selectedCalendar.get(Calendar.MONTH),
                selectedCalendar.get(Calendar.DAY_OF_MONTH)
            ).show()
        }

        btnPickTime.setOnClickListener {
            TimePickerDialog(
                this,
                { _, h, min ->
                    selectedCalendar.set(Calendar.HOUR_OF_DAY, h)
                    selectedCalendar.set(Calendar.MINUTE, min)
                    selectedCalendar.set(Calendar.SECOND, 0)
                    isDateTimeSelected = true
                    updateDateTimeLabel(tvSelectedDateTime)
                },
                selectedCalendar.get(Calendar.HOUR_OF_DAY),
                selectedCalendar.get(Calendar.MINUTE),
                false
            ).show()
        }

        btnScheduleCall.setOnClickListener {
            if (!isDateTimeSelected) {
                Toast.makeText(this, "Pick a date and time first!", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            if (selectedCalendar.timeInMillis <= System.currentTimeMillis()) {
                Toast.makeText(this, "Choose a future time!", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            val name = etCallerName.text.toString().trim().ifEmpty { "Rem" }
            val sub = etCallerNumber.text.toString().trim().ifEmpty { "Reminder Call" }
            val reqId = (System.currentTimeMillis() % Int.MAX_VALUE).toInt()

            scheduleExactAlarm(reqId, selectedCalendar.timeInMillis, name, sub, audioFilePath)
            saveReminder(reqId, name, sub, selectedCalendar.timeInMillis)
            renderReminders()
            Toast.makeText(this, "Reminder added for $name!", Toast.LENGTH_SHORT).show()
        }

        renderReminders()
    }

    private fun scheduleExactAlarm(reqId: Int, triggerAt: Long, name: String, sub: String, audio: String) {
        val alarmManager = getSystemService(Context.ALARM_SERVICE) as AlarmManager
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
        // setAlarmClock grants system alarm foreground priority so calls pop up on awake & locked screens
        val alarmClockInfo = AlarmManager.AlarmClockInfo(triggerAt, showIntent)
        alarmManager.setAlarmClock(alarmClockInfo, pendingIntent)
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

    private fun renderReminders() {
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
}
