package com.example.attention

import android.app.Notification
import android.content.ComponentName
import android.content.Context
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.example.data.local.DigestEntryEntity
import com.example.data.local.NudgeLogEntity
import com.example.data.local.UnfoldLocalDb
import com.example.domain.DateKeys
import com.example.reminders.ReminderScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import java.time.LocalTime

object AttentionPrefs {
    private const val PREF_NAME = "unfold_attention_local"
    const val KEY_PREVIEW_OPT_IN = "preview_opt_in"
    const val KEY_COOLDOWN_MIN = "cooldown_minutes"
    const val KEY_QUIET_START = "quiet_start_hour"
    const val KEY_QUIET_END = "quiet_end_hour"
    const val KEY_ACTIVE_FOCUS_TITLE = "active_focus_title"
    const val KEY_SUMMARY_STORE = "store_digest_enabled"

    fun prefs(context: Context) = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)

    fun isNotificationAccessGranted(context: Context): Boolean {
        val enabled = Settings.Secure.getString(context.contentResolver, "enabled_notification_listeners")
            ?: return false
        val flat = ComponentName(context, UnfoldNotificationListenerService::class.java).flattenToString()
        return enabled.contains(flat)
    }

    val supportedPackages = listOf(
        "com.whatsapp" to "WhatsApp",
        "com.instagram.android" to "Instagram",
        "com.google.android.youtube" to "YouTube",
        "com.discord" to "Discord",
        "org.telegram.messenger" to "Telegram",
        "com.snapchat.android" to "Snapchat"
    )
}

/**
 * Privacy-first official Android NotificationListenerService.
 * - Opt-in only via Android Notification Access settings.
 * - Processes strictly allowlisted packages on-device into Room.
 * - Metadata-only by default (no message bodies stored unless user explicitly opts in).
 * - Never uploads notification content to the cloud.
 */
class UnfoldNotificationListenerService : NotificationListenerService() {
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        val notif = sbn ?: return
        val pkg = notif.packageName ?: return
        if (pkg == packageName) return

        val prefs = AttentionPrefs.prefs(this)
        val quietStart = prefs.getInt(AttentionPrefs.KEY_QUIET_START, 23)
        val quietEnd = prefs.getInt(AttentionPrefs.KEY_QUIET_END, 7)
        if (ReminderScheduler.isInQuietHours(LocalTime.now().hour, quietStart, quietEnd)) return

        val storeDigest = prefs.getBoolean(AttentionPrefs.KEY_SUMMARY_STORE, true)
        val previewOptIn = prefs.getBoolean(AttentionPrefs.KEY_PREVIEW_OPT_IN, false)
        val cooldownMin = prefs.getInt(AttentionPrefs.KEY_COOLDOWN_MIN, 20).coerceIn(5, 180)
        val activeFocus = prefs.getString(AttentionPrefs.KEY_ACTIVE_FOCUS_TITLE, "").orEmpty()

        serviceScope.launch {
            val dao = UnfoldLocalDb.getInstance(applicationContext).digestDao()
            val rule = dao.getRule(pkg) ?: return@launch
            if (!rule.monitored) return@launch

            val category = notif.notification.category ?: "social"
            val snippet = if (previewOptIn) {
                notif.notification.extras?.getCharSequence(Notification.EXTRA_TEXT)
                    ?.toString()?.take(100).orEmpty()
            } else {
                ""
            }

            if (storeDigest) {
                dao.insertEntry(
                    DigestEntryEntity(
                        packageName = pkg,
                        appLabel = rule.appLabel,
                        category = category,
                        snippet = snippet,
                        dateKey = DateKeys.today()
                    )
                )
            }

            if (activeFocus.isNotBlank() && rule.focusOnlyNudge) {
                val lastNudge = dao.getLastNudgeTimestamp() ?: 0L
                val elapsedMs = System.currentTimeMillis() - lastNudge
                if (elapsedMs >= cooldownMin * 60_000L) {
                    dao.insertNudge(
                        NudgeLogEntity(
                            packageName = pkg,
                            message = "You planned to focus on \"$activeFocus\". Want to return when ready?"
                        )
                    )
                }
            }
        }
    }

    override fun onDestroy() {
        serviceScope.cancel()
        super.onDestroy()
    }
}
