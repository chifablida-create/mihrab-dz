package com.example.data

import com.example.model.PrayerKey
import com.example.model.PrayerSchedule
import com.example.model.PrayerTimeItem
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.PI
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

object PrayerCalculator {
    private const val KAABA_LAT = 21.422487
    private const val KAABA_LNG = 39.826206
    private const val EARTH_RADIUS_KM = 6371.0

    // Algeria Ministry of Religious Affairs & Wakfs (Method 19): Fajr 18°, Isha 17°
    private const val FAJR_ANGLE = 18.0
    private const val ISHA_ANGLE = 17.0

    fun calculateQiblaBearing(lat: Double, lng: Double): Double {
        val phi1 = Math.toRadians(lat)
        val phi2 = Math.toRadians(KAABA_LAT)
        val deltaLambda = Math.toRadians(KAABA_LNG - lng)

        val y = sin(deltaLambda) * cos(phi2)
        val x = cos(phi1) * sin(phi2) - sin(phi1) * cos(phi2) * cos(deltaLambda)
        val bearing = Math.toDegrees(atan2(y, x))
        return (bearing + 360.0) % 360.0
    }

    fun distanceToKaabaKm(lat: Double, lng: Double): Double =
        distanceToPointKm(lat, lng, KAABA_LAT, KAABA_LNG)

    fun distanceToPointKm(lat1: Double, lng1: Double, lat2: Double, lng2: Double): Double {
        val dLat = Math.toRadians(lat2 - lat1)
        val dLng = Math.toRadians(lng2 - lng1)
        val a = sin(dLat / 2) * sin(dLat / 2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
            sin(dLng / 2) * sin(dLng / 2)
        val c = 2 * atan2(sqrt(a), sqrt(1 - a))
        return EARTH_RADIUS_KM * c
    }

    fun formatCoordinates(lat: Double, lng: Double, decimals: Int = 4): String {
        val latDir = if (lat >= 0) "N" else "S"
        val lngDir = if (lng >= 0) "E" else "W"
        val pattern = "%.${decimals}f° %s, %.${decimals}f° %s"
        return String.format(Locale.US, pattern, kotlin.math.abs(lat), latDir, kotlin.math.abs(lng), lngDir)
    }

    fun cardinalDirectionAr(bearingDegrees: Double): String {
        val norm = ((bearingDegrees % 360.0) + 360.0) % 360.0
        val dirs = listOf("شمال", "شمال شرق", "شرق", "جنوب شرق", "جنوب", "جنوب غرب", "غرب", "شمال غرب")
        val index = (((norm + 22.5) % 360.0) / 45.0).toInt().coerceIn(0, 7)
        return dirs[index]
    }

    fun calculateOfflineSchedule(
        latitude: Double,
        longitude: Double,
        countryCode: String = "",
        timeZoneId: String? = null,
        calendar: Calendar = Calendar.getInstance(),
    ): PrayerSchedule {
        val method = PrayerMethodResolver.resolve(countryCode, latitude, longitude)
        val tz = if (!timeZoneId.isNullOrBlank()) TimeZone.getTimeZone(timeZoneId) else calendar.timeZone
        val localCal = Calendar.getInstance(tz).apply {
            timeInMillis = calendar.timeInMillis
        }

        val year = localCal.get(Calendar.YEAR)
        val month = localCal.get(Calendar.MONTH) + 1
        val day = localCal.get(Calendar.DAY_OF_MONTH)
        val tzOffsetHours = tz.getOffset(localCal.timeInMillis) / 3_600_000.0

        val jd = julianDate(year, month, day) - longitude / (15.0 * 24.0)
        val d = jd - 2451545.0

        val g = fixAngle(357.529 + 0.98560028 * d)
        val q = fixAngle(280.459 + 0.98564736 * d)
        val l = fixAngle(q + 1.915 * sinDeg(g) + 0.020 * sinDeg(2 * g))
        val e = 23.439 - 0.00000036 * d

        val ra = fixHour(atan2Deg(cosDeg(e) * sinDeg(l), cosDeg(l)) / 15.0)
        val decl = asinDeg(sinDeg(e) * sinDeg(l))
        val eqt = q / 15.0 - ra

        val dhuhr = fixHour(12.0 + tzOffsetHours - longitude / 15.0 - eqt)
        val sunrise = dhuhr - sunHourAngle(0.833, latitude, decl) / 15.0
        val sunset = dhuhr + sunHourAngle(0.833, latitude, decl) / 15.0
        val fajr = dhuhr - sunHourAngle(method.fajrAngle, latitude, decl) / 15.0
        val isha = if (method.ishaMinutesAfterMaghrib != null) {
            sunset + (method.ishaMinutesAfterMaghrib / 60.0)
        } else {
            dhuhr + sunHourAngle(method.ishaAngle, latitude, decl) / 15.0
        }
        val asr = dhuhr + asrTimeOffset(1.0, latitude, decl)

        val rawItems = listOf(
            PrayerKey.FAJR to fajr,
            PrayerKey.SUNRISE to sunrise,
            PrayerKey.DHUHR to dhuhr,
            PrayerKey.ASR to asr,
            PrayerKey.MAGHRIB to sunset,
            PrayerKey.ISHA to isha,
        ).map { (key, hour) ->
            val mins = ((fixHour(hour) * 60.0).roundToInt()) % (24 * 60)
            PrayerTimeItem(
                key = key,
                time24 = formatMinutes(mins),
                minutesFromMidnight = mins,
            )
        }

        val marked = markNextPrayer(rawItems, localCal)
        val dateFormat = SimpleDateFormat("EEEE، d MMMM yyyy", Locale("ar"))
        dateFormat.timeZone = tz

        return PrayerSchedule(
            dateLabel = dateFormat.format(localCal.time),
            hijriDateLabel = formatApproxHijriDate(localCal),
            methodName = method.nameAr,
            prayers = marked,
            fromNetwork = false,
            timeZoneId = tz.id,
        )
    }

    fun markNextPrayer(
        items: List<PrayerTimeItem>,
        now: Calendar = Calendar.getInstance(),
    ): List<PrayerTimeItem> {
        val nowMins = now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE)
        val nextKey = items.firstOrNull { it.key.isObligatory && it.minutesFromMidnight > nowMins }?.key
            ?: PrayerKey.FAJR
        return items.map { it.copy(isNext = it.key == nextKey) }
    }

