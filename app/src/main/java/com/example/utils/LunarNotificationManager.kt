package com.example.utils

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.abs

/**
 * Supported Lunar Event Types for Local Notifications
 */
enum class LunarEventType(val displayName: String, val emoji: String, val defaultDesc: String) {
    NEW_MOON("New Moon Conjunction", "🌑", "Astronomical conjunction marking the start of a new lunar cycle"),
    CRESCENT_HILAL("Crescent Moon (Hilal)", "🌙", "First visible crescent moon after conjunction at local sunset"),
    FIRST_QUARTER("First Quarter Moon", "🌓", "50% illuminated waxing half moon"),
    FULL_MOON("Full Moon Peak", "🌕", "100% illuminated peak lunar face with high night visibility"),
    SUPERMOON("Supermoon Event", "🌟", "Full moon occurring near lunar perigee (<360,000 km)"),
    THIRD_QUARTER("Third Quarter Moon", "🌗", "50% illuminated waning half moon"),
    CUSTOM_THRESHOLD("Custom Phase Alert", "✨", "Moon illumination reaching configured percentage threshold")
}

/**
 * Local Notification Timing Preference
 */
enum class NotificationTimingOption(val title: String, val subtitle: String) {
    AT_LOCAL_SUNSET("At Local Sunset on Event Day", "Notifies at sunset—ideal for evening Hilal crescent sightings & stargazing"),
    MORNING_9AM("Morning of Event Day (9:00 AM)", "Morning reminder in advance of tonight's lunar event"),
    EVENING_BEFORE_7PM("Evening Before Event (7:00 PM)", "Preparation alert 24 hours ahead of the lunar phase"),
    AT_EVENT_MOMENT("Exact Peak Astronomical Time", "Notifies at the exact calculated conjunction or phase alignment hour")
}

/**
 * Model representing a scheduled local lunar alert
 */
data class ScheduledLunarAlert(
    val id: String,
    val eventType: LunarEventType,
    val title: String,
    val message: String,
    val targetYear: Int,
    val targetMonth: Int,
    val targetDay: Int,
    val triggerTimestamp: Long,
    val formattedTriggerDate: String,
    val formattedTriggerTime: String,
    val phaseName: String,
    val phaseEmoji: String,
    val illuminationPercent: Double,
    val isDelivered: Boolean = false
)

/**
 * User Preferences for Lunar Notification Alerts
 */
data class LunarNotificationPreferences(
    val masterEnabled: Boolean = true,
    val newMoonEnabled: Boolean = true,
    val hilalCrescentEnabled: Boolean = true,
    val firstQuarterEnabled: Boolean = true,
    val fullMoonEnabled: Boolean = true,
    val supermoonEnabled: Boolean = true,
    val thirdQuarterEnabled: Boolean = true,
    val timingOption: NotificationTimingOption = NotificationTimingOption.AT_LOCAL_SUNSET,
    val advanceMinutes: Int = 15 // minutes before target time (e.g., 15 min before sunset)
)

/**
 * Local Notification Manager for Lunar Phases & Astronomical Events.
 * Calculates exact local events using observer coordinates and schedules precise local alarms.
 */
object LunarNotificationManager {

    private const val TAG = "LunarNotificationMgr"
    const val CHANNEL_ID = "lunar_phases_channel"
    private const val PREFS_NAME = "lunar_notification_prefs"
    private const val KEY_PREFS_JSON = "notification_preferences"
    private const val KEY_SCHEDULED_ALERTS_JSON = "scheduled_alerts_list"

