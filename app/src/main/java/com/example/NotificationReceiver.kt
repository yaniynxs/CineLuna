package com.example.utils

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import com.example.MainActivity

/**
 * BroadcastReceiver for handling scheduled AlarmManager alarms and posting local notifications
 * for Moon Phases, Hilal Crescent sightings, and Astronomical Events.
 */
class NotificationReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        try {
            if (intent.action == PrayerNotificationManager.ACTION_STOP_ATHAN) {
                Log.d("NotificationReceiver", "Received request to stop Madinah Athan playback")
                MadinahAthanPlayer.stop()
                val notifId = intent.getIntExtra("notificationId", -1)
                if (notifId != -1) {
                    val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                    nm?.cancel(notifId)
                }
                return
            }

            val isPrayerNotification = intent.getBooleanExtra(PrayerNotificationManager.EXTRA_IS_PRAYER_NOTIFICATION, false)
            if (isPrayerNotification) {
                val prayerKey = intent.getStringExtra(PrayerNotificationManager.EXTRA_PRAYER_KEY)?.take(32) ?: "Fajr"
                val prayerDisplayName = intent.getStringExtra(PrayerNotificationManager.EXTRA_PRAYER_DISPLAY_NAME)?.take(64) ?: "Prayer"
                val prayerTimeStr = intent.getStringExtra(PrayerNotificationManager.EXTRA_PRAYER_TIME_STR)?.take(16) ?: "--:--"
                val notificationId = intent.getIntExtra("notificationId", 6000)

                Log.d("NotificationReceiver", "Received prayer start broadcast: $prayerDisplayName at $prayerTimeStr")
                PrayerNotificationManager.showPrayerNotification(
                    context = context,
                    prayerKey = prayerKey,
                    prayerDisplayName = prayerDisplayName,
                    prayerTimeStr = prayerTimeStr,
                    notificationId = notificationId
                )
                return
            }

            val title = intent.getStringExtra("title")?.take(160) ?: "Lunar Phase Event Alert 🌙"
            val message = intent.getStringExtra("message")?.take(600) ?: "An upcoming moon phase event is occurring tonight in your local area."
            val notificationId = intent.getIntExtra("notificationId", NOTIFICATION_ID)
            val targetYear = if (intent.hasExtra("targetYear")) intent.getIntExtra("targetYear", 0) else null
            val targetMonth = if (intent.hasExtra("targetMonth")) intent.getIntExtra("targetMonth", 0) else null
            val targetDay = if (intent.hasExtra("targetDay")) intent.getIntExtra("targetDay", 0) else null

            Log.d("NotificationReceiver", "Received broadcast alarm. ID=$notificationId")

            LunarNotificationManager.showLocalNotification(
                context = context,
                notificationId = notificationId,
                title = title,
                message = message,
                targetYear = targetYear,
                targetMonth = targetMonth,
                targetDay = targetDay
            )
        } catch (t: Throwable) {
            Log.e("NotificationReceiver", "Guarded exception in onReceive", t)
        }
    }

    companion object {
        const val NOTIFICATION_ID = 2002
        private const val REQUEST_CODE = 4004

        fun scheduleNotification(
            context: Context,
            timeInMillis: Long,
            title: String,
            message: String
        ) {
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
            val intent = Intent(context, NotificationReceiver::class.java).apply {
                putExtra("title", title)
                putExtra("message", message)
                putExtra("notificationId", NOTIFICATION_ID)
            }

            val pendingIntent = PendingIntent.getBroadcast(
                context,
                REQUEST_CODE,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            // Cancel any previous alarms first
            try {
                alarmManager.cancel(pendingIntent)
            } catch (_: Exception) {}

            if (timeInMillis > System.currentTimeMillis()) {
                try {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                        alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, timeInMillis, pendingIntent)
                    } else {
                        alarmManager.set(AlarmManager.RTC_WAKEUP, timeInMillis, pendingIntent)
                    }
                    Log.d("NotificationReceiver", "Scheduled crescent visibility notification for: $timeInMillis")
                } catch (e: SecurityException) {
                    Log.w("NotificationReceiver", "Unable to schedule alarm", e)
                }
            } else {
                Log.d("NotificationReceiver", "Target time is in the past, not scheduling alarm")
            }
        }

        fun cancelScheduledNotification(context: Context) {
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
            val intent = Intent(context, NotificationReceiver::class.java)
            val pendingIntent = PendingIntent.getBroadcast(
                context,
                REQUEST_CODE,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            try {
                alarmManager.cancel(pendingIntent)
            } catch (_: Exception) {}
            Log.d("NotificationReceiver", "Cancelled scheduled crescent visibility notifications")
        }
    }
}