    fun parseTimeToMinutes(raw: String): Int {
        val clean = raw.trim().substringBefore(" ")
        val parts = clean.split(":")
        val h = parts.getOrNull(0)?.toIntOrNull() ?: 0
        val m = parts.getOrNull(1)?.toIntOrNull() ?: 0
        return (h * 60 + m) % (24 * 60)
    }

    fun formatMinutes(totalMinutes: Int): String {
        val norm = ((totalMinutes % 1440) + 1440) % 1440
        val h = norm / 60
        val m = norm % 60
        return String.format(Locale.US, "%02d:%02d", h, m)
    }

    fun remainingSecondsToPrayer(nextPrayer: PrayerTimeItem?, now: Calendar = Calendar.getInstance()): Long {
        if (nextPrayer == null) return 0L
        val nowSec = now.get(Calendar.HOUR_OF_DAY) * 3600L +
            now.get(Calendar.MINUTE) * 60L +
            now.get(Calendar.SECOND)
        val targetSec = nextPrayer.minutesFromMidnight * 60L
        return if (targetSec > nowSec) {
            targetSec - nowSec
        } else {
            (24 * 3600L) - nowSec + targetSec
        }
    }

    fun formatCountdown(seconds: Long): String {
        val safe = seconds.coerceAtLeast(0L)
        val h = safe / 3600
        val m = (safe % 3600) / 60
        val s = safe % 60
        return String.format(Locale.US, "%02d:%02d:%02d", h, m, s)
    }

    fun formatApproxHijriDate(calendar: Calendar): String {
        val months = listOf(
            "محرم", "صفر", "ربيع الأول", "ربيع الثاني",
            "جمادى الأولى", "جمادى الآخرة", "رجب", "شعبان",
            "رمضان", "شوال", "ذو القعدة", "ذو الحجة",
        )
        val y = calendar.get(Calendar.YEAR)
        val m = calendar.get(Calendar.MONTH) + 1
        val d = calendar.get(Calendar.DAY_OF_MONTH)
        val jd = julianDate(y, m, d).toLong()
        val l = jd - 1948440L + 10632L
        val n = (l - 1L) / 10631L
        val l2 = l - 10631L * n + 354L
        val j = ((10985L - l2) / 5316L) * ((50L * l2) / 17719L) +
            (l2 / 5670L) * ((43L * l2) / 15238L)
        val l3 = l2 - ((30L - j) / 15L) * ((17719L * j) / 50L) -
            (j / 16L) * ((15238L * j) / 43L) + 29L
        val hMonth = ((24L * l3) / 709L).toInt().coerceIn(1, 12)
        val hDay = (l3 - (709L * hMonth) / 24L).toInt().coerceIn(1, 30)
        val hYear = (30L * n + j - 30L).toInt()
        return "$hDay ${months[hMonth - 1]} $hYear هـ"
    }

    fun formatUpdatedClock(millis: Long): String {
        val sdf = SimpleDateFormat("HH:mm", Locale.US)
        sdf.timeZone = TimeZone.getDefault()
        return sdf.format(Date(millis))
    }

    private fun julianDate(year: Int, month: Int, day: Int): Double {
        var y = year
        var m = month
        if (m <= 2) {
            y -= 1
            m += 12
        }
        val a = floor(y / 100.0)
        val b = 2 - a + floor(a / 4.0)
        return floor(365.25 * (y + 4716)) + floor(30.6001 * (m + 1)) + day + b - 1524.5
    }

    private fun sunHourAngle(angleDeg: Double, latDeg: Double, declDeg: Double): Double {
        val num = -sinDeg(angleDeg) - sinDeg(latDeg) * sinDeg(declDeg)
        val den = cosDeg(latDeg) * cosDeg(declDeg)
        val ratio = (num / den).coerceIn(-1.0, 1.0)
        return Math.toDegrees(acos(ratio))
    }

    private fun asrTimeOffset(shadowFactor: Double, latDeg: Double, declDeg: Double): Double {
        val angleRad = atan(1.0 / (shadowFactor + tan(Math.toRadians(kotlin.math.abs(latDeg - declDeg)))))
        val angleDeg = Math.toDegrees(angleRad)
        val num = sinDeg(angleDeg) - sinDeg(latDeg) * sinDeg(declDeg)
        val den = cosDeg(latDeg) * cosDeg(declDeg)
        val ratio = (num / den).coerceIn(-1.0, 1.0)
        return Math.toDegrees(acos(ratio)) / 15.0
    }

    private fun fixAngle(a: Double): Double {
        var res = a % 360.0
        if (res < 0) res += 360.0
        return res
    }

    private fun fixHour(h: Double): Double {
        var res = h % 24.0
        if (res < 0) res += 24.0
        return res
    }

    private fun sinDeg(d: Double): Double = sin(d * PI / 180.0)
    private fun cosDeg(d: Double): Double = cos(d * PI / 180.0)
    private fun asinDeg(x: Double): Double = Math.toDegrees(asin(x.coerceIn(-1.0, 1.0)))
    private fun atan2Deg(y: Double, x: Double): Double = Math.toDegrees(atan2(y, x))
}
