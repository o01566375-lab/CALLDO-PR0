package com.calldopro.app

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import java.util.Calendar

object AutoRepeatHelper {

    fun computeNextDayTriggerMs(previousTriggerMs: Long): Long {
        val now = System.currentTimeMillis()
        val cal = Calendar.getInstance().apply {
            timeInMillis = if (previousTriggerMs > 0L) previousTriggerMs else now
        }
        // Advance day-by-day until the next trigger is strictly in the future
        do {
            cal.add(Calendar.DAY_OF_YEAR, 1)
        } while (cal.timeInMillis <= now + 5_000L)
        return cal.timeInMillis
    }

    fun rescheduleIfDailyRepeat(context: Context, intent: Intent) {
        val repeatDaily = intent.getBooleanExtra("repeat_daily", false)
        if (!repeatDaily) return

        val requestCode = intent.getIntExtra("alarm_id", intent.getIntExtra("request_code", 0))
        val prevTime = intent.getLongExtra("trigger_time_ms", System.currentTimeMillis())
        val nextTimeMs = computeNextDayTriggerMs(prevTime)

        val nextIntent = Intent(context, CallAlarmReceiver::class.java).apply {
            action = intent.action
            putExtras(intent.extras ?: return@apply)
            putExtra("trigger_time_ms", nextTimeMs)
        }

        val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        val pendingIntent = PendingIntent.getBroadcast(context, requestCode, nextIntent, flags)
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !alarmManager.canScheduleExactAlarms()) {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, nextTimeMs, pendingIntent)
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, nextTimeMs, pendingIntent)
            } else {
                alarmManager.setExact(AlarmManager.RTC_WAKEUP, nextTimeMs, pendingIntent)
            }
        } catch (_: SecurityException) {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, nextTimeMs, pendingIntent)
        }
    }
}
