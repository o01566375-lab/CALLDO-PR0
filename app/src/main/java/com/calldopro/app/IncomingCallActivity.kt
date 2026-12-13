package com.calldopro.app

import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Vibrator
import android.os.VibratorManager
import android.os.VibrationEffect
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import java.io.File

class IncomingCallActivity : AppCompatActivity() {

    private var ringtonePlayer: MediaPlayer? = null
    private var mediaPlayer: MediaPlayer? = null
    private var vibrator: Vibrator? = null
    private var isMuted = false
    private var isOnHold = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON or
                    WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
            )
        }
        setContentView(R.layout.activity_incoming_call)

        val callerName = intent.getStringExtra("CALLER_NAME") ?: "Rem"
        val callerNumber = intent.getStringExtra("CALLER_NUMBER") ?: "Reminder Call"
        val audioPath = intent.getStringExtra("AUDIO_PATH") ?: ""

        val ivCallerBackground = findViewById<ImageView>(R.id.ivCallerBackground)
        val bgFile = File(filesDir, "caller_bg.jpg")
        if (bgFile.exists()) {
            ivCallerBackground.setImageURI(Uri.fromFile(bgFile))
            ivCallerBackground.visibility = View.VISIBLE
        } else {
            ivCallerBackground.setImageDrawable(DistressedTextureHelper.getGrungeBackground(resources))
            ivCallerBackground.alpha = 0.92f
            ivCallerBackground.visibility = View.VISIBLE
        }

        val tvCallState = findViewById<TextView>(R.id.tvCallState)
        val tvDisplayCallerName = findViewById<TextView>(R.id.tvDisplayCallerName)
        val tvDisplayCallerNumber = findViewById<TextView>(R.id.tvDisplayCallerNumber)
        val layoutVerticalReceiver = findViewById<FrameLayout>(R.id.layoutVerticalReceiver)
        val viewVerticalThumb = findViewById<View>(R.id.viewVerticalThumb)
        val layoutActiveCallControls = findViewById<LinearLayout>(R.id.layoutActiveCallControls)

        tvDisplayCallerName.text = callerName
        tvDisplayCallerNumber.text = callerNumber

        val prefs = getSharedPreferences("rem_prefs", MODE_PRIVATE)
        if (prefs.getBoolean("vibrate_enabled", true)) {
            vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                (getSystemService(VIBRATOR_MANAGER_SERVICE) as VibratorManager).defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                getSystemService(VIBRATOR_SERVICE) as Vibrator
            }
            val pattern = longArrayOf(0L, 700L, 500L)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator?.vibrate(VibrationEffect.createWaveform(pattern, 0))
            } else {
                @Suppress("DEPRECATION")
                vibrator?.vibrate(pattern, 0)
            }
        }

        val customRingPath = prefs.getString("custom_ringtone_path", "") ?: ""
        val ringtoneUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
        ringtonePlayer = MediaPlayer().apply {
            if (customRingPath.isNotEmpty() && File(customRingPath).exists()) {
                setDataSource(customRingPath)
            } else {
                setDataSource(applicationContext, ringtoneUri)
            }
            setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ALARM)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
            )
            isLooping = true
            prepare()
            start()
        }

        // Vertical Slider: Down = Answer, Up = Decline
        var startRawY = 0f
        viewVerticalThumb.setOnTouchListener { view, event ->
            val maxSlideY = (layoutVerticalReceiver.height - view.height) / 2f - 10f
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    startRawY = event.rawY - view.translationY
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val deltaY = (event.rawY - startRawY).coerceIn(-maxSlideY, maxSlideY)
                    view.translationY = deltaY
                    true
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    when {
                        view.translationY >= maxSlideY * 0.65f -> {
                            stopRinging()
                            layoutVerticalReceiver.visibility = View.GONE
                            layoutActiveCallControls.visibility = View.VISIBLE
                            tvCallState.text = "00:01 • CONNECTED"
                            playVoiceNote(audioPath, tvCallState)
                        }
                        view.translationY <= -maxSlideY * 0.65f -> {
                            cleanupAndFinish()
                        }
                        else -> {
                            view.animate().translationY(0f).setDuration(180L).start()
                        }
                    }
                    true
                }
                else -> false
            }
        }

        // Working Mute & Hold + UI-only dialer buttons
        findViewById<View>(R.id.btnActionMute).setOnClickListener {
            isMuted = !isMuted
            mediaPlayer?.setVolume(if (isMuted) 0f else 1f, if (isMuted) 0f else 1f)
            findViewById<TextView>(R.id.tvMuteLabel).text = if (isMuted) "Muted" else "Mute"
        }
        findViewById<View>(R.id.btnActionHold).setOnClickListener {
            isOnHold = !isOnHold
            if (isOnHold) {
                mediaPlayer?.pause()
                tvCallState.text = "ON HOLD"
            } else {
                mediaPlayer?.start()
                tvCallState.text = "CONNECTED"
            }
            findViewById<TextView>(R.id.tvHoldLabel).text = if (isOnHold) "Resume" else "Hold"
        }
        listOf(R.id.btnActionNotes, R.id.btnActionAdd, R.id.btnActionRecord, R.id.btnActionVideo, R.id.btnActionKeypad, R.id.btnActionSpeaker).forEach { id ->
            findViewById<View>(id).setOnClickListener {
                Toast.makeText(this, "Reminder call mode", Toast.LENGTH_SHORT).show()
            }
        }
        findViewById<View>(R.id.btnEndCall).setOnClickListener { cleanupAndFinish() }
    }

    private fun playVoiceNote(path: String, statusView: TextView) {
        val file = File(path)
        if (!file.exists()) {
            statusView.text = "CONNECTED • NO AUDIO"
            return
        }
        mediaPlayer = MediaPlayer().apply {
            setDataSource(path)
            prepare()
            start()
            setOnCompletionListener { statusView.text = "PLAYBACK COMPLETE" }
        }
    }

    private fun stopRinging() {
        ringtonePlayer?.stop()
        ringtonePlayer?.release()
        ringtonePlayer = null
        vibrator?.cancel()
    }

    private fun cleanupAndFinish() {
        stopRinging()
        mediaPlayer?.release()
        mediaPlayer = null
        finish()
    }

    override fun onDestroy() {
        super.onDestroy()
        stopRinging()
        mediaPlayer?.release()
    }
}
