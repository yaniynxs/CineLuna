package com.example.utils

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.abs

/**
 * Supported Individual Prayers for Start-Time Notifications
 */
enum class PrayerType(
    val key: String,
    val displayName: String,
    val arabicName: String,
    val iconEmoji: String,
    val requestCode: Int,
    val notificationId: Int,
    val description: String
) {
    FAJR("Fajr", "Fajr (Subuh)", "صلاة الفجر", "🌄", 5001, 6001, "Dawn prayer before sunrise"),
    DHUHR("Dhuhr", "Dhuhr (Dzuhur)", "صلاة الظهر", "☀️", 5002, 6002, "Midday prayer after sun passes zenith"),
    ASR("Asr", "Asr (Ashar)", "صلاة العصر", "🌤️", 5003, 6003, "Afternoon prayer"),
    MAGHRIB("Maghrib", "Maghrib (Sunset)", "صلاة المغرب", "🌇", 5004, 6004, "Sunset prayer & time to break fast"),
    ISHA("Isha", "Isha (Isya)", "صلاة العشاء", "🌌", 5005, 6005, "Night prayer after twilight disappears"),
    IMSAK("Imsak", "Imsak (Fast Prep)", "الإمساك", "🌙", 5006, 6006, "Fast preparation (10m before Fajr)"),
    SUNRISE("Sunrise", "Sunrise (Shuruq)", "الشروق", "🌅", 5007, 6007, "Solar emergence (Fajr time boundary)");

    companion object {
        fun fromKey(key: String): PrayerType {
            return values().firstOrNull { it.key.equals(key, ignoreCase = true) } ?: FAJR
        }
    }
}

/**
 * Audio / Vibration Alert Styles for Prayer Notifications
 */
enum class PrayerSoundMode(val title: String, val subtitle: String) {
    MADINAH_ATHAN("Madinah Mosque Athan (Authentic Voice)", "Al-Masjid an-Nabawi (The Prophet's Mosque) authentic call to prayer"),
    ADHAN_BELL("Melodic Chime & Vibration", "Plays an uplifting chime alert with haptic vibration"),
    SYSTEM_DEFAULT("System Alarm Sound", "Uses standard system notification ringtone"),
    VIBRATE_ONLY("Vibrate Only", "Discreet haptic pulses without audio"),
    SILENT("Silent Heads-up Banner", "Delivers visual notification silently")
}

/**
 * User Preferences for Prayer Start Notifications
 */
data class PrayerNotificationPreferences(
    val masterEnabled: Boolean = true,
    val fajrEnabled: Boolean = true,
    val dhuhrEnabled: Boolean = true,
    val asrEnabled: Boolean = true,
    val maghribEnabled: Boolean = true,
    val ishaEnabled: Boolean = true,
    val imsakEnabled: Boolean = false,
    val sunriseEnabled: Boolean = false,
    val advanceMinutes: Int = 0, // 0 = exact start time, 5, 10, 15 min before
    val soundMode: PrayerSoundMode = PrayerSoundMode.MADINAH_ATHAN
) {
    fun isPrayerEnabled(type: PrayerType): Boolean {
        if (!masterEnabled) return false
        return when (type) {
            PrayerType.FAJR -> fajrEnabled
            PrayerType.DHUHR -> dhuhrEnabled
            PrayerType.ASR -> asrEnabled
            PrayerType.MAGHRIB -> maghribEnabled
            PrayerType.ISHA -> ishaEnabled
            PrayerType.IMSAK -> imsakEnabled
            PrayerType.SUNRISE -> sunriseEnabled
        }
    }

    fun copyWithToggle(type: PrayerType, enabled: Boolean): PrayerNotificationPreferences {
        return when (type) {
            PrayerType.FAJR -> copy(fajrEnabled = enabled)
            PrayerType.DHUHR -> copy(dhuhrEnabled = enabled)
            PrayerType.ASR -> copy(asrEnabled = enabled)
            PrayerType.MAGHRIB -> copy(maghribEnabled = enabled)
            PrayerType.ISHA -> copy(ishaEnabled = enabled)
            PrayerType.IMSAK -> copy(imsakEnabled = enabled)
            PrayerType.SUNRISE -> copy(sunriseEnabled = enabled)
        }
    }
}

/**
 * Scheduled Prayer Alert Item Information
 */
data class ScheduledPrayerItem(
    val prayerType: PrayerType,
    val timeFormatted: String,
    val triggerTimestamp: Long,
    val formattedTriggerDate: String,
    val formattedTriggerTime: String,
    val isToday: Boolean,
    val isEnabled: Boolean,
    val timeRemainingFormatted: String
)

