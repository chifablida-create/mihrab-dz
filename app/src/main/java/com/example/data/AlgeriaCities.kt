package com.example.data

import com.example.model.AlgeriaCity

object AlgeriaCities {
    val DEFAULT = AlgeriaCity("16", "الجزائر العاصمة", 36.7538, 3.0588)

    val ALL: List<AlgeriaCity> = listOf(
        AlgeriaCity("01", "أدرار", 27.8742, -0.2939),
        AlgeriaCity("02", "الشلف", 36.1652, 1.3345),
        AlgeriaCity("03", "الأغواط", 33.8000, 2.8651),
        AlgeriaCity("04", "أم البواقي", 35.8754, 7.1135),
        AlgeriaCity("05", "باتنة", 35.5559, 6.1741),
        AlgeriaCity("06", "بجاية", 36.7515, 5.0557),
        AlgeriaCity("07", "بسكرة", 34.8504, 5.7281),
        AlgeriaCity("08", "بشار", 31.6167, -2.2167),
        AlgeriaCity("09", "البليدة", 36.4700, 2.8277),
        AlgeriaCity("10", "البويرة", 36.3749, 3.9020),
        AlgeriaCity("11", "تمنراست", 22.7850, 5.5228),
        AlgeriaCity("12", "تبسة", 35.4042, 8.1242),
        AlgeriaCity("13", "تلمسان", 34.8783, -1.3150),
        AlgeriaCity("14", "تيارت", 35.3710, 1.3170),
        AlgeriaCity("15", "تيزي وزو", 36.7118, 4.0459),
        DEFAULT,
        AlgeriaCity("17", "الجلفة", 34.6728, 3.2630),
        AlgeriaCity("18", "جيجل", 36.8205, 5.7667),
        AlgeriaCity("19", "سطيف", 36.1898, 5.4108),
        AlgeriaCity("20", "سعيدة", 34.8303, 0.1517),
        AlgeriaCity("21", "سكيكدة", 36.8762, 6.9092),
        AlgeriaCity("22", "سيدي بلعباس", 35.1977, -0.6388),
        AlgeriaCity("23", "عنابة", 36.9000, 7.7667),
        AlgeriaCity("24", "قالمة", 36.4621, 7.4261),
        AlgeriaCity("25", "قسنطينة", 36.3650, 6.6147),
        AlgeriaCity("26", "المدية", 36.2642, 2.7539),
        AlgeriaCity("27", "مستغانم", 35.9312, 0.0892),
        AlgeriaCity("28", "المسيلة", 35.7058, 4.5419),
        AlgeriaCity("29", "معسكر", 35.3966, 0.1403),
        AlgeriaCity("30", "ورقلة", 31.9493, 5.3250),
        AlgeriaCity("31", "وهران", 35.6971, -0.6308),
        AlgeriaCity("32", "البيض", 33.6832, 1.0193),
        AlgeriaCity("33", "إليزي", 26.5066, 8.4833),
        AlgeriaCity("34", "برج بوعريريج", 36.0732, 4.7611),
        AlgeriaCity("35", "بومرداس", 36.7664, 3.4772),
        AlgeriaCity("36", "الطارف", 36.7672, 8.3138),
        AlgeriaCity("37", "تندوف", 27.6711, -8.1474),
        AlgeriaCity("38", "تيسمسيلت", 35.6072, 1.8108),
        AlgeriaCity("39", "الوادي", 33.3683, 6.8674),
        AlgeriaCity("40", "خنشلة", 35.4358, 7.1433),
        AlgeriaCity("41", "سوق أهراس", 36.2864, 7.9511),
        AlgeriaCity("42", "تيبازة", 36.5897, 2.4475),
        AlgeriaCity("43", "ميلة", 36.4503, 6.2644),
        AlgeriaCity("44", "عين الدفلى", 36.2640, 1.9679),
        AlgeriaCity("45", "النعامة", 33.2667, -0.3167),
        AlgeriaCity("46", "عين تموشنت", 35.2975, -1.1404),
        AlgeriaCity("47", "غرداية", 32.4909, 3.6735),
        AlgeriaCity("48", "غليزان", 35.7373, 0.5560),
        AlgeriaCity("49", "تيميمون", 29.2639, 0.2310),
        AlgeriaCity("50", "برج باجي مختار", 21.3333, 0.9500),
        AlgeriaCity("51", "أولاد جلال", 34.4333, 5.0667),
        AlgeriaCity("52", "بني عباس", 30.1333, -2.1667),
        AlgeriaCity("53", "عين صالح", 27.2167, 2.4833),
        AlgeriaCity("54", "عين قزام", 19.5686, 5.7694),
        AlgeriaCity("55", "تقرت", 33.1053, 6.0580),
        AlgeriaCity("56", "جانت", 24.5542, 9.4847),
        AlgeriaCity("57", "المغير", 33.9500, 5.9167),
        AlgeriaCity("58", "المنيعة", 30.5833, 2.8833),
    )

    fun findNearest(lat: Double, lng: Double): AlgeriaCity {
        return ALL.minByOrNull { city ->
            val dLat = city.latitude - lat
            val dLng = city.longitude - lng
            dLat * dLat + dLng * dLng
        } ?: DEFAULT
    }
}
