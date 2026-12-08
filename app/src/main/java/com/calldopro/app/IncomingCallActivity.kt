package com.calldopro.app

import android.media.MediaPlayer
import android.media.Ringtone
import android.media.RingtoneManager
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import java.io.File

class IncomingCallActivity : AppCompatActivity() {

    private var ringtone: Ringtone? = null
    private var mediaPlayer: MediaPlayer? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_incoming_call)

        val callerName = intent.getStringExtra("CALLER_NAME") ?: "Reminder"
        val callerNumber = intent.getStringExtra("CALLER_NUMBER") ?: ""
        val audioPath = intent.getStringExtra("AUDIO_PATH") ?: ""

        val tvCallState = findViewById<TextView>(R.id.tvCallState)
        val tvDisplayCallerName = findViewById<TextView>(R.id.tvDisplayCallerName)
        val tvDisplayCallerNumber = findViewById<TextView>(R.id.tvDisplayCallerNumber)
        val btnAnswer = findViewById<Button>(R.id.btnAnswer)
        val btnDecline = findViewById<Button>(R.id.btnDecline)

        tvDisplayCallerName.text = callerName
        tvDisplayCallerNumber.text = callerNumber

        val ringtoneUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
        ringtone = RingtoneManager.getRingtone(applicationContext, ringtoneUri)
        ringtone?.play()

        btnAnswer.setOnClickListener {
            ringtone?.stop()
            btnAnswer.visibility = View.GONE
            btnDecline.text = "End Call"
            tvCallState.text = "Connected • Playing Voice Note..."
            playVoiceNote(audioPath, tvCallState)
        }

        btnDecline.setOnClickListener {
            cleanupAndFinish()
        }
    }

    private fun playVoiceNote(path: String, statusView: TextView) {
        val file = File(path)
        if (!file.exists()) {
            statusView.text = "Connected (No voice note recorded)"
            return
        }

        mediaPlayer = MediaPlayer().apply {
            setDataSource(path)
            prepare()
            start()
            setOnCompletionListener {
                statusView.text = "Voice note finished"
            }
        }
    }

    private fun cleanupAndFinish() {
        ringtone?.stop()
        mediaPlayer?.release()
        mediaPlayer = null
        finish()
    }

    override fun onDestroy() {
        super.onDestroy()
        ringtone?.stop()
        mediaPlayer?.release()
    }
}
