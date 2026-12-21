package com.example.reminders

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.model.ReminderMode
import java.time.LocalTime

class ReminderBroadcastReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == ReminderScheduler.ACTION_SNOOZE) {
            val req = intent.getIntExtra(ReminderScheduler.EXTRA_REQUEST_CODE, 1001)
            val snoozeMin = intent.getIntExtra(ReminderScheduler.EXTRA_SNOOZE_MIN, 10).coerceIn(1, 120)
            val title = intent.getStringExtra(ReminderScheduler.EXTRA_TITLE) ?: "Reminder"
            val mode = intent.getStringExtra(ReminderScheduler.EXTRA_MODE) ?: ReminderMode.NORMAL.name

            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.cancel(req)

            val resend = Intent(context, ReminderBroadcastReceiver::class.java).apply {
                putExtra(ReminderScheduler.EXTRA_TITLE, title)
                putExtra(ReminderScheduler.EXTRA_BODY, "Snoozed reminder")
                putExtra(ReminderScheduler.EXTRA_MODE, mode)
                putExtra(ReminderScheduler.EXTRA_REQUEST_CODE, req)
                putExtra(ReminderScheduler.EXTRA_SNOOZE_MIN, snoozeMin)
            }
            val pi = PendingIntent.getBroadcast(
                context, req, resend,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val triggerAt = System.currentTimeMillis() + snoozeMin * 60_000L
            val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            if (ReminderScheduler.canScheduleExact(context)) {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi)
            } else {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi)
            }
            return
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }

        ReminderScheduler.ensureChannels(context)
        val req = intent.getIntExtra(ReminderScheduler.EXTRA_REQUEST_CODE, 1001)
        val title = intent.getStringExtra(ReminderScheduler.EXTRA_TITLE) ?: "UNFOLD Reminder"
        val body = intent.getStringExtra(ReminderScheduler.EXTRA_BODY) ?: "Time for your planned focus."
        val rawMode = ReminderMode.safeValueOf(intent.getStringExtra(ReminderScheduler.EXTRA_MODE))
        val quietStart = intent.getIntExtra(ReminderScheduler.EXTRA_QUIET_START, 23)
        val quietEnd = intent.getIntExtra(ReminderScheduler.EXTRA_QUIET_END, 7)

        val effectiveMode = if (ReminderScheduler.isInQuietHours(LocalTime.now().hour, quietStart, quietEnd)) {
            ReminderMode.SILENT
        } else rawMode

        if (effectiveMode == ReminderMode.NONE) return

        val openAppIntent = PendingIntent.getActivity(
            context, req,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val snoozeMin = intent.getIntExtra(ReminderScheduler.EXTRA_SNOOZE_MIN, 10)
        val snoozeIntent = PendingIntent.getBroadcast(
            context, req + 1,
            Intent(context, ReminderBroadcastReceiver::class.java).apply {
                action = ReminderScheduler.ACTION_SNOOZE
                putExtra(ReminderScheduler.EXTRA_TITLE, title)
                putExtra(ReminderScheduler.EXTRA_MODE, rawMode.name)
                putExtra(ReminderScheduler.EXTRA_REQUEST_CODE, req)
                putExtra(ReminderScheduler.EXTRA_SNOOZE_MIN, snoozeMin)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(context, ReminderScheduler.channelIdFor(effectiveMode))
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(body)
            .setAutoCancel(true)
            .setContentIntent(openAppIntent)
            .addAction(0, "Snooze ${snoozeMin}m", snoozeIntent)
            .setSilent(effectiveMode == ReminderMode.SILENT)

        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.notify(req, builder.build())
    }
}
