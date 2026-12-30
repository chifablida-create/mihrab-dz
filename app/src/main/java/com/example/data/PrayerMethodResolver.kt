package com.example.data

import com.example.model.PrayerCalculationMethod

object PrayerMethodResolver {

    val ALGERIA = PrayerCalculationMethod(
        apiMethodId = 19,
        nameAr = "وزارة الشؤون الدينية والأوقاف (الجزائر)",
        fajrAngle = 18.0,
        ishaAngle = 17.0,
    )

    val MOROCCO = PrayerCalculationMethod(
        apiMethodId = 21,
        nameAr = "وزارة الأوقاف والشؤون الإسلامية (المغرب)",
        fajrAngle = 19.0,
        ishaAngle = 17.0,
    )

    val TUNISIA = PrayerCalculationMethod(
        apiMethodId = 18,
        nameAr = "طريقة الحساب التونسية",
        fajrAngle = 18.0,
        ishaAngle = 18.0,
    )

    val EGYPT = PrayerCalculationMethod(
        apiMethodId = 5,
        nameAr = "الهيئة المصرية العامة للمساحة",
        fajrAngle = 19.5,
        ishaAngle = 17.5,
    )

    val UMM_AL_QURA = PrayerCalculationMethod(
        apiMethodId = 4,
        nameAr = "تقويم أم القرى (مكة المكرمة)",
        fajrAngle = 18.5,
        ishaAngle = 0.0,
        ishaMinutesAfterMaghrib = 90,
    )

    val TURKEY = PrayerCalculationMethod(
        apiMethodId = 13,
        nameAr = "رئاسة الشؤون الدينية (تركيا)",
        fajrAngle = 18.0,
        ishaAngle = 17.0,
    )

    val FRANCE = PrayerCalculationMethod(
        apiMethodId = 12,
        nameAr = "اتحاد المنظمات الإسلامية (فرنسا)",
        fajrAngle = 12.0,
        ishaAngle = 12.0,
    )

    val ISNA = PrayerCalculationMethod(
        apiMethodId = 2,
        nameAr = "الجمعية الإسلامية لأمريكا الشمالية (ISNA)",
        fajrAngle = 15.0,
        ishaAngle = 15.0,
    )

    val UAE = PrayerCalculationMethod(
        apiMethodId = 16,
        nameAr = "طريقة دبي (الإمارات)",
        fajrAngle = 18.2,
        ishaAngle = 18.2,
    )

    val QATAR = PrayerCalculationMethod(
        apiMethodId = 10,
        nameAr = "تقويم قطر",
        fajrAngle = 18.0,
        ishaAngle = 0.0,
        ishaMinutesAfterMaghrib = 90,
    )

    val KUWAIT = PrayerCalculationMethod(
        apiMethodId = 9,
        nameAr = "طريقة الكويت",
        fajrAngle = 18.0,
        ishaAngle = 17.5,
    )

    val KARACHI = PrayerCalculationMethod(
        apiMethodId = 1,
        nameAr = "جامعة العلوم الإسلامية (كراتشي)",
        fajrAngle = 18.0,
        ishaAngle = 18.0,
    )

    val SINGAPORE = PrayerCalculationMethod(
        apiMethodId = 11,
        nameAr = "المجلس الإسلامي (جنوب شرق آسيا)",
        fajrAngle = 20.0,
        ishaAngle = 18.0,
    )

    val INDONESIA = PrayerCalculationMethod(
        apiMethodId = 20,
        nameAr = "وزارة الشؤون الدينية (إندونيسيا)",
        fajrAngle = 20.0,
        ishaAngle = 18.0,
    )

    val MWL = PrayerCalculationMethod(
        apiMethodId = 3,
        nameAr = "رابطة العالم الإسلامي (عالمي)",
        fajrAngle = 18.0,
        ishaAngle = 17.0,
    )

    fun resolve(countryCode: String, latitude: Double, longitude: Double): PrayerCalculationMethod {
        val code = countryCode.trim().uppercase()
        return when (code) {
            "DZ" -> ALGERIA
            "MA" -> MOROCCO
            "TN" -> TUNISIA
            "EG", "SD", "LY" -> EGYPT
            "SA", "YE" -> UMM_AL_QURA
            "AE" -> UAE
            "QA" -> QATAR
            "KW" -> KUWAIT
            "TR" -> TURKEY
            "FR" -> FRANCE
            "US", "CA" -> ISNA
            "PK", "IN", "BD", "AF" -> KARACHI
            "ID" -> INDONESIA
            "MY", "SG", "BN" -> SINGAPORE
            "" -> resolveByCoordinates(latitude, longitude)
            else -> MWL
        }
    }

    private fun resolveByCoordinates(lat: Double, lng: Double): PrayerCalculationMethod {
        return when {
            // Algeria approximate bounds
            lat in 18.9..37.2 && lng in -8.7..12.0 -> ALGERIA
            // North America
            lat in 15.0..72.0 && lng in -170.0..-50.0 -> ISNA
            // Arabian Peninsula
            lat in 12.0..32.5 && lng in 34.5..60.0 -> UMM_AL_QURA
            // Egypt
            lat in 22.0..31.8 && lng in 25.0..35.0 -> EGYPT
            // Turkey
            lat in 36.0..42.2 && lng in 26.0..45.0 -> TURKEY
            // Southeast Asia
            lat in -11.0..7.0 && lng in 95.0..141.0 -> INDONESIA
            // South Asia
            lat in 7.0..37.0 && lng in 60.0..95.0 -> KARACHI
            else -> MWL
        }
    }
}
