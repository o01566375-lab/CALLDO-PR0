package com.calldopro.app

import android.animation.ObjectAnimator
import android.animation.PropertyValuesHolder
import android.animation.ValueAnimator
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.view.animation.AccelerateDecelerateInterpolator
import android.view.animation.DecelerateInterpolator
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

        // Concentric pulsing sonar waves + avatar breathing
        startSonarWave(viewPulseInner, 1.32f, 1500L, 0L)
        startSonarWave(viewPulseOuter, 1.55f, 1500L, 550L)
        startAvatarBreath(tvCallerInitial)

        // Chevron shimmer on horizontal answer/decline bar
        findViewById<View>(R.id.tvAnswerHint)?.let { startChevronShimmer(it, 10f, 0L) }
        findViewById<View>(R.id.tvDeclineHint)?.let { startChevronShimmer(it, -10f, 350L) }

        val prefs = getSharedPreferences("rem_prefs", MODE_PRIVATE)
        if (prefs.getBoolean("vibrate_enabled", true)) {
            vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = getSystemService(VIBRATOR_MANAGER_SERVICE) as android.os.VibratorManager
                vm.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                getSystemService(VIBRATOR_SERVICE) as android.os.Vibrator
            }
            val pattern = longArrayOf(0L, 700L, 500L)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator?.vibrate(android.os.VibrationEffect.createWaveform(pattern, 0))
            } else {
                @Suppress("DEPRECATION")
                vibrator?.vibrate(pattern, 0)
            }
        }

        startIncomingRingtone()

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
                            stopRingtoneAndVibration()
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

    private fun startIncomingRingtone() {
        val customTone = File(filesDir, "custom_ringtone.m4a")
        val fallbackUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)

        ringtonePlayer = MediaPlayer().apply {
            setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ALARM)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
            )
            if (customTone.exists() && customTone.length() > 0L) {
                setDataSource(customTone.absolutePath)
            } else {
                setDataSource(applicationContext, fallbackUri)
            }
            isLooping = true
            prepare()
            start()
        }
    }

    private fun startSonarWave(target: View, maxScale: Float, durationMs: Long, delayMs: Long) {
        val sx = PropertyValuesHolder.ofFloat(View.SCALE_X, 0.88f, maxScale)
        val sy = PropertyValuesHolder.ofFloat(View.SCALE_Y, 0.88f, maxScale)
        val alpha = PropertyValuesHolder.ofFloat(View.ALPHA, 0.85f, 0.0f)
        ObjectAnimator.ofPropertyValuesHolder(target, sx, sy, alpha).apply {
            duration = durationMs
            startDelay = delayMs
            repeatCount = ValueAnimator.INFINITE
            repeatMode = ValueAnimator.RESTART
            interpolator = DecelerateInterpolator()
            start()
            animators.add(this)
        }
    }

    private fun startAvatarBreath(target: View) {
        val sx = PropertyValuesHolder.ofFloat(View.SCALE_X, 0.97f, 1.04f)
        val sy = PropertyValuesHolder.ofFloat(View.SCALE_Y, 0.97f, 1.04f)
        ObjectAnimator.ofPropertyValuesHolder(target, sx, sy).apply {
            duration = 750L
            repeatCount = ValueAnimator.INFINITE
            repeatMode = ValueAnimator.REVERSE
            interpolator = AccelerateDecelerateInterpolator()
            start()
            animators.add(this)
        }
    }

    private fun startChevronShimmer(target: View, shiftX: Float, delayMs: Long) {
        val tx = PropertyValuesHolder.ofFloat(View.TRANSLATION_X, 0f, shiftX)
        val alpha = PropertyValuesHolder.ofFloat(View.ALPHA, 0.45f, 1.0f)
        ObjectAnimator.ofPropertyValuesHolder(target, tx, alpha).apply {
            duration = 950L
            startDelay = delayMs
            repeatCount = ValueAnimator.INFINITE
            repeatMode = ValueAnimator.REVERSE
            interpolator = AccelerateDecelerateInterpolator()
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
        if (!file.exists() || file.length() == 0L) {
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

    private fun stopRingtoneAndVibration() {
        ringtonePlayer?.stop()
        ringtonePlayer?.release()
        ringtonePlayer = null
        vibrator?.cancel()
    }

    private fun cleanupAndFinish() {
        stopRingtoneAndVibration()
        animators.forEach { it.cancel() }
        mediaPlayer?.release()
        mediaPlayer = null
        finish()
    }

    override fun onDestroy() {
        super.onDestroy()
        stopRingtoneAndVibration()
        animators.forEach { it.cancel() }
        mediaPlayer?.release()
    }
}
