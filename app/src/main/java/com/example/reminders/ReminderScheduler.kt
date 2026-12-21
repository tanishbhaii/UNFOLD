package com.example.reminders

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import com.example.R
import com.example.data.local.ScheduledReminderEntity
import com.example.data.local.UnfoldLocalDb
import com.example.data.model.ReminderMode
import com.example.domain.DateKeys
import com.example.domain.SchedulePlannerEngine
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import kotlin.math.abs

data class ReminderScheduleOutcome(
    val scheduled: Boolean,
    val exactAlarmUsed: Boolean,
    val statusNote: String
)

object ReminderScheduler {
    const val CHANNEL_SOUND = "unfold_sound"
    const val CHANNEL_SOUND_VIBRATE = "unfold_sound_vibrate"
    const val CHANNEL_NORMAL = "unfold_normal"
    const val CHANNEL_SILENT = "unfold_silent"

    const val EXTRA_TITLE = "extra_title"
    const val EXTRA_BODY = "extra_body"
    const val EXTRA_MODE = "extra_mode"
    const val EXTRA_REQUEST_CODE = "extra_request_code"
    const val EXTRA_SNOOZE_MIN = "extra_snooze_min"
    const val EXTRA_QUIET_START = "extra_quiet_start"
    const val EXTRA_QUIET_END = "extra_quiet_end"
    const val ACTION_SNOOZE = "com.example.ACTION_SNOOZE_REMINDER"

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val mgr = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val soundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        val audioAttrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_NOTIFICATION_EVENT)
            .build()

        val channels = listOf(
            NotificationChannel(
                CHANNEL_SOUND,
                context.getString(R.string.channel_sound_name),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                setSound(soundUri, audioAttrs)
                enableVibration(false)
            },
            NotificationChannel(
                CHANNEL_SOUND_VIBRATE,
                context.getString(R.string.channel_sound_vibrate_name),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                setSound(soundUri, audioAttrs)
                enableVibration(true)
                vibrationPattern = longArrayOf(0L, 220L, 120L, 220L)
            },
            NotificationChannel(
                CHANNEL_NORMAL,
                context.getString(R.string.channel_normal_name),
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                enableVibration(false)
            },
            NotificationChannel(
                CHANNEL_SILENT,
                context.getString(R.string.channel_silent_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                setSound(null, null)
                enableVibration(false)
            }
        )
        channels.forEach { mgr.createNotificationChannel(it) }
    }

    fun canScheduleExact(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return true
        val alarmMgr = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        return alarmMgr.canScheduleExactAlarms()
    }

    fun channelIdFor(mode: ReminderMode): String = when (mode) {
        ReminderMode.SOUND -> CHANNEL_SOUND
        ReminderMode.SOUND_VIBRATE -> CHANNEL_SOUND_VIBRATE
        ReminderMode.NORMAL -> CHANNEL_NORMAL
        ReminderMode.SILENT -> CHANNEL_SILENT
        ReminderMode.NONE -> CHANNEL_SILENT
    }

    suspend fun schedule(
        context: Context,
        itemId: String,
        title: String,
        dateIso: String,
        timeHhMm: String,
        advanceMinutes: Int,
        mode: ReminderMode,
        snoozeMinutes: Int = 10,
        quietStartHour: Int = 23,
        quietEndHour: Int = 7
    ): ReminderScheduleOutcome {
        if (mode == ReminderMode.NONE) {
            return ReminderScheduleOutcome(false, false, "Reminder turned off")
        }
        val date = DateKeys.parseOrNull(dateIso) ?: return ReminderScheduleOutcome(
            false, false, "No date set — reminder not scheduled yet"
        )
        val minutesOfDay = SchedulePlannerEngine.parseMinutes(timeHhMm) ?: (9 * 60)
        val triggerDateTime = LocalDateTime.of(
            date,
            LocalTime.of(minutesOfDay / 60, minutesOfDay % 60)
        ).minusMinutes(advanceMinutes.coerceIn(0, 1440).toLong())

        val triggerMillis = triggerDateTime.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        if (triggerMillis <= System.currentTimeMillis() + 5_000L) {
            return ReminderScheduleOutcome(false, false, "Selected reminder time is in the past")
        }

        ensureChannels(context)
        val requestCode = abs(itemId.hashCode())
        val intent = Intent(context, ReminderBroadcastReceiver::class.java).apply {
            putExtra(EXTRA_TITLE, title)
            putExtra(EXTRA_BODY, if (advanceMinutes > 0) "Starts in ${advanceMinutes}m" else "Scheduled in UNFOLD")
            putExtra(EXTRA_MODE, mode.name)
            putExtra(EXTRA_REQUEST_CODE, requestCode)
            putExtra(EXTRA_SNOOZE_MIN, snoozeMinutes)
            putExtra(EXTRA_QUIET_START, quietStartHour)
            putExtra(EXTRA_QUIET_END, quietEndHour)
        }
        val pending = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val alarmMgr = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val exactAllowed = canScheduleExact(context)
        if (exactAllowed) {
            alarmMgr.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerMillis, pending)
        } else {
            alarmMgr.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerMillis, pending)
        }

        UnfoldLocalDb.getInstance(context).digestDao().upsertReminder(
            ScheduledReminderEntity(
                requestCode = requestCode,
                itemId = itemId,
                title = title,
                triggerAtMillis = triggerMillis,
                reminderMode = mode.name,
                isExact = exactAllowed
            )
        )

        val note = if (exactAllowed) {
            "Scheduled exact ${mode.shortLabel.lowercase()} reminder"
        } else {
            "Scheduled flexible reminder (Exact alarm permission not granted by Android)"
        }
        return ReminderScheduleOutcome(true, exactAllowed, note)
    }

    suspend fun cancel(context: Context, itemId: String) {
        val requestCode = abs(itemId.hashCode())
        val intent = Intent(context, ReminderBroadcastReceiver::class.java)
        val pending = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val alarmMgr = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        alarmMgr.cancel(pending)
        UnfoldLocalDb.getInstance(context).digestDao().deleteRemindersForItem(itemId)
    }

    fun isInQuietHours(hour: Int, quietStart: Int, quietEnd: Int): Boolean {
        if (quietStart == quietEnd) return false
        return if (quietStart < quietEnd) {
            hour in quietStart until quietEnd
        } else {
            hour >= quietStart || hour < quietEnd
        }
    }
}