    /**
     * Creates or updates the notification channel with high priority and vibration.
     */
    fun createNotificationChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Moon Phases & Hilal Sighting Alerts",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Local astronomical alerts for upcoming moon phases, Hilal crescent sightings, and supermoons based on your local time."
                enableVibration(true)
                enableLights(true)
                lightColor = android.graphics.Color.parseColor("#A5B4FC")
            }
            notificationManager.createNotificationChannel(channel)
        }
    }

    /**
     * Dispatches an immediate rich local notification to the user's notification drawer.
     */
    fun showLocalNotification(
        context: Context,
        notificationId: Int,
        title: String,
        message: String,
        targetYear: Int? = null,
        targetMonth: Int? = null,
        targetDay: Int? = null
    ) {
        createNotificationChannel(context)
        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            if (targetYear != null && targetMonth != null && targetDay != null) {
                putExtra("SELECTED_YEAR", targetYear)
                putExtra("SELECTED_MONTH", targetMonth)
                putExtra("SELECTED_DAY", targetDay)
            }
        }

        val pendingIntent = PendingIntent.getActivity(
            context,
            notificationId,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(title)
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .setColor(android.graphics.Color.parseColor("#101538"))

        try {
            notificationManager.notify(notificationId, builder.build())
            Log.d(TAG, "Successfully showed local notification: ID=$notificationId, Title=$title")
        } catch (e: SecurityException) {
            Log.e(TAG, "SecurityException: POST_NOTIFICATIONS permission not granted", e)
        }
    }

    /**
     * Calculates upcoming lunar events for the next [daysAhead] days from current local time.
     */
    fun calculateUpcomingLunarEvents(
        latitude: Double,
        longitude: Double,
        daysAhead: Int = 45,
        timingOption: NotificationTimingOption = NotificationTimingOption.AT_LOCAL_SUNSET,
        advanceMinutes: Int = 15
    ): List<ScheduledLunarAlert> {
        val results = mutableListOf<ScheduledLunarAlert>()
        val startCal = Calendar.getInstance()
        val nowMillis = System.currentTimeMillis()

        val dateFormat = SimpleDateFormat("EEE, MMM d, yyyy", Locale.getDefault())
        val timeFormat = SimpleDateFormat("h:mm a", Locale.getDefault())

        // Cache seen phases to detect peak moments
        var prevIllum = -1.0
        var prevAge = -1.0

        for (dayOffset in 0..daysAhead) {
            val evalCal = (startCal.clone() as Calendar).apply {
                add(Calendar.DAY_OF_YEAR, dayOffset)
            }
            val y = evalCal.get(Calendar.YEAR)
            val m = evalCal.get(Calendar.MONTH) + 1
            val d = evalCal.get(Calendar.DAY_OF_MONTH)

            val pos = HijriAstronomyCalculator.calculateMoonPositionAtSunset(y, m, d, latitude, longitude)
            val moonInfo = MoonPhaseCalculator.calculateMoonPhase(latitude, longitude, evalCal)
            val hDate = HijriAstronomyCalculator.getTabularHijriDate(y, m, d)

            val illum = pos.illumination.coerceIn(0.0, 100.0)
            val ageHours = pos.moonAgeHours
            val ageDays = ageHours / 24.0

            // 1. Crescent / Hilal Sighting detection (First day after conjunction when visibility is possible)
            if (pos.visibilityCode in listOf("A", "B", "C") && ageHours in 12.0..48.0 && illum in 0.8..8.0) {
                // Determine sunset time trigger
                val triggerCal = getTriggerTimeForDate(y, m, d, pos.sunsetTimeStr, timingOption, advanceMinutes)
                if (triggerCal.timeInMillis > nowMillis) {
                    val alertId = "hilal_${y}_${m}_${d}"
                    val title = "🌙 Hilal Crescent Sighting Alert"
                    val desc = "Predicted crescent visibility tonight (${hDate.day} ${hDate.monthName} ${hDate.year} AH) at sunset ${pos.sunsetTimeStr}. Sighting Class: ${pos.visibilityCode} (${pos.visibilityDescription}). Altitude: ${String.format(Locale.US, "%.1f°", pos.altitude)}."
                    results.add(
                        ScheduledLunarAlert(
                            id = alertId,
                            eventType = LunarEventType.CRESCENT_HILAL,
                            title = title,
                            message = desc,
                            targetYear = y,
                            targetMonth = m,
                            targetDay = d,
                            triggerTimestamp = triggerCal.timeInMillis,
                            formattedTriggerDate = dateFormat.format(triggerCal.time),
                            formattedTriggerTime = timeFormat.format(triggerCal.time),
                            phaseName = "Waxing Crescent (Hilal)",
                            phaseEmoji = "🌙",
                            illuminationPercent = illum
                        )
                    )
                }
            }

            // 2. New Moon Conjunction (Age < 0.8 days or Illumination < 0.5%)
            if (ageDays < 0.8 && prevAge >= 0.8 || (illum < 0.5 && dayOffset > 0)) {
                val triggerCal = getTriggerTimeForDate(y, m, d, pos.sunsetTimeStr, timingOption, advanceMinutes)
                if (triggerCal.timeInMillis > nowMillis) {
                    val alertId = "new_moon_${y}_${m}_${d}"
                    val title = "🌑 Astronomical New Moon Conjunction"
                    val desc = "New Moon conjunction occurs today (${dateFormat.format(evalCal.time)}). The lunar cycle begins. Dark skies offer peak stargazing conditions."
                    results.add(
                        ScheduledLunarAlert(
                            id = alertId,
                            eventType = LunarEventType.NEW_MOON,
                            title = title,
                            message = desc,
                            targetYear = y,
                            targetMonth = m,
                            targetDay = d,
                            triggerTimestamp = triggerCal.timeInMillis,
                            formattedTriggerDate = dateFormat.format(triggerCal.time),
                            formattedTriggerTime = timeFormat.format(triggerCal.time),
                            phaseName = "New Moon",
                            phaseEmoji = "🌑",
                            illuminationPercent = illum
                        )
                    )
                }
            }

            // 3. First Quarter Moon (Illum crosses 50% waxing)
            if (illum >= 48.0 && illum <= 58.0 && ageDays in 6.0..8.5) {
                val triggerCal = getTriggerTimeForDate(y, m, d, pos.sunsetTimeStr, timingOption, advanceMinutes)
                if (triggerCal.timeInMillis > nowMillis && results.none { it.eventType == LunarEventType.FIRST_QUARTER && abs(it.triggerTimestamp - triggerCal.timeInMillis) < 86400000L * 5 }) {
                    val alertId = "first_quarter_${y}_${m}_${d}"
                    val title = "🌓 First Quarter Moon Phase"
                    val desc = "The Moon reaches First Quarter (50% illumination) today (${dateFormat.format(evalCal.time)}). The lunar terminator provides high-contrast crater viewing through binoculars."
                    results.add(
                        ScheduledLunarAlert(
                            id = alertId,
                            eventType = LunarEventType.FIRST_QUARTER,
                            title = title,
                            message = desc,
                            targetYear = y,
                            targetMonth = m,
                            targetDay = d,
                            triggerTimestamp = triggerCal.timeInMillis,
                            formattedTriggerDate = dateFormat.format(triggerCal.time),
                            formattedTriggerTime = timeFormat.format(triggerCal.time),
                            phaseName = "First Quarter",
                            phaseEmoji = "🌓",
                            illuminationPercent = illum
                        )
                    )
                }
            }

            // 4. Full Moon & Supermoon (Illum >= 98.0% or Age 14-16 days)
            if (illum >= 98.0 && ageDays in 13.5..16.5) {
                val isSuper = moonInfo.isSupermoon || moonInfo.distanceKm < 360000.0
                val triggerCal = getTriggerTimeForDate(y, m, d, pos.sunsetTimeStr, timingOption, advanceMinutes)
                if (triggerCal.timeInMillis > nowMillis && results.none { (it.eventType == LunarEventType.FULL_MOON || it.eventType == LunarEventType.SUPERMOON) && abs(it.triggerTimestamp - triggerCal.timeInMillis) < 86400000L * 10 }) {
                    val alertId = if (isSuper) "supermoon_${y}_${m}_${d}" else "full_moon_${y}_${m}_${d}"
                    val eventType = if (isSuper) LunarEventType.SUPERMOON else LunarEventType.FULL_MOON
                    val title = if (isSuper) "🌟 Supermoon Celestial Alert!" else "🌕 Full Moon Peak Illumination"
                    val desc = if (isSuper) {
                        "Supermoon tonight! The Full Moon reaches perigee distance (${String.format(Locale.US, "%,.0f", moonInfo.distanceKm)} km), appearing up to 14% larger and 30% brighter."
                    } else {
                        "Full Moon reaches peak illumination (${String.format(Locale.US, "%.1f", illum)}%) tonight (${dateFormat.format(evalCal.time)}). Moonrise at ${moonInfo.moonriseTime}."
                    }
                    results.add(
                        ScheduledLunarAlert(
                            id = alertId,
                            eventType = eventType,
                            title = title,
                            message = desc,
                            targetYear = y,
                            targetMonth = m,
                            targetDay = d,
                            triggerTimestamp = triggerCal.timeInMillis,
                            formattedTriggerDate = dateFormat.format(triggerCal.time),
                            formattedTriggerTime = timeFormat.format(triggerCal.time),
                            phaseName = if (isSuper) "Super Full Moon" else "Full Moon",
                            phaseEmoji = if (isSuper) "🌟" else "🌕",
                            illuminationPercent = illum
                        )
                    )
                }
            }

            // 5. Third / Last Quarter Moon (Illum crosses 50% waning, age 21-23 days)
            if (illum >= 46.0 && illum <= 56.0 && ageDays in 21.0..23.5) {
                val triggerCal = getTriggerTimeForDate(y, m, d, pos.sunsetTimeStr, timingOption, advanceMinutes)
                if (triggerCal.timeInMillis > nowMillis && results.none { it.eventType == LunarEventType.THIRD_QUARTER && abs(it.triggerTimestamp - triggerCal.timeInMillis) < 86400000L * 5 }) {
                    val alertId = "third_quarter_${y}_${m}_${d}"
                    val title = "🌗 Third Quarter Moon Phase"
                    val desc = "Third Quarter (50% waning) arrives today (${dateFormat.format(evalCal.time)}). The moon rises near midnight and is prominent in morning skies."
                    results.add(
                        ScheduledLunarAlert(
                            id = alertId,
                            eventType = LunarEventType.THIRD_QUARTER,
                            title = title,
                            message = desc,
                            targetYear = y,
                            targetMonth = m,
                            targetDay = d,
                            triggerTimestamp = triggerCal.timeInMillis,
                            formattedTriggerDate = dateFormat.format(triggerCal.time),
                            formattedTriggerTime = timeFormat.format(triggerCal.time),
                            phaseName = "Third Quarter",
                            phaseEmoji = "🌗",
                            illuminationPercent = illum
                        )
                    )
                }
            }

            prevIllum = illum
            prevAge = ageDays
        }

        return results.sortedBy { it.triggerTimestamp }
    }

    /**
     * Calculates the exact Calendar timestamp for an event given date and user timing preference.
     */
    private fun getTriggerTimeForDate(
        year: Int,
        month: Int,
        day: Int,
        sunsetTimeStr: String,
        timingOption: NotificationTimingOption,
        advanceMinutes: Int
    ): Calendar {
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, month - 1)
            set(Calendar.DAY_OF_MONTH, day)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }

        when (timingOption) {
            NotificationTimingOption.AT_LOCAL_SUNSET -> {
                // Parse sunset string e.g. "18:42"
                val parts = sunsetTimeStr.split(":")
                val hour = parts.getOrNull(0)?.toIntOrNull() ?: 18
                val min = parts.getOrNull(1)?.toIntOrNull() ?: 30
                cal.set(Calendar.HOUR_OF_DAY, hour)
                cal.set(Calendar.MINUTE, min)
                cal.add(Calendar.MINUTE, -advanceMinutes)
            }
            NotificationTimingOption.MORNING_9AM -> {
                cal.set(Calendar.HOUR_OF_DAY, 9)
                cal.set(Calendar.MINUTE, 0)
            }
            NotificationTimingOption.EVENING_BEFORE_7PM -> {
                cal.add(Calendar.DAY_OF_MONTH, -1)
                cal.set(Calendar.HOUR_OF_DAY, 19)
                cal.set(Calendar.MINUTE, 0)
            }
            NotificationTimingOption.AT_EVENT_MOMENT -> {
                cal.set(Calendar.HOUR_OF_DAY, 20)
                cal.set(Calendar.MINUTE, 0)
            }
        }

        return cal
    }

    /**
     * Schedules alarms for all active upcoming lunar events matching user preferences.
     */
    fun scheduleAllAlerts(
        context: Context,
        latitude: Double,
        longitude: Double,
        preferences: LunarNotificationPreferences
    ): List<ScheduledLunarAlert> {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager

        if (!preferences.masterEnabled) {
            cancelAllScheduledAlerts(context)
            return emptyList()
        }

        // Cancel existing alarms before rescheduling
        val existingAlerts = getSavedScheduledAlerts(context)
        for (oldAlert in existingAlerts) {
            cancelSpecificAlarm(context, oldAlert)
        }

        val allUpcoming = calculateUpcomingLunarEvents(
            latitude = latitude,
            longitude = longitude,
            daysAhead = 60,
            timingOption = preferences.timingOption,
            advanceMinutes = preferences.advanceMinutes
        )

        val filtered = allUpcoming.filter { alert ->
            when (alert.eventType) {
                LunarEventType.NEW_MOON -> preferences.newMoonEnabled
                LunarEventType.CRESCENT_HILAL -> preferences.hilalCrescentEnabled
                LunarEventType.FIRST_QUARTER -> preferences.firstQuarterEnabled
                LunarEventType.FULL_MOON -> preferences.fullMoonEnabled
                LunarEventType.SUPERMOON -> preferences.supermoonEnabled
                LunarEventType.THIRD_QUARTER -> preferences.thirdQuarterEnabled
                LunarEventType.CUSTOM_THRESHOLD -> true
            }
        }

        if (alarmManager != null) {
            for (alert in filtered) {
                scheduleSpecificAlarm(context, alarmManager, alert)
            }
        }

        saveScheduledAlerts(context, filtered)
        savePreferences(context, preferences)
        Log.d(TAG, "Scheduled ${filtered.size} upcoming lunar event alarms on device.")
        return filtered
    }

    /**
     * Schedules a single alarm intent with the Android AlarmManager.
     */
    private fun scheduleSpecificAlarm(
        context: Context,
        alarmManager: AlarmManager,
        alert: ScheduledLunarAlert
    ) {
        val requestCode = getRequestCodeForAlert(alert.id)
        val intent = Intent(context, NotificationReceiver::class.java).apply {
            putExtra("title", alert.title)
            putExtra("message", alert.message)
            putExtra("notificationId", requestCode)
            putExtra("targetYear", alert.targetYear)
            putExtra("targetMonth", alert.targetMonth)
            putExtra("targetDay", alert.targetDay)
            putExtra("eventType", alert.eventType.name)
        }

        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, alert.triggerTimestamp, pendingIntent)
            } else {
                alarmManager.set(AlarmManager.RTC_WAKEUP, alert.triggerTimestamp, pendingIntent)
            }
            Log.d(TAG, "Set Alarm for ${alert.title} at ${alert.formattedTriggerDate} ${alert.formattedTriggerTime} (RC=$requestCode)")
        } catch (e: SecurityException) {
            Log.e(TAG, "Error scheduling alarm with AlarmManager", e)
        }
    }

    /**
     * Cancels an alarm for a specific scheduled alert.
     */
    private fun cancelSpecificAlarm(context: Context, alert: ScheduledLunarAlert) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val requestCode = getRequestCodeForAlert(alert.id)
        val intent = Intent(context, NotificationReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        try {
            alarmManager.cancel(pendingIntent)
        } catch (_: Exception) {}
    }

    /**
     * Cancels all scheduled alerts from the AlarmManager and clears stored list.
     */
    fun cancelAllScheduledAlerts(context: Context) {
        val saved = getSavedScheduledAlerts(context)
        for (alert in saved) {
            cancelSpecificAlarm(context, alert)
        }
        saveScheduledAlerts(context, emptyList())
        Log.d(TAG, "Cancelled all active lunar alarms.")
    }

    private fun getRequestCodeForAlert(alertId: String): Int {
        return abs(alertId.hashCode()) % 90000 + 10000
    }

    // -------------------------------------------------------------
    // Persistence Layer (SharedPreferences)
    // -------------------------------------------------------------

    fun getPreferences(context: Context): LunarNotificationPreferences {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_PREFS_JSON, null) ?: return LunarNotificationPreferences()
        return try {
            val json = JSONObject(raw)
            LunarNotificationPreferences(
                masterEnabled = json.optBoolean("masterEnabled", true),
                newMoonEnabled = json.optBoolean("newMoonEnabled", true),
                hilalCrescentEnabled = json.optBoolean("hilalCrescentEnabled", true),
                firstQuarterEnabled = json.optBoolean("firstQuarterEnabled", true),
                fullMoonEnabled = json.optBoolean("fullMoonEnabled", true),
                supermoonEnabled = json.optBoolean("supermoonEnabled", true),
                thirdQuarterEnabled = json.optBoolean("thirdQuarterEnabled", true),
                timingOption = NotificationTimingOption.valueOf(
                    json.optString("timingOption", NotificationTimingOption.AT_LOCAL_SUNSET.name)
                ),
                advanceMinutes = json.optInt("advanceMinutes", 15)
            )
        } catch (_: Exception) {
            LunarNotificationPreferences()
        }
    }

    fun savePreferences(context: Context, preferences: LunarNotificationPreferences) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val json = JSONObject().apply {
            put("masterEnabled", preferences.masterEnabled)
            put("newMoonEnabled", preferences.newMoonEnabled)
            put("hilalCrescentEnabled", preferences.hilalCrescentEnabled)
            put("firstQuarterEnabled", preferences.firstQuarterEnabled)
            put("fullMoonEnabled", preferences.fullMoonEnabled)
            put("supermoonEnabled", preferences.supermoonEnabled)
            put("thirdQuarterEnabled", preferences.thirdQuarterEnabled)
            put("timingOption", preferences.timingOption.name)
            put("advanceMinutes", preferences.advanceMinutes)
        }
        prefs.edit().putString(KEY_PREFS_JSON, json.toString()).apply()
    }

    fun getSavedScheduledAlerts(context: Context): List<ScheduledLunarAlert> {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_SCHEDULED_ALERTS_JSON, null) ?: return emptyList()
        val list = mutableListOf<ScheduledLunarAlert>()
        return try {
            val array = JSONArray(raw)
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                list.add(
                    ScheduledLunarAlert(
                        id = obj.getString("id"),
                        eventType = LunarEventType.valueOf(obj.getString("eventType")),
                        title = obj.getString("title"),
                        message = obj.getString("message"),
                        targetYear = obj.getInt("targetYear"),
                        targetMonth = obj.getInt("targetMonth"),
                        targetDay = obj.getInt("targetDay"),
                        triggerTimestamp = obj.getLong("triggerTimestamp"),
                        formattedTriggerDate = obj.getString("formattedTriggerDate"),
                        formattedTriggerTime = obj.getString("formattedTriggerTime"),
                        phaseName = obj.getString("phaseName"),
                        phaseEmoji = obj.getString("phaseEmoji"),
                        illuminationPercent = obj.getDouble("illuminationPercent"),
                        isDelivered = obj.optBoolean("isDelivered", false)
                    )
                )
            }
            list
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun saveScheduledAlerts(context: Context, alerts: List<ScheduledLunarAlert>) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val array = JSONArray()
        for (alert in alerts) {
            val obj = JSONObject().apply {
                put("id", alert.id)
                put("eventType", alert.eventType.name)
                put("title", alert.title)
                put("message", alert.message)
                put("targetYear", alert.targetYear)
                put("targetMonth", alert.targetMonth)
                put("targetDay", alert.targetDay)
                put("triggerTimestamp", alert.triggerTimestamp)
                put("formattedTriggerDate", alert.formattedTriggerDate)
                put("formattedTriggerTime", alert.formattedTriggerTime)
                put("phaseName", alert.phaseName)
                put("phaseEmoji", alert.phaseEmoji)
                put("illuminationPercent", alert.illuminationPercent)
                put("isDelivered", alert.isDelivered)
            }
            array.put(obj)
        }
        prefs.edit().putString(KEY_SCHEDULED_ALERTS_JSON, array.toString()).apply()
    }
}
