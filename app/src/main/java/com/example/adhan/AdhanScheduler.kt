package com.example.adhan

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.example.model.PrayerKey
import com.example.model.PrayerSchedule
import java.util.Calendar
import java.util.TimeZone

object AdhanScheduler {
    const val ACTION_TRIGGER_ADHAN = "com.example.adhan.TRIGGER_ADHAN"
    const val ACTION_STOP_ADHAN = "com.example.adhan.STOP_ADHAN"
    const val EXTRA_PRAYER_KEY = "extra_prayer_key"
    const val EXTRA_PRAYER_TIME = "extra_prayer_time"
    const val EXTRA_CITY_NAME = "extra_city_name"
    const val EXTRA_TIMEZONE_ID = "extra_timezone_id"
    const val EXTRA_MUEZZIN_ID = "extra_muezzin_id"

    private const val PREFS_NAME = "adhan_alarm_snapshot"
    private const val KEY_ENABLED = "enabled"
    private const val KEY_CITY = "city_name"
    private const val KEY_TZ = "tz_id"
    private const val KEY_MUEZZIN = "muezzin_id"
    private const val KEY_PRAYERS_SET = "enabled_prayers"

    fun scheduleForLocation(
        context: Context,
        schedule: PrayerSchedule,
        cityName: String,
        adhanEnabled: Boolean,
        enabledPrayers: Set<String>,
        muezzinId: String,
    ) {
        // Persist snapshot so BootReceiver and AdhanReceiver can reschedule accurately
        saveSnapshot(context, schedule, cityName, adhanEnabled, enabledPrayers, muezzinId)

        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        cancelAll(context, alarmManager)

        if (!adhanEnabled) return

        val tz = TimeZone.getTimeZone(schedule.timeZoneId)
        val nowMillis = System.currentTimeMillis()

        schedule.prayers
            .filter { it.key.isObligatory && it.key.name in enabledPrayers }
            .forEach { prayer ->
                val triggerAt = computeNextTriggerMillis(
                    minutesFromMidnight = prayer.minutesFromMidnight,
                    timeZone = tz,
                    nowMillis = nowMillis,
                )
                scheduleSingleAlarm(
                    context = context,
                    alarmManager = alarmManager,
                    prayerKey = prayer.key,
                    prayerTime24 = prayer.time24,
                    cityName = cityName,
                    timeZoneId = tz.id,
                    muezzinId = muezzinId,
                    triggerAtMillis = triggerAt,
                )
            }
    }

    fun rescheduleFromSnapshot(context: Context) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (!prefs.getBoolean(KEY_ENABLED, false)) return

        val city = prefs.getString(KEY_CITY, "") ?: ""
        val tzId = prefs.getString(KEY_TZ, TimeZone.getDefault().id) ?: TimeZone.getDefault().id
        val muezzinId = prefs.getString(KEY_MUEZZIN, "makkah") ?: "makkah"
        val enabledSet = prefs.getStringSet(KEY_PRAYERS_SET, emptySet()).orEmpty()
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val tz = TimeZone.getTimeZone(tzId)
        val nowMillis = System.currentTimeMillis()

        PrayerKey.entries
            .filter { it.isObligatory && it.name in enabledSet }
            .forEach { key ->
                val mins = prefs.getInt("mins_${key.name}", -1)
                val time24 = prefs.getString("time_${key.name}", "") ?: ""
                if (mins >= 0) {
                    val triggerAt = computeNextTriggerMillis(mins, tz, nowMillis)
                    scheduleSingleAlarm(
                        context = context,
                        alarmManager = alarmManager,
                        prayerKey = key,
                        prayerTime24 = time24,
                        cityName = city,
                        timeZoneId = tz.id,
                        muezzinId = muezzinId,
                        triggerAtMillis = triggerAt,
                    )
                }
            }
    }

    fun cancelAll(context: Context, alarmManager: AlarmManager? = null) {
        val manager = alarmManager ?: (context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager) ?: return
        PrayerKey.entries.filter { it.isObligatory }.forEach { key ->
            val pi = createPendingIntent(
                context = context,
                prayerKey = key,
                prayerTime24 = "",
                cityName = "",
                timeZoneId = "",
                muezzinId = "",
                flags = PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE,
            )
            if (pi != null) {
                manager.cancel(pi)
                pi.cancel()
            }
        }
    }

    fun computeNextTriggerMillis(
        minutesFromMidnight: Int,
        timeZone: TimeZone,
        nowMillis: Long,
    ): Long {
        val hour = (minutesFromMidnight / 60).coerceIn(0, 23)
        val minute = (minutesFromMidnight % 60).coerceIn(0, 59)

        val cal = Calendar.getInstance(timeZone).apply {
            timeInMillis = nowMillis
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        // If time already passed (or is within 5 seconds) in this country's timezone, schedule for tomorrow
        if (cal.timeInMillis <= nowMillis + 5_000L) {
            cal.add(Calendar.DAY_OF_YEAR, 1)
        }
        return cal.timeInMillis
    }

    private fun scheduleSingleAlarm(
        context: Context,
        alarmManager: AlarmManager,
        prayerKey: PrayerKey,
        prayerTime24: String,
        cityName: String,
        timeZoneId: String,
        muezzinId: String,
        triggerAtMillis: Long,
    ) {
        val pi = createPendingIntent(
            context = context,
            prayerKey = prayerKey,
            prayerTime24 = prayerTime24,
            cityName = cityName,
            timeZoneId = timeZoneId,
            muezzinId = muezzinId,
            flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        ) ?: return

        try {
            val canUseExact = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                alarmManager.canScheduleExactAlarms()
            } else {
                true
            }
            if (canUseExact) {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
            } else {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
            }
        } catch (_: SecurityException) {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
        }
    }

    private fun createPendingIntent(
        context: Context,
        prayerKey: PrayerKey,
        prayerTime24: String,
        cityName: String,
        timeZoneId: String,
        muezzinId: String,
        flags: Int,
    ): PendingIntent? {
        val intent = Intent(context, AdhanReceiver::class.java).apply {
            action = ACTION_TRIGGER_ADHAN
            putExtra(EXTRA_PRAYER_KEY, prayerKey.name)
            putExtra(EXTRA_PRAYER_TIME, prayerTime24)
            putExtra(EXTRA_CITY_NAME, cityName)
            putExtra(EXTRA_TIMEZONE_ID, timeZoneId)
            putExtra(EXTRA_MUEZZIN_ID, muezzinId)
        }
        return PendingIntent.getBroadcast(context, 4000 + prayerKey.ordinal, intent, flags)
    }

    private fun saveSnapshot(
        context: Context,
        schedule: PrayerSchedule,
        cityName: String,
        adhanEnabled: Boolean,
        enabledPrayers: Set<String>,
        muezzinId: String,
    ) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().apply {
            putBoolean(KEY_ENABLED, adhanEnabled)
            putString(KEY_CITY, cityName)
            putString(KEY_TZ, schedule.timeZoneId)
            putString(KEY_MUEZZIN, muezzinId)
            putStringSet(KEY_PRAYERS_SET, enabledPrayers)
            schedule.prayers.filter { it.key.isObligatory }.forEach { item ->
                putInt("mins_${item.key.name}", item.minutesFromMidnight)
                putString("time_${item.key.name}", item.time24)
            }
            apply()
        }
    }
}
