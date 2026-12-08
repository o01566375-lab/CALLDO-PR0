package com.calldopro.app

import android.animation.ObjectAnimator
import android.animation.PropertyValuesHolder
import android.animation.ValueAnimator
import android.media.MediaPlayer
import android.media.Ringtone
import android.media.RingtoneManager
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import java.io.File

class IncomingCallActivity : AppCompatActivity() {

    private var ringtone: Ringtone? = null
    private var mediaPlayer: MediaPlayer? = null
    private val animators = mutableListOf<ObjectAnimator>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_incoming_call)

        val callerName = intent.getStringExtra("CALLER_NAME") ?: "Reminder"
        val callerNumber = intent.getStringExtra("CALLER_NUMBER") ?: "Priority Alert"
        val audioPath = intent.getStringExtra("AUDIO_PATH") ?: ""

        val tvCallState = findViewById<TextView>(R.id.tvCallState)
        val tvCallerInitial = findViewById<TextView>(R.id.tvCallerInitial)
        val tvDisplayCallerName = findViewById<TextView>(R.id.tvDisplayCallerName)
        val tvDisplayCallerNumber = findViewById<TextView>(R.id.tvDisplayCallerNumber)
        val viewPulseOuter = findViewById<View>(R.id.viewPulseOuter)
        val viewPulseInner = findViewById<View>(R.id.viewPulseInner)
        val layoutEqualizer = findViewById<LinearLayout>(R.id.layoutEqualizer)
        val btnAnswer = findViewById<Button>(R.id.btnAnswer)
        val btnDecline = findViewById<Button>(R.id.btnDecline)

        tvDisplayCallerName.text = callerName
        tvDisplayCallerNumber.text = callerNumber
        tvCallerInitial.text = callerName.trim().firstOrNull()?.uppercase() ?: "C"

        startPulseAnimation(viewPulseOuter, 1.22f, 1200L)
        startPulseAnimation(viewPulseInner, 1.14f, 900L)
        android.animation.ObjectAnimator.ofFloat(viewPulseOuter, android.view.View.ROTATION, 0f, 360f).apply {
            duration = 14000L
            repeatCount = android.animation.ValueAnimator.INFINITE
            interpolator = android.view.animation.LinearInterpolator()
            start()
            animators.add(this)
        }
        android.animation.ObjectAnimator.ofFloat(viewPulseInner, android.view.View.ROTATION, 360f, 0f).apply {
            duration = 10000L
            repeatCount = android.animation.ValueAnimator.INFINITE
            interpolator = android.view.animation.LinearInterpolator()
            start()
            animators.add(this)
        }

        val ringtoneUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
        ringtone = RingtoneManager.getRingtone(applicationContext, ringtoneUri)
        ringtone?.play()

        btnAnswer.setOnClickListener {
            ringtone?.stop()
            btnAnswer.visibility = View.GONE
            btnDecline.text = "END CALL"
            tvCallState.text = "CONNECTED // PLAYING VOICE NOTE"
            layoutEqualizer.visibility = View.VISIBLE
            startEqualizerAnimation()
            playVoiceNote(audioPath, tvCallState, layoutEqualizer)
        }

        btnDecline.setOnClickListener {
            cleanupAndFinish()
        }
    }

    private fun startPulseAnimation(target: View, maxScale: Float, durationMs: Long) {
        val scaleX = PropertyValuesHolder.ofFloat(View.SCALE_X, 0.92f, maxScale)
        val scaleY = PropertyValuesHolder.ofFloat(View.SCALE_Y, 0.92f, maxScale)
        val alpha = PropertyValuesHolder.ofFloat(View.ALPHA, 0.85f, 0.15f)
        ObjectAnimator.ofPropertyValuesHolder(target, scaleX, scaleY, alpha).apply {
            duration = durationMs
            repeatCount = ValueAnimator.INFINITE
            repeatMode = ValueAnimator.REVERSE
            start()
            animators.add(this)
        }
    }

    private fun startEqualizerAnimation() {
        val bars = listOf(R.id.bar1, R.id.bar2, R.id.bar3, R.id.bar4, R.id.bar5)
        bars.forEachIndexed { index, id ->
            val bar = findViewById<View>(id)
            ObjectAnimator.ofFloat(bar, View.SCALE_Y, 0.3f, 1.3f).apply {
                duration = 260L + (index * 70L)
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
            statusView.text = "CONNECTED (NO VOICE NOTE RECORDED)"
            eqLayout.visibility = View.INVISIBLE
            return
        }

        mediaPlayer = MediaPlayer().apply {
            setDataSource(path)
            prepare()
            start()
            setOnCompletionListener {
                statusView.text = "VOICE TRANSMISSION COMPLETE"
                eqLayout.visibility = View.INVISIBLE
            }
        }
    }

    private fun cleanupAndFinish() {
        ringtone?.stop()
        animators.forEach { it.cancel() }
        mediaPlayer?.release()
        mediaPlayer = null
        finish()
    }

    override fun onDestroy() {
        super.onDestroy()
        ringtone?.stop()
        animators.forEach { it.cancel() }
        mediaPlayer?.release()
    }
}
