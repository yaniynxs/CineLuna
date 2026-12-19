package com.example.utils

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.floor

/**
 * High-precision Calculator Utility that converts Gregorian dates to Islamic Hijri dates.
 * Includes detailed calendrical metadata, Arabic transliterations, sacred month detection,
 * Islamic occasions, and astronomical lunar metrics.
 */
object HijriDateCalculator {

    // 12 Hijri Month Names in English transliteration
    val HIJRI_MONTH_NAMES_EN = listOf(
        "Muharram",
        "Safar",
        "Rabi' al-Awwal",
        "Rabi' al-Thani",
        "Jumada al-Awwal",
        "Jumada al-Thani",
        "Rajab",
        "Sha'ban",
        "Ramadan",
        "Shawwal",
        "Dhu al-Qi'dah",
        "Dhu al-Hijjah"
    )

    // 12 Hijri Month Names in Arabic
    val HIJRI_MONTH_NAMES_AR = listOf(
        "المحرّم",
        "صفر",
        "ربيع الأول",
        "ربيع الثاني",
        "جمادى الأولى",
        "جمادى الآخرة",
        "رجب",
        "شعبان",
        "رمضان",
        "شوّال",
        "ذو القعدة",
        "ذو الحجة"
    )

    // English Day of Week names
    val DAYS_OF_WEEK_EN = listOf(
        "Sunday", "Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday"
    )

    // Arabic Day of Week names
    val DAYS_OF_WEEK_AR = listOf(
        "الأحد", "الإثنين", "الثلاثاء", "الأربعاء", "الخميس", "الجمعة", "السبت"
    )

    // The 4 Sacred Months in Islam (Muharram=1, Rajab=7, Dhu al-Qi'dah=11, Dhu al-Hijjah=12)
    val SACRED_MONTHS = setOf(1, 7, 11, 12)

    /**
     * Comprehensive result model containing all converted Hijri and Gregorian data.
     */
    data class HijriDateResult(
        val gregorianYear: Int,
        val gregorianMonth: Int, // 1-12
        val gregorianDay: Int,   // 1-31
        val gregorianFormatted: String,
        val gregorianDayOfWeek: String,
        val hijriDay: Int,       // 1-30
        val hijriMonth: Int,     // 1-12
        val hijriMonthNameEn: String,
        val hijriMonthNameAr: String,
        val hijriYear: Int,
        val hijriFormatted: String,
        val hijriFormattedAr: String,
        val dayOfWeekAr: String,
        val dayOfWeekEn: String,
        val isSacredMonth: Boolean,
        val specialOccasion: String?,
        val moonPhaseName: String,
        val moonPhaseEmoji: String,
        val julianDay: Double,
        val daysInHijriMonth: Int,
        val isHijriLeapYear: Boolean,
        val isToday: Boolean,
        val dayDifferenceFromToday: Int
    )

    /**
     * Converts the CURRENT Gregorian date to the Hijri date.
     */
    fun convertCurrentDate(): HijriDateResult {
        val now = Calendar.getInstance()
        val year = now.get(Calendar.YEAR)
        val month = now.get(Calendar.MONTH) + 1
        val day = now.get(Calendar.DAY_OF_MONTH)
        return convertGregorianDate(year, month, day)
    }

