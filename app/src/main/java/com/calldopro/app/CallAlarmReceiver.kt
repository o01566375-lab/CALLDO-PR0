package com.calldopro.app

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat

class CallAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val callerName = intent.getStringExtra("CALLER_NAME") ?: "Reminder"
        val callerNumber = intent.getStringExtra("CALLER_NUMBER") ?: "Custom Call"
        val audioPath = intent.getStringExtra("AUDIO_PATH") ?: ""
        val isDaily = intent.getBooleanExtra("IS_DAILY", false)
        val previousTriggerTime = intent.getLongExtra("TRIGGER_TIME", System.currentTimeMillis())

        val prefs = context.getSharedPreferences("rem_prefs", Context.MODE_PRIVATE)
        if (isDaily) {
            val nextTriggerTime = previousTriggerTime + AlarmManager.INTERVAL_DAY
            prefs.edit().putLong("active_trigger_time", nextTriggerTime).apply()
            scheduleNextDay(context, callerName, callerNumber, audioPath, previousTriggerTime)
        } else {
            prefs.edit().putBoolean("has_active_reminder", false).apply()
        }

        val callIntent = Intent(context, IncomingCallActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("CALLER_NAME", callerName)
            putExtra("CALLER_NUMBER", callerNumber)
            putExtra("AUDIO_PATH", audioPath)
        }

        val fullScreenPendingIntent = PendingIntent.getActivity(
            context,
            0,
            callIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val channelId = "calldo_incoming_channel"
        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                "Incoming Reminder Calls",
                NotificationManager.IMPORTANCE_HIGH
            )
            notificationManager.createNotificationChannel(channel)
        }

        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(android.R.drawable.sym_call_incoming)
            .setContentTitle(callerName)
            .setContentText("Incoming Reminder Call")
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_CALL)
            .setFullScreenIntent(fullScreenPendingIntent, true)
            .setAutoCancel(true)
            .build()

        notificationManager.notify(999, notification)
        context.startActivity(callIntent)
    }

    private fun scheduleNextDay(
        context: Context,
        name: String,
        number: String,
        audioPath: String,
        previousTriggerTime: Long
    ) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !alarmManager.canScheduleExactAlarms()) {
            return
        }

        val nextTriggerTime = previousTriggerTime + AlarmManager.INTERVAL_DAY
        val nextIntent = Intent(context, CallAlarmReceiver::class.java).apply {
            putExtra("CALLER_NAME", name)
            putExtra("CALLER_NUMBER", number)
            putExtra("AUDIO_PATH", audioPath)
            putExtra("IS_DAILY", true)
            putExtra("TRIGGER_TIME", nextTriggerTime)
        }

        val pendingIntent = PendingIntent.getBroadcast(
            context,
            1001,
            nextIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, nextTriggerTime, pendingIntent)
    }
}