/**
 * High-Reliability Local Notification Manager for Islamic Prayer Start Times.
 * Schedules exact alarms via Android AlarmManager with heads-up notifications,
 * custom prayer messages, Islamic quotes, and distinct per-prayer toggles.
 */
object PrayerNotificationManager {

    private const val TAG = "PrayerNotifManager"
    const val PRAYER_CHANNEL_ID = "prayer_times_channel"
    const val PRAYER_ATHAN_CHANNEL_ID = "prayer_madinah_athan_channel_v3"
    const val PRAYER_VIBRATE_CHANNEL_ID = "prayer_vibrate_only_channel_v1"
    const val PRAYER_SILENT_CHANNEL_ID = "prayer_silent_channel_v1"
    private const val PREFS_NAME = "prayer_notification_prefs"
    private const val KEY_PREFS_JSON = "prayer_notification_config"

    const val EXTRA_IS_PRAYER_NOTIFICATION = "isPrayerNotification"
    const val EXTRA_PRAYER_KEY = "prayerKey"
    const val EXTRA_PRAYER_DISPLAY_NAME = "prayerDisplayName"
    const val EXTRA_PRAYER_TIME_STR = "prayerTimeStr"
    const val ACTION_STOP_ATHAN = "com.example.cineluna.ACTION_STOP_ATHAN"

    /**
     * Initializes the High-Priority Prayer Notification Channels.
     */
    fun createNotificationChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return

            val defaultSoundUri: Uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            val audioAttributes = AudioAttributes.Builder()
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .setUsage(AudioAttributes.USAGE_NOTIFICATION_RINGTONE)
                .build()

            // 1. Standard Melodic Chime Channel
            val standardChannel = NotificationChannel(
                PRAYER_CHANNEL_ID,
                "Prayer Times & Chime Reminders",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Real-time notifications when prayer times start."
                enableVibration(true)
                vibrationPattern = longArrayOf(0, 400, 200, 400, 200, 600)
                enableLights(true)
                lightColor = android.graphics.Color.parseColor("#F59E0B")
                setSound(defaultSoundUri, audioAttributes)
            }
            notificationManager.createNotificationChannel(standardChannel)

            // 2. Authentic Madinah Mosque Athan Channel (silent channel audio so MadinahAthanPlayer plays cleanly without double echo)
            val athanChannel = NotificationChannel(
                PRAYER_ATHAN_CHANNEL_ID,
                "Madinah Mosque Athan Alert (Al-Masjid an-Nabawi)",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Authentic call to prayer from the Prophet's Mosque in Madinah (Al-Masjid an-Nabawi) when prayer time begins."
                enableVibration(true)
                vibrationPattern = longArrayOf(0, 500, 300, 500, 300, 700)
                enableLights(true)
                lightColor = android.graphics.Color.parseColor("#10B981") // Emerald Green
                setSound(null, null)
            }
            notificationManager.createNotificationChannel(athanChannel)

            // 3. Vibrate-Only Channel
            val vibrateChannel = NotificationChannel(
                PRAYER_VIBRATE_CHANNEL_ID,
                "Prayer Vibrate-Only Reminders",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Discreet haptic vibration reminders for prayer times without audio."
                enableVibration(true)
                vibrationPattern = longArrayOf(0, 500, 200, 500)
                setSound(null, null)
            }
            notificationManager.createNotificationChannel(vibrateChannel)

