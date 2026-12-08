package com.calldopro.app

import android.animation.ObjectAnimator
import android.animation.PropertyValuesHolder
import android.animation.ValueAnimator
import android.media.MediaPlayer
import android.media.Ringtone
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.view.animation.LinearInterpolator
import android.widget.Button
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import java.io.File

class IncomingCallActivity : AppCompatActivity() {

    private var ringtonePlayer: MediaPlayer? = null
    private var vibrator: android.os.Vibrator? = null
    private var mediaPlayer: MediaPlayer? = null
    private val animators = mutableListOf<ObjectAnimator>()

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

        val callerName = intent.getStringExtra("CALLER_NAME") ?: "Reminder"
        val callerNumber = intent.getStringExtra("CALLER_NUMBER") ?: "Priority Note"
        val audioPath = intent.getStringExtra("AUDIO_PATH") ?: ""

        val ivCallerBackground = findViewById<ImageView>(R.id.ivCallerBackground)
        val bgFile = File(filesDir, "caller_bg.jpg")
        if (bgFile.exists()) {
            ivCallerBackground.setImageURI(Uri.fromFile(bgFile))
            ivCallerBackground.visibility = View.VISIBLE
        }

        val tvCallState = findViewById<TextView>(R.id.tvCallState)
        val tvCallerInitial = findViewById<TextView>(R.id.tvCallerInitial)
        val tvDisplayCallerName = findViewById<TextView>(R.id.tvDisplayCallerName)
        val tvDisplayCallerNumber = findViewById<TextView>(R.id.tvDisplayCallerNumber)
        val viewPulseOuter = findViewById<View>(R.id.viewPulseOuter)
        val viewPulseInner = findViewById<View>(R.id.viewPulseInner)
        val layoutEqualizer = findViewById<LinearLayout>(R.id.layoutEqualizer)
        val layoutHorizontalReceiver = findViewById<FrameLayout>(R.id.layoutHorizontalReceiver)
        val ivSlideThumb = findViewById<ImageView>(R.id.ivSlideThumb)
        val btnEndCall = findViewById<Button>(R.id.btnEndCall)

        tvDisplayCallerName.text = callerName
        tvDisplayCallerNumber.text = callerNumber
        tvCallerInitial.text = callerName.trim().firstOrNull()?.uppercase() ?: "R"

        startPulseAnimation(viewPulseOuter, 1.20f, 1200L)
        startPulseAnimation(viewPulseInner, 1.12f, 900L)
        startRotation(viewPulseOuter, 0f, 360f, 14000L)
        startRotation(viewPulseInner, 360f, 0f, 10000L)

        val prefs = getSharedPreferences("rem_prefs", MODE_PRIVATE)
        if (prefs.getBoolean("vibrate_enabled", true)) {
            vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = getSystemService(android.content.Context.VIBRATOR_MANAGER_SERVICE) as android.os.VibratorManager
                vm.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                getSystemService(android.content.Context.VIBRATOR_SERVICE) as android.os.Vibrator
            }
            val pattern = longArrayOf(0L, 700L, 500L)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator?.vibrate(android.os.VibrationEffect.createWaveform(pattern, 0))
            } else {
                @Suppress("DEPRECATION")
                vibrator?.vibrate(pattern, 0)
            }
        }

        val ringtoneUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
        ringtonePlayer = MediaPlayer().apply {
            setDataSource(applicationContext, ringtoneUri)
            setAudioAttributes(
                android.media.AudioAttributes.Builder()
                    .setUsage(android.media.AudioAttributes.USAGE_ALARM)
                    .setContentType(android.media.AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
            )
            isLooping = true
            prepare()
            start()
        }

        var startRawX = 0f
        ivSlideThumb.setOnTouchListener { view, event ->
            val maxSlide = (layoutHorizontalReceiver.width - view.width) / 2f - 8f
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    startRawX = event.rawX - view.translationX
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val delta = (event.rawX - startRawX).coerceIn(-maxSlide, maxSlide)
                    view.translationX = delta
                    true
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    when {
                        view.translationX >= maxSlide * 0.72f -> {
                            ringtonePlayer?.stop(); ringtonePlayer?.release(); ringtonePlayer = null; vibrator?.cancel()
                            layoutHorizontalReceiver.visibility = View.GONE
                            btnEndCall.visibility = View.VISIBLE
                            tvCallState.text = "CONNECTED // PLAYING AUDIO"
                            layoutEqualizer.visibility = View.VISIBLE
                            startEqualizerAnimation()
                            playVoiceNote(audioPath, tvCallState, layoutEqualizer)
                        }
                        view.translationX <= -maxSlide * 0.72f -> {
                            cleanupAndFinish()
                        }
                        else -> {
                            view.animate().translationX(0f).setDuration(180L).start()
                        }
                    }
                    true
                }
                else -> false
            }
        }

        btnEndCall.setOnClickListener { cleanupAndFinish() }
    }

    private fun startPulseAnimation(target: View, maxScale: Float, durationMs: Long) {
        val sx = PropertyValuesHolder.ofFloat(View.SCALE_X, 0.92f, maxScale)
        val sy = PropertyValuesHolder.ofFloat(View.SCALE_Y, 0.92f, maxScale)
        ObjectAnimator.ofPropertyValuesHolder(target, sx, sy).apply {
            duration = durationMs
            repeatCount = ValueAnimator.INFINITE
            repeatMode = ValueAnimator.REVERSE
            start()
            animators.add(this)
        }
    }

    private fun startRotation(target: View, fromDeg: Float, toDeg: Float, durationMs: Long) {
        ObjectAnimator.ofFloat(target, View.ROTATION, fromDeg, toDeg).apply {
            duration = durationMs
            repeatCount = ValueAnimator.INFINITE
            interpolator = LinearInterpolator()
            start()
            animators.add(this)
        }
    }

    private fun startEqualizerAnimation() {
        listOf(R.id.bar1, R.id.bar2, R.id.bar3, R.id.bar4, R.id.bar5).forEachIndexed { i, id ->
            ObjectAnimator.ofFloat(findViewById<View>(id), View.SCALE_Y, 0.3f, 1.3f).apply {
                duration = 260L + (i * 70L)
                repeatCount = ValueAnimator.INFINITE
                repeatMode = ValueAnimator.REVERSE
                start()
                animators.add(this)
            }
        }
    }

    private fun playVoiceNote(path: String, statusView: TextView, eqLayout: LinearLayout) {
        val file = File(path)
        if (!file.exists()) {
            statusView.text = "CONNECTED (NO AUDIO SELECTED)"
            eqLayout.visibility = View.INVISIBLE
            return
        }
        mediaPlayer = MediaPlayer().apply {
            setDataSource(path)
            prepare()
            start()
            setOnCompletionListener {
                statusView.text = "AUDIO PLAYBACK COMPLETE"
                eqLayout.visibility = View.INVISIBLE
            }
        }
    }

    private fun cleanupAndFinish() {
        ringtonePlayer?.stop(); ringtonePlayer?.release(); ringtonePlayer = null; vibrator?.cancel()
        animators.forEach { it.cancel() }
        mediaPlayer?.release()
        mediaPlayer = null
        finish()
    }

    override fun onDestroy() {
        super.onDestroy()
        ringtonePlayer?.stop(); ringtonePlayer?.release(); ringtonePlayer = null; vibrator?.cancel()
        animators.forEach { it.cancel() }
        mediaPlayer?.release()
    }
}
