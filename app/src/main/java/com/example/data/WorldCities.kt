package com.example.data

import com.example.model.AlgeriaCity

object WorldCities {
    val MAJOR_GLOBAL: List<AlgeriaCity> = listOf(
        // Arab World & Middle East
        AlgeriaCity("SA", "مكة المكرمة", 21.4225, 39.8262, "SA", "السعودية", "Asia/Riyadh"),
        AlgeriaCity("SA", "المدينة المنورة", 24.4672, 39.6111, "SA", "السعودية", "Asia/Riyadh"),
        AlgeriaCity("SA", "الرياض", 24.7136, 46.6753, "SA", "السعودية", "Asia/Riyadh"),
        AlgeriaCity("EG", "القاهرة", 30.0444, 31.2357, "EG", "مصر", "Africa/Cairo"),
        AlgeriaCity("MA", "الرباط", 34.0209, -6.8416, "MA", "المغرب", "Africa/Casablanca"),
        AlgeriaCity("MA", "الدار البيضاء", 33.5731, -7.5898, "MA", "المغرب", "Africa/Casablanca"),
        AlgeriaCity("TN", "تونس", 36.8065, 10.1815, "TN", "تونس", "Africa/Tunis"),
        AlgeriaCity("LY", "طرابلس", 32.8872, 13.1913, "LY", "ليبيا", "Africa/Tripoli"),
        AlgeriaCity("MR", "نواكشوط", 18.0735, -15.9582, "MR", "موريتانيا", "Africa/Nouakchott"),
        AlgeriaCity("AE", "دبي", 25.2048, 55.2708, "AE", "الإمارات", "Asia/Dubai"),
        AlgeriaCity("AE", "أبوظبي", 24.4539, 54.3773, "AE", "الإمارات", "Asia/Dubai"),
        AlgeriaCity("QA", "الدوحة", 25.2854, 51.5310, "QA", "قطر", "Asia/Qatar"),
        AlgeriaCity("KW", "الكويت", 29.3759, 47.9774, "KW", "الكويت", "Asia/Kuwait"),
        AlgeriaCity("JO", "عمّان", 31.9454, 35.9284, "JO", "الأردن", "Asia/Amman"),
        AlgeriaCity("PS", "القدس", 31.7683, 35.2137, "PS", "فلسطين", "Asia/Jerusalem"),
        AlgeriaCity("LB", "بيروت", 33.8938, 35.5018, "LB", "لبنان", "Asia/Beirut"),
        AlgeriaCity("IQ", "بغداد", 33.3152, 44.3661, "IQ", "العراق", "Asia/Baghdad"),
        AlgeriaCity("OM", "مسقط", 23.5880, 58.3829, "OM", "عُمان", "Asia/Muscat"),
        AlgeriaCity("SD", "الخرطوم", 15.5007, 32.5599, "SD", "السودان", "Africa/Khartoum"),
        // Europe
        AlgeriaCity("FR", "باريس", 48.8566, 2.3522, "FR", "فرنسا", "Europe/Paris"),
        AlgeriaCity("FR", "مارسيليا", 43.2965, 5.3698, "FR", "فرنسا", "Europe/Paris"),
        AlgeriaCity("FR", "ليون", 45.7640, 4.8357, "FR", "فرنسا", "Europe/Paris"),
        AlgeriaCity("GB", "لندن", 51.5072, -0.1276, "GB", "بريطانيا", "Europe/London"),
        AlgeriaCity("DE", "برلين", 52.5200, 13.4050, "DE", "ألمانيا", "Europe/Berlin"),
        AlgeriaCity("ES", "مدريد", 40.4168, -3.7038, "ES", "إسبانيا", "Europe/Madrid"),
        AlgeriaCity("IT", "روما", 41.9028, 12.4964, "IT", "إيطاليا", "Europe/Rome"),
        AlgeriaCity("BE", "بروكسل", 50.8503, 4.3517, "BE", "بلجيكا", "Europe/Brussels"),
        AlgeriaCity("NL", "أمستردام", 52.3676, 4.9041, "NL", "هولندا", "Europe/Amsterdam"),
        AlgeriaCity("CH", "جنيف", 46.2044, 6.1432, "CH", "سويسرا", "Europe/Zurich"),
        AlgeriaCity("TR", "إسطنبول", 41.0082, 28.9784, "TR", "تركيا", "Europe/Istanbul"),
        AlgeriaCity("SE", "ستوكهولم", 59.3293, 18.0686, "SE", "السويد", "Europe/Stockholm"),
        AlgeriaCity("RU", "موسكو", 55.7558, 37.6173, "RU", "روسيا", "Europe/Moscow"),
        // Americas
        AlgeriaCity("US", "نيويورك", 40.7128, -74.0060, "US", "الولايات المتحدة", "America/New_York"),
        AlgeriaCity("US", "لوس أنجلوس", 34.0522, -118.2437, "US", "الولايات المتحدة", "America/Los_Angeles"),
        AlgeriaCity("CA", "مونتريال", 45.5017, -73.5673, "CA", "كندا", "America/Toronto"),
        AlgeriaCity("CA", "تورونتو", 43.6532, -79.3832, "CA", "كندا", "America/Toronto"),
        AlgeriaCity("BR", "ساو باولو", -23.5505, -46.6333, "BR", "البرازيل", "America/Sao_Paulo"),
        AlgeriaCity("AR", "بوينس آيرس", -34.6037, -58.3816, "AR", "الأرجنتين", "America/Argentina/Buenos_Aires"),
        // Asia, Africa & Oceania
        AlgeriaCity("MY", "كوالالمبور", 3.1390, 101.6869, "MY", "ماليزيا", "Asia/Kuala_Lumpur"),
        AlgeriaCity("ID", "جاكرتا", -6.2088, 106.8456, "ID", "إندونيسيا", "Asia/Jakarta"),
        AlgeriaCity("PK", "إسلام آباد", 33.6844, 73.0479, "PK", "باكستان", "Asia/Karachi"),
        AlgeriaCity("IN", "نيودلهي", 28.6139, 77.2090, "IN", "الهند", "Asia/Kolkata"),
        AlgeriaCity("CN", "بكين", 39.9042, 116.4074, "CN", "الصين", "Asia/Shanghai"),
        AlgeriaCity("JP", "طوكيو", 35.6762, 139.6503, "JP", "اليابان", "Asia/Tokyo"),
        AlgeriaCity("KR", "سول", 37.5665, 126.9780, "KR", "كوريا الجنوبية", "Asia/Seoul"),
        AlgeriaCity("SN", "داكار", 14.7167, -17.4677, "SN", "السنغال", "Africa/Dakar"),
        AlgeriaCity("NG", "لاغوس", 6.5244, 3.3792, "NG", "نيجيريا", "Africa/Lagos"),
        AlgeriaCity("ZA", "جوهانسبرغ", -26.2041, 28.0473, "ZA", "جنوب أفريقيا", "Africa/Johannesburg"),
        AlgeriaCity("AU", "سيدني", -33.8688, 151.2093, "AU", "أستراليا", "Australia/Sydney"),
    )

    val ALL_WITH_ALGERIA: List<AlgeriaCity> by lazy {
        AlgeriaCities.ALL + MAJOR_GLOBAL
    }

    fun findNearest(lat: Double, lng: Double): AlgeriaCity? {
        return ALL_WITH_ALGERIA.minByOrNull { city ->
            val dLat = city.latitude - lat
            val dLng = city.longitude - lng
            dLat * dLat + dLng * dLng
        }
    }
}