    /**
     * Converts any specific Gregorian date (Year, Month 1-12, Day 1-31) to Hijri date.
     */
    fun convertGregorianDate(year: Int, month: Int, day: Int): HijriDateResult {
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, month - 1)
            set(Calendar.DAY_OF_MONTH, day)
            set(Calendar.HOUR_OF_DAY, 12)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }

        val jd = calculateJulianDay(year, month, day, 12.0)
        
        // Days elapsed since Islamic Epoch (16 July 622 CE Julian / 19 July 622 CE Gregorian, JD = 1948439.5)
        val daysSinceEpoch = jd - 1948439.5
        
        // Tabular Islamic civil algorithm calculations
        val hijriYear = floor((30.0 * daysSinceEpoch + 10646.0) / 10631.0).toInt()
        val yearStartJD = floor((10631.0 * hijriYear - 10617.0) / 30.0) + 1948439.5
        val daysInYear = (jd - yearStartJD).toInt()

        val isLeapYear = isHijriLeapYear(hijriYear)

        var hijriMonth = 1
        var tempDays = daysInYear
        var currentMonthLength = 30

        for (m in 1..12) {
            val mLength = getHijriMonthLength(hijriYear, m)
            if (tempDays < mLength) {
                hijriMonth = m
                currentMonthLength = mLength
                break
            }
            tempDays -= mLength
        }

        val hijriDay = (tempDays + 1).coerceIn(1, currentMonthLength)
        val monthNameEn = HIJRI_MONTH_NAMES_EN.getOrElse(hijriMonth - 1) { "Unknown" }
        val monthNameAr = HIJRI_MONTH_NAMES_AR.getOrElse(hijriMonth - 1) { "" }

        // Day of week calculation
        val dayOfWeekIndex = cal.get(Calendar.DAY_OF_WEEK) - 1 // 0 = Sunday, 1 = Monday...
        val dayOfWeekEn = DAYS_OF_WEEK_EN.getOrElse(dayOfWeekIndex) { "Sunday" }
        val dayOfWeekAr = DAYS_OF_WEEK_AR.getOrElse(dayOfWeekIndex) { "الأحد" }

        // Gregorian formatted string
        val gregSdf = SimpleDateFormat("EEEE, MMMM d, yyyy", Locale.US)
        val gregorianFormatted = gregSdf.format(cal.time)

        // Hijri formatted strings
        val hijriFormatted = "$hijriDay $monthNameEn $hijriYear AH"
        val hijriFormattedAr = "${toArabicDigits(hijriDay)} $monthNameAr ${toArabicDigits(hijriYear)} هـ"

        // Sacred month check
        val isSacred = SACRED_MONTHS.contains(hijriMonth)

        // Special Occasion lookup
        val occasion = getSpecialOccasion(hijriMonth, hijriDay)

        // Moon Phase estimation based on Hijri Day (since 1st is Hilal / Waxing crescent, 14-15 is Full Moon)
        val (phaseName, phaseEmoji) = getEstimatedPhase(hijriDay)

        // Check if date is today
        val today = Calendar.getInstance()
        val isToday = (today.get(Calendar.YEAR) == year &&
                today.get(Calendar.MONTH) + 1 == month &&
                today.get(Calendar.DAY_OF_MONTH) == day)

        // Calculate day difference from today
        val todayCal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 12)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val diffMillis = cal.timeInMillis - todayCal.timeInMillis
        val diffDays = (diffMillis / (1000 * 60 * 60 * 24)).toInt()

        return HijriDateResult(
            gregorianYear = year,
            gregorianMonth = month,
            gregorianDay = day,
            gregorianFormatted = gregorianFormatted,
            gregorianDayOfWeek = dayOfWeekEn,
            hijriDay = hijriDay,
            hijriMonth = hijriMonth,
            hijriMonthNameEn = monthNameEn,
            hijriMonthNameAr = monthNameAr,
            hijriYear = hijriYear,
            hijriFormatted = hijriFormatted,
            hijriFormattedAr = hijriFormattedAr,
            dayOfWeekAr = dayOfWeekAr,
            dayOfWeekEn = dayOfWeekEn,
            isSacredMonth = isSacred,
            specialOccasion = occasion,
            moonPhaseName = phaseName,
            moonPhaseEmoji = phaseEmoji,
            julianDay = jd,
            daysInHijriMonth = currentMonthLength,
            isHijriLeapYear = isLeapYear,
            isToday = isToday,
            dayDifferenceFromToday = diffDays
        )
    }

    /**
     * Calculates Julian Day Number from Gregorian Date.
     */
    fun calculateJulianDay(year: Int, month: Int, day: Int, hourDecimal: Double = 12.0): Double {
        var y = year
        var m = month
        if (m <= 2) {
            y -= 1
            m += 12
        }
        val a = floor(y / 100.0)
        val b = 2 - a + floor(a / 4.0)
        val jd = floor(365.25 * (y + 4716)) + floor(30.6001 * (m + 1)) + day + b - 1524.5
        return jd + (hourDecimal / 24.0)
    }

    /**
     * Determines whether a Hijri year is a leap year (355 days instead of 354).
     * 30-year tabular cycle: years 2, 5, 7, 10, 13, 16, 18, 21, 24, 26, 29 are leap years.
     */
    fun isHijriLeapYear(hijriYear: Int): Boolean {
        val leapYears = setOf(2, 5, 7, 10, 13, 16, 18, 21, 24, 26, 29)
        return leapYears.contains(hijriYear % 30)
    }

    /**
     * Converts a Hijri date (hijriYear, hijriMonth 1-12, hijriDay 1-30) to its corresponding Gregorian date.
     * Returns Triple(gregorianYear, gregorianMonth [1-12], gregorianDay [1-31]).
     */
    fun convertHijriToGregorian(hijriYear: Int, hijriMonth: Int, hijriDay: Int): Triple<Int, Int, Int> {
        val yearStartJD = floor((10631.0 * hijriYear - 10617.0) / 30.0) + 1948439.5
        var daysElapsed = 0
        for (m in 1 until hijriMonth.coerceIn(1, 12)) {
            daysElapsed += getHijriMonthLength(hijriYear, m)
        }
        val monthLength = getHijriMonthLength(hijriYear, hijriMonth)
        val validDay = hijriDay.coerceIn(1, monthLength)
        val totalJD = yearStartJD + daysElapsed + (validDay - 1)
        return julianDayToGregorianDate(totalJD)
    }

    /**
     * Converts a Julian Day Number (JD) back to Gregorian Year, Month (1-12), and Day (1-31).
     */
    fun julianDayToGregorianDate(jd: Double): Triple<Int, Int, Int> {
        val z = floor(jd + 0.5).toLong()
        val f = (jd + 0.5) - z
        val a = if (z < 2299161L) {
            z
        } else {
            val alpha = floor((z - 1867216.25) / 36524.25).toLong()
            z + 1 + alpha - floor(alpha / 4.0).toLong()
        }
        val b = a + 1524
        val c = floor((b - 122.1) / 365.25).toLong()
        val d = floor(365.25 * c).toLong()
        val e = floor((b - d) / 30.6001).toLong()

        val day = (b - d - floor(30.6001 * e) + f).toInt().coerceAtLeast(1)
        val month = (if (e < 14) e - 1 else e - 13).toInt().coerceIn(1, 12)
        val year = (if (month > 2) c - 4716 else c - 4715).toInt()
        return Triple(year, month, day)
    }

    /**
     * Returns the length of a specific Hijri month (29 or 30 days).
     */
    fun getHijriMonthLength(hijriYear: Int, hijriMonth: Int): Int {
        return if (hijriMonth % 2 != 0) {
            30 // Odd months have 30 days
        } else {
            // Even months have 29 days, except Dhu al-Hijjah (month 12) in leap years which has 30 days
            if (hijriMonth == 12 && isHijriLeapYear(hijriYear)) 30 else 29
        }
    }

    /**
     * Returns notable Islamic occasions for a given Hijri month and day.
     */
    fun getSpecialOccasion(hijriMonth: Int, hijriDay: Int): String? {
        return when (hijriMonth) {
            1 -> when (hijriDay) {
                1 -> "Islamic New Year (1st Muharram)"
                9 -> "Tasu'a (Fasting Day)"
                10 -> "Day of Ashura"
                else -> null
            }
            3 -> when (hijriDay) {
                12 -> "Mawlid al-Nabi (Prophet's Birthday)"
                else -> null
            }
            7 -> when (hijriDay) {
                27 -> "Laylat al-Mi'raj (Isra and Mi'raj)"
                else -> null
            }
            8 -> when (hijriDay) {
                15 -> "Laylat al-Bara'at (Mid-Sha'ban)"
                else -> null
            }
            9 -> when (hijriDay) {
                1 -> "First Day of Ramadan (Fasting Begins)"
                in 21..29 -> if (hijriDay % 2 != 0) "Possible Laylat al-Qadr (Night of Power)" else "Last 10 Days of Ramadan"
                else -> "Holy Month of Ramadan"
            }
            10 -> when (hijriDay) {
                1 -> "Eid al-Fitr (1st Shawwal)"
                2, 3 -> "Eid al-Fitr Celebrations"
                else -> null
            }
            11 -> when (hijriDay) {
                1 -> "Start of Dhu al-Qi'dah (Sacred Month)"
                else -> null
            }
            12 -> when (hijriDay) {
                1 -> "Start of 10 Blessed Days of Dhu al-Hijjah"
                8 -> "Yawm at-Tarwiyah (Hajj Begins)"
                9 -> "Day of Arafah (Hajj Peak)"
                10 -> "Eid al-Adha (Day of Sacrifice)"
                11, 12, 13 -> "Days of Tashreeq"
                else -> null
            }
            else -> null
        }
    }

    /**
     * Approximates lunar phase and icon from the day of the Hijri month (1-30).
     */
    private fun getEstimatedPhase(hijriDay: Int): Pair<String, String> {
        return when (hijriDay) {
            1 -> Pair("New Crescent (Hilal)", "🌒")
            in 2..6 -> Pair("Waxing Crescent", "🌒")
            7, 8 -> Pair("First Quarter (Half Moon)", "🌓")
            in 9..13 -> Pair("Waxing Gibbous", "🌔")
            14, 15 -> Pair("Full Moon (Badr)", "🌕")
            in 16..21 -> Pair("Waning Gibbous", "🌖")
            22, 23 -> Pair("Third Quarter", "🌗")
            in 24..28 -> Pair("Waning Crescent", "🌘")
            else -> Pair("Dark Moon / Conjunction", "🌑")
        }
    }

    /**
     * Converts standard western Arabic numerals (0-9) to Eastern Arabic digits (٠-٩).
     */
    fun toArabicDigits(number: Int): String {
        val arabicDigits = charArrayOf('٠', '١', '٢', '٣', '٤', '٥', '٦', '٧', '٨', '٩')
        val str = number.toString()
        val builder = StringBuilder()
        for (ch in str) {
            if (ch in '0'..'9') {
                builder.append(arabicDigits[ch - '0'])
            } else {
                builder.append(ch)
            }
        }
        return builder.toString()
    }
}