            // 4. Silent Visual Banner Channel
            val silentChannel = NotificationChannel(
                PRAYER_SILENT_CHANNEL_ID,
                "Prayer Silent Banners",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Silent visual notifications for prayer times."
                enableVibration(false)
                setSound(null, null)
            }
            notificationManager.createNotificationChannel(silentChannel)
        }
    }

    /**
     * Dispatches an immediate rich prayer start notification to the device status drawer.
     */
    fun showPrayerNotification(
        context: Context,
        prayerKey: String,
        prayerDisplayName: String,
        prayerTimeStr: String,
        notificationId: Int
    ) {
        createNotificationChannel(context)
        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        val prayerType = PrayerType.fromKey(prayerKey)
        val prefs = getPreferences(context)

        val quranQuotes = mapOf(
            PrayerType.FAJR to "“Indeed, the recitation of dawn is ever witnessed.” (Surah Al-Isra 17:78)",
            PrayerType.DHUHR to "“Establish prayer at the decline of the sun...” (Surah Al-Isra 17:78)",
            PrayerType.ASR to "“Maintain with care the prayers and [in particular] the middle prayer...” (Surah Al-Baqarah 2:238)",
            PrayerType.MAGHRIB to "“And establish prayer at the two ends of the day...” (Surah Hud 11:114)",
            PrayerType.ISHA to "“And [in] part of the night, exalt Him and after prostration.” (Surah Qaf 50:40)",
            PrayerType.IMSAK to "“Eat and drink until the white thread of dawn becomes distinct to you...” (Surah Al-Baqarah 2:187)",
            PrayerType.SUNRISE to "“The sun has risen. Remember Allah with morning supplications.”"
        )

        val title = "${prayerType.iconEmoji} Time for ${prayerType.displayName} Prayer (${prayerType.arabicName})"
        val subtitleSource = if (prefs.soundMode == PrayerSoundMode.MADINAH_ATHAN) {
            "🕌 Athan: Al-Masjid an-Nabawi (Madinah Mosque)"
        } else {
            "Islamic Prayer Time • $prayerTimeStr"
        }
        val message = "It is now $prayerTimeStr. The time for ${prayerType.displayName} has started.\n${quranQuotes[prayerType] ?: "Time to fulfill your prayer."}"

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("NAVIGATE_TAB", "prayer")
            putExtra("HIGHLIGHT_PRAYER", prayerType.key)
        }

        val pendingIntent = PendingIntent.getActivity(
            context,
            notificationId,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val channelId = when (prefs.soundMode) {
            PrayerSoundMode.MADINAH_ATHAN -> PRAYER_ATHAN_CHANNEL_ID
            PrayerSoundMode.VIBRATE_ONLY -> PRAYER_VIBRATE_CHANNEL_ID
            PrayerSoundMode.SILENT -> PRAYER_SILENT_CHANNEL_ID
            PrayerSoundMode.ADHAN_BELL,
            PrayerSoundMode.SYSTEM_DEFAULT -> PRAYER_CHANNEL_ID
        }

        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle(title)
            .setContentText("It is now $prayerTimeStr. Time for ${prayerType.displayName}.")
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .setBigContentTitle(title)
                    .bigText(message)
                    .setSummaryText(subtitleSource)
            )
            .setPriority(
                if (prefs.soundMode == PrayerSoundMode.SILENT) NotificationCompat.PRIORITY_LOW
                else NotificationCompat.PRIORITY_HIGH
            )
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)

        // Stop Action Intent for notification drawer
        val stopIntent = Intent(context, NotificationReceiver::class.java).apply {
            action = ACTION_STOP_ATHAN
            putExtra("notificationId", notificationId)
        }
        val stopPendingIntent = PendingIntent.getBroadcast(
            context,
            notificationId + 8000,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        when (prefs.soundMode) {
            PrayerSoundMode.MADINAH_ATHAN -> {
                builder.setSound(null)
                builder.setVibrate(longArrayOf(0, 400, 200, 400, 200, 600))
                builder.addAction(
                    android.R.drawable.ic_media_pause,
                    "Stop Athan",
                    stopPendingIntent
                )
                // Trigger full authentic Madinah Mosque Athan media playback with safe lifecycle management
                MadinahAthanPlayer.play(context, prayerType.displayName)
            }
            PrayerSoundMode.VIBRATE_ONLY -> {
                builder.setVibrate(longArrayOf(0, 500, 200, 500))
                builder.setSound(null)
            }
            PrayerSoundMode.SILENT -> {
                builder.setSilent(true)
            }
            PrayerSoundMode.ADHAN_BELL,
            PrayerSoundMode.SYSTEM_DEFAULT -> {
                val soundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
                builder.setSound(soundUri)
                builder.setVibrate(longArrayOf(0, 400, 200, 400, 200, 600))
            }
        }

        try {
            notificationManager.notify(notificationId, builder.build())
            Log.d(TAG, "Delivered start notification for prayer: ${prayerType.displayName} at $prayerTimeStr with sound mode: ${prefs.soundMode}")
        } catch (e: SecurityException) {
            Log.e(TAG, "SecurityException: POST_NOTIFICATIONS permission not granted", e)
        }
    }

    /**
     * Calculates upcoming scheduled prayer notification items.
     */
    fun calculateScheduledPrayerItems(
        prayerTimes: PrayerTimeCalculator.PrayerTimes?,
        prefs: PrayerNotificationPreferences
    ): List<ScheduledPrayerItem> {
        if (prayerTimes == null) return emptyList()

        val items = mutableListOf<ScheduledPrayerItem>()
        val nowMillis = System.currentTimeMillis()
        val cal = Calendar.getInstance()

        val prayers = listOf(
            PrayerType.IMSAK to prayerTimes.imsak,
            PrayerType.FAJR to prayerTimes.fajr,
            PrayerType.SUNRISE to prayerTimes.sunrise,
            PrayerType.DHUHR to prayerTimes.dhuhr,
            PrayerType.ASR to prayerTimes.asr,
            PrayerType.MAGHRIB to prayerTimes.maghrib,
            PrayerType.ISHA to prayerTimes.isha
        )

        val dateFormat = SimpleDateFormat("EEE, MMM d", Locale.US)
        val timeFormat = SimpleDateFormat("HH:mm", Locale.US)

        for ((type, timeStr) in prayers) {
            val isEnabled = prefs.isPrayerEnabled(type)
            val timeParts = timeStr.split(":")
            if (timeParts.size < 2) continue

            val hour = timeParts[0].toIntOrNull() ?: 0
            val minute = timeParts[1].toIntOrNull() ?: 0

            // Check target timestamp today
            val todayCal = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, hour)
                set(Calendar.MINUTE, minute)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
                // subtract advance minutes
                if (prefs.advanceMinutes > 0) {
                    add(Calendar.MINUTE, -prefs.advanceMinutes)
                }
            }

            var targetMillis = todayCal.timeInMillis
            var isToday = true

            // If time already passed today, target tomorrow's prayer
            if (targetMillis <= nowMillis) {
                todayCal.add(Calendar.DAY_OF_YEAR, 1)
                targetMillis = todayCal.timeInMillis
                isToday = false
            }

            val diffMillis = targetMillis - nowMillis
            val diffSec = (diffMillis / 1000).coerceAtLeast(0)
            val diffHours = diffSec / 3600
            val diffMins = (diffSec % 3600) / 60
            val diffSecs = diffSec % 60

            val remainingStr = if (diffHours > 0) {
                String.format(Locale.US, "%02dh %02dm", diffHours, diffMins)
            } else {
                String.format(Locale.US, "%02dm %02ds", diffMins, diffSecs)
            }

            items.add(
                ScheduledPrayerItem(
                    prayerType = type,
                    timeFormatted = timeStr,
                    triggerTimestamp = targetMillis,
                    formattedTriggerDate = dateFormat.format(Date(targetMillis)),
                    formattedTriggerTime = timeFormat.format(Date(targetMillis)),
                    isToday = isToday,
                    isEnabled = isEnabled,
                    timeRemainingFormatted = remainingStr
                )
            )
        }

        return items
    }

    /**
     * Schedules exact AlarmManager alarms for all enabled prayer start times.
     */
    fun scheduleAllPrayerNotifications(
        context: Context,
        prayerTimes: PrayerTimeCalculator.PrayerTimes?
    ) {
        val prefs = getPreferences(context)
        if (!prefs.masterEnabled || prayerTimes == null) {
            cancelAllPrayerNotifications(context)
            return
        }

        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val scheduledItems = calculateScheduledPrayerItems(prayerTimes, prefs)

        for (item in scheduledItems) {
            val type = item.prayerType
            val isEnabled = item.isEnabled

            val intent = Intent(context, NotificationReceiver::class.java).apply {
                putExtra(EXTRA_IS_PRAYER_NOTIFICATION, true)
                putExtra(EXTRA_PRAYER_KEY, type.key)
                putExtra(EXTRA_PRAYER_DISPLAY_NAME, type.displayName)
                putExtra(EXTRA_PRAYER_TIME_STR, item.timeFormatted)
                putExtra("notificationId", type.notificationId)
                putExtra("title", "${type.iconEmoji} Time for ${type.displayName} Prayer (${type.arabicName})")
                putExtra("message", "It is now ${item.timeFormatted}. The time for ${type.displayName} has started.")
            }

            val pendingIntent = PendingIntent.getBroadcast(
                context,
                type.requestCode,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            // Cancel any old alarm first
            try {
                alarmManager.cancel(pendingIntent)
            } catch (_: Exception) {}

            if (isEnabled && item.triggerTimestamp > System.currentTimeMillis()) {
                try {
                    val canUseExact = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        alarmManager.canScheduleExactAlarms()
                    } else {
                        true
                    }
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && canUseExact) {
                        alarmManager.setExactAndAllowWhileIdle(
                            AlarmManager.RTC_WAKEUP,
                            item.triggerTimestamp,
                            pendingIntent
                        )
                    } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                        alarmManager.setAndAllowWhileIdle(
                            AlarmManager.RTC_WAKEUP,
                            item.triggerTimestamp,
                            pendingIntent
                        )
                    } else {
                        alarmManager.set(
                            AlarmManager.RTC_WAKEUP,
                            item.triggerTimestamp,
                            pendingIntent
                        )
                    }
                    Log.d(TAG, "Scheduled alarm for ${type.displayName} (exact=$canUseExact) at ${item.formattedTriggerDate} ${item.formattedTriggerTime}")
                } catch (e: SecurityException) {
                    // Fallback if SCHEDULE_EXACT_ALARM permission is restricted on device
                    try {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                            alarmManager.setAndAllowWhileIdle(
                                AlarmManager.RTC_WAKEUP,
                                item.triggerTimestamp,
                                pendingIntent
                            )
                        } else {
                            alarmManager.set(
                                AlarmManager.RTC_WAKEUP,
                                item.triggerTimestamp,
                                pendingIntent
                            )
                        }
                    } catch (_: Exception) {}
                    Log.w(TAG, "Exact alarm permission restricted, used inexact Doze fallback for ${type.displayName}")
                }
            } else {
                Log.d(TAG, "Disabled/Skipped alarm for ${type.displayName}")
            }
        }
    }

    /**
     * Cancels all scheduled prayer start alarms from the AlarmManager.
     */
    fun cancelAllPrayerNotifications(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        for (type in PrayerType.values()) {
            val intent = Intent(context, NotificationReceiver::class.java)
            val pendingIntent = PendingIntent.getBroadcast(
                context,
                type.requestCode,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            try {
                alarmManager.cancel(pendingIntent)
            } catch (_: Exception) {}
        }
        Log.d(TAG, "Cancelled all active prayer start alarms.")
    }

    /**
     * Triggers an immediate test notification for the user to preview.
     */
    fun triggerTestPrayerNotification(context: Context, prayerType: PrayerType = PrayerType.FAJR) {
        val timeNow = SimpleDateFormat("HH:mm", Locale.US).format(Date())
        showPrayerNotification(
            context = context,
            prayerKey = prayerType.key,
            prayerDisplayName = prayerType.displayName,
            prayerTimeStr = timeNow,
            notificationId = prayerType.notificationId
        )
    }

    // -------------------------------------------------------------
    // Persistence Layer (SharedPreferences)
    // -------------------------------------------------------------

    fun getPreferences(context: Context): PrayerNotificationPreferences {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_PREFS_JSON, null) ?: return PrayerNotificationPreferences()
        return try {
            val json = JSONObject(raw)
            PrayerNotificationPreferences(
                masterEnabled = json.optBoolean("masterEnabled", true),
                fajrEnabled = json.optBoolean("fajrEnabled", true),
                dhuhrEnabled = json.optBoolean("dhuhrEnabled", true),
                asrEnabled = json.optBoolean("asrEnabled", true),
                maghribEnabled = json.optBoolean("maghribEnabled", true),
                ishaEnabled = json.optBoolean("ishaEnabled", true),
                imsakEnabled = json.optBoolean("imsakEnabled", false),
                sunriseEnabled = json.optBoolean("sunriseEnabled", false),
                advanceMinutes = json.optInt("advanceMinutes", 0),
                soundMode = try {
                    PrayerSoundMode.valueOf(
                        json.optString("soundMode", PrayerSoundMode.MADINAH_ATHAN.name)
                    )
                } catch (e: Exception) {
                    PrayerSoundMode.MADINAH_ATHAN
                }
            )
        } catch (e: Exception) {
            PrayerNotificationPreferences()
        }
    }

    fun savePreferences(context: Context, preferences: PrayerNotificationPreferences) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val json = JSONObject().apply {
            put("masterEnabled", preferences.masterEnabled)
            put("fajrEnabled", preferences.fajrEnabled)
            put("dhuhrEnabled", preferences.dhuhrEnabled)
            put("asrEnabled", preferences.asrEnabled)
            put("maghribEnabled", preferences.maghribEnabled)
            put("ishaEnabled", preferences.ishaEnabled)
            put("imsakEnabled", preferences.imsakEnabled)
            put("sunriseEnabled", preferences.sunriseEnabled)
            put("advanceMinutes", preferences.advanceMinutes)
            put("soundMode", preferences.soundMode.name)
        }
        prefs.edit().putString(KEY_PREFS_JSON, json.toString()).apply()
    }
}
