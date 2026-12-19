package com.example.utils

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/**
 * Islamic Event and Significant Lunar Event Category taxonomy.
 */
enum class IslamicEventCategory(val displayName: String, val emoji: String) {
    ALL("All Events", "🗓️"),
    MAJOR_HOLIDAY_EID("Major Holidays & Eids", "🎉"),
    FASTING_DAYS("Sunnah & Fard Fasting", "🌙"),
    HOLY_NIGHTS("Blessed Holy Nights", "✨"),
    LUNAR_WHITE_DAYS("Ayyam al-Beed (White Days)", "🌕"),
    LUNAR_HILAL_SIGHTING("Hilal Crescent Sightings", "🌒"),
    LUNAR_ASTRONOMICAL_ECLIPSE("Lunar Eclipses & Supermoons", "🌘")
}

/**
 * Detailed representation of an Islamic Holiday or Significant Lunar Event based on the Hijri calendar.
 */
data class IslamicEventItem(
    val id: String,
    val titleEn: String,
    val titleAr: String,
    val hijriDay: Int,
    val hijriMonth: Int,
    val hijriMonthNameEn: String,
    val hijriMonthNameAr: String,
    val hijriYear: Int,
    val hijriFormatted: String,
    val gregorianYear: Int,
    val gregorianMonth: Int, // 1-12
    val gregorianDay: Int,   // 1-31
    val gregorianFormatted: String,
    val gregorianDayOfWeek: String,
    val daysRemaining: Int, // 0 = today, >0 = future/upcoming, <0 = passed
    val category: IslamicEventCategory,
    val moonPhaseName: String,
    val moonPhaseEmoji: String,
    val approxIllumination: Double,
    val iconEmoji: String,
    val badgeLabel: String,
    val badgeColorHex: Long,
    val description: String,
    val recommendedDeeds: List<String>,
    val isSacredMonth: Boolean,
    val isToday: Boolean,
    val isUpcoming: Boolean
)

/**
 * High-precision engine that calculates and fetches all upcoming Islamic holidays,
 * Sunnah observances, and significant lunar events for any given Hijri and Gregorian year.
 */
object IslamicEventsEngine {

    /**
     * Fetches all Islamic holidays and significant lunar events for a specific Hijri year,
     * mapped precisely to Gregorian dates and calculated relative to the reference date.
     */
    fun getEventsForHijriYear(
        hijriYear: Int,
        refYear: Int,
        refMonth: Int,
        refDay: Int
    ): List<IslamicEventItem> {
        val eventList = mutableListOf<IslamicEventItem>()

        // 1. Static and canonical Islamic holidays for each month
        val canonicalEvents = listOf(
            // Month 1: Muharram (Sacred Month)
            CanonicalEventDef(
                hijriMonth = 1,
                hijriDay = 1,
                titleEn = "Islamic New Year (Ra's al-Sana)",
                titleAr = "رأس السنة الهجرية",
                category = IslamicEventCategory.MAJOR_HOLIDAY_EID,
                iconEmoji = "🎉",
                badgeLabel = "New Hijri Year",
                badgeColorHex = 0xFF10B981, // Emerald
                description = "Marks the first day of the Islamic lunar calendar, commemorating the Hijrah of Prophet Muhammad (ﷺ) from Mecca to Medina in 622 CE.",
                recommendedDeeds = listOf(
                    "Reflect on spiritual renewal & past year deeds",
                    "Supplication for blessings in the new year",
                    "Voluntary fasting during sacred month of Muharram"
                ),
                approxIllumination = 0.01,
                moonPhaseName = "New Crescent (Hilal)",
                moonPhaseEmoji = "🌒"
            ),
            CanonicalEventDef(
                hijriMonth = 1,
                hijriDay = 9,
                titleEn = "Tasu'a (9th of Muharram)",
                titleAr = "تاسوعاء",
                category = IslamicEventCategory.FASTING_DAYS,
                iconEmoji = "🌙",
                badgeLabel = "Sunnah Fast",
                badgeColorHex = 0xFF0284C7, // Sky blue
                description = "The day preceding Ashura. The Prophet Muhammad (ﷺ) encouraged fasting the 9th along with the 10th to distinguish from other traditions.",
                recommendedDeeds = listOf(
                    "Fasting on the 9th day of Muharram",
                    "Dua, repentance and Dhikr"
                ),
                approxIllumination = 0.65,
                moonPhaseName = "Waxing Gibbous",
                moonPhaseEmoji = "🌔"
            ),
            CanonicalEventDef(
                hijriMonth = 1,
                hijriDay = 10,
                titleEn = "Day of Ashura (10th of Muharram)",
                titleAr = "يوم عاشوراء",
                category = IslamicEventCategory.MAJOR_HOLIDAY_EID,
                iconEmoji = "🕌",
                badgeLabel = "Major Sunnah Fast",
                badgeColorHex = 0xFF8B5CF6, // Purple
                description = "A highly blessed day on which Allah saved Prophet Musa (Moses) and the Children of Israel from Pharaoh. Fasting expiates sins of the preceding year.",
                recommendedDeeds = listOf(
                    "Fasting (expiates previous year's minor sins)",
                    "Generosity to family and charity (Sadaqah)",
                    "Increased remembrance of Allah (Dhikr)"
                ),
                approxIllumination = 0.75,
                moonPhaseName = "Waxing Gibbous",
                moonPhaseEmoji = "🌔"
            ),

            // Month 3: Rabi' al-Awwal
            CanonicalEventDef(
                hijriMonth = 3,
                hijriDay = 12,
                titleEn = "Mawlid an-Nabi (Prophet's Birthday)",
                titleAr = "المولد النبوي الشريف",
                category = IslamicEventCategory.MAJOR_HOLIDAY_EID,
                iconEmoji = "✨",
                badgeLabel = "Islamic Observance",
                badgeColorHex = 0xFFD97706, // Amber
                description = "Commemoration of the birth of the final Prophet Muhammad (ﷺ), celebrated with Quran recitations, sending Salawat, and charity.",
                recommendedDeeds = listOf(
                    "Sending abundant Salawat upon the Prophet (ﷺ)",
                    "Studying the Seerah (Prophetic biography)",
                    "Feeding the needy and voluntary charity"
                ),
                approxIllumination = 0.88,
                moonPhaseName = "Waxing Gibbous",
                moonPhaseEmoji = "🌔"
            ),

            // Month 7: Rajab (Sacred Month)
            CanonicalEventDef(
                hijriMonth = 7,
                hijriDay = 1,
                titleEn = "Start of Sacred Month Rajab",
                titleAr = "غرة شهر رجب الأصب",
                category = IslamicEventCategory.MAJOR_HOLIDAY_EID,
                iconEmoji = "🛡️",
                badgeLabel = "Sacred Month",
                badgeColorHex = 0xFF6366F1, // Indigo
                description = "The beginning of Rajab, one of the four sacred months (Al-Ashhur Al-Hurum) in Islam. A season for heightened worship and preparing for Ramadan.",
                recommendedDeeds = listOf(
                    "Special supplication for reaching Ramadan",
                    "Abstaining strictly from wrongdoing",
                    "Voluntary fasting on Mondays & Thursdays"
                ),
                approxIllumination = 0.02,
                moonPhaseName = "New Crescent (Hilal)",
                moonPhaseEmoji = "🌒"
            ),
            CanonicalEventDef(
                hijriMonth = 7,
                hijriDay = 27,
                titleEn = "Laylat al-Mi'raj (The Night Journey & Ascension)",
                titleAr = "ليلة الإسراء والمعراج",
                category = IslamicEventCategory.HOLY_NIGHTS,
                iconEmoji = "🌌",
                badgeLabel = "Blessed Night",
                badgeColorHex = 0xFFEC4899, // Pink
                description = "The miraculous night journey of Prophet Muhammad (ﷺ) from Mecca to Jerusalem (Al-Aqsa) and ascension through the heavens, where the 5 daily prayers were ordained.",
                recommendedDeeds = listOf(
                    "Night prayers (Qiyam al-Layl)",
                    "Reflection on the obligation and beauty of Salah",
                    "Supplications, Quran recitation and Dhikr"
                ),
                approxIllumination = 0.12,
                moonPhaseName = "Waning Crescent",
                moonPhaseEmoji = "🌘"
            ),

            // Month 8: Sha'ban
            CanonicalEventDef(
                hijriMonth = 8,
                hijriDay = 15,
                titleEn = "Laylat al-Bara'at (Nisf Sha'ban / Night of Forgiveness)",
                titleAr = "ليلة النصف من شعبان (البراءة)",
                category = IslamicEventCategory.HOLY_NIGHTS,
                iconEmoji = "🌟",
                badgeLabel = "Night of Forgiveness",
                badgeColorHex = 0xFF14B8A6, // Teal
                description = "Mid-Sha'ban night, renowned as a special night of divine mercy, forgiveness of sins, and decrees of sustenance for the coming year.",
                recommendedDeeds = listOf(
                    "Seeking sincere forgiveness (Istighfar)",
                    "Qiyam al-Layl (Night Vigil prayer)",
                    "Fasting on the 15th day of Sha'ban"
                ),
                approxIllumination = 1.0,
                moonPhaseName = "Full Moon (Badr)",
                moonPhaseEmoji = "🌕"
            ),

            // Month 9: Ramadan (The Holy Month of Fasting)
            CanonicalEventDef(
                hijriMonth = 9,
                hijriDay = 1,
                titleEn = "1st Day of Ramadan (Fasting Begins)",
                titleAr = "أول أيام شهر رمضان المبارك",
                category = IslamicEventCategory.MAJOR_HOLIDAY_EID,
                iconEmoji = "🌙",
                badgeLabel = "Holy Ramadan",
                badgeColorHex = 0xFFF59E0B, // Amber Gold
                description = "The start of the blessed month of Ramadan. Fasting (Sawm) begins from dawn until sunset. The first Taraweeh prayer takes place the preceding evening.",
                recommendedDeeds = listOf(
                    "Obligatory Fasting (Sawm) with pure intention",
                    "Daily Taraweeh & Qiyam prayers in congregation",
                    "Khatm al-Quran (reciting complete Quran)"
                ),
                approxIllumination = 0.02,
                moonPhaseName = "New Crescent (Hilal)",
                moonPhaseEmoji = "🌒"
            ),
            CanonicalEventDef(
                hijriMonth = 9,
                hijriDay = 17,
                titleEn = "Nuzul al-Qur'an (Battle of Badr Anniversary)",
                titleAr = "ذكرى نزول القرآن وغزوة بدر",
                category = IslamicEventCategory.HOLY_NIGHTS,
                iconEmoji = "📖",
                badgeLabel = "Quran Revelation",
                badgeColorHex = 0xFF8B5CF6,
                description = "Commemoration of the initial revelation of the Holy Quran to Prophet Muhammad (ﷺ) in the Cave of Hira, and the historic victory of the Battle of Badr.",
                recommendedDeeds = listOf(
                    "Deep contemplation and recitation of Quran",
                    "Studying the tafseer of revealed verses",
                    "Increased charity and Dua for the Ummah"
                ),
                approxIllumination = 0.96,
                moonPhaseName = "Waning Gibbous",
                moonPhaseEmoji = "🌖"
            ),
            CanonicalEventDef(
                hijriMonth = 9,
                hijriDay = 21,
                titleEn = "Start of Last 10 Nights of Ramadan (Odd Night 21)",
                titleAr = "العشر الأواخر من رمضان (ليلة 21)",
                category = IslamicEventCategory.HOLY_NIGHTS,
                iconEmoji = "🕯️",
                badgeLabel = "Odd Night of Qadr",
                badgeColorHex = 0xFF6366F1,
                description = "Beginning of the most sacred final 10 nights of Ramadan. Recommended period for I'tikaf in the mosque and seeking Laylat al-Qadr.",
                recommendedDeeds = listOf(
                    "I'tikaf (spiritual seclusion in the Masjid)",
                    "Reciting: Allahumma innaka 'afuwwun tuhibbul 'afwa fa'fu 'anni",
                    "Continuous Tahajjud and Qiyam"
                ),
                approxIllumination = 0.65,
                moonPhaseName = "Waning Gibbous",
                moonPhaseEmoji = "🌖"
            ),
            CanonicalEventDef(
                hijriMonth = 9,
                hijriDay = 27,
                titleEn = "Laylat al-Qadr (The Night of Power & Decree)",
                titleAr = "ليلة القدر المباركة (ليلة 27)",
                category = IslamicEventCategory.HOLY_NIGHTS,
                iconEmoji = "👑",
                badgeLabel = "Better than 1,000 Months",
                badgeColorHex = 0xFFF59E0B, // Bright Gold
                description = "The holiest night of the Islamic year, described in Surah Al-Qadr as 'better than a thousand months'. Angels descend with peace until the break of dawn.",
                recommendedDeeds = listOf(
                    "All-night Qiyam al-Layl and Tahajjud",
                    "Abundant repentance and emotional Dua",
                    "Sadaqah given on this night equals 83+ years of charity"
                ),
                approxIllumination = 0.15,
                moonPhaseName = "Waning Crescent",
                moonPhaseEmoji = "🌘"
            ),

            // Month 10: Shawwal
            CanonicalEventDef(
                hijriMonth = 10,
                hijriDay = 1,
                titleEn = "Eid al-Fitr (Festival of Breaking the Fast)",
                titleAr = "عيد الفطر المبارك",
                category = IslamicEventCategory.MAJOR_HOLIDAY_EID,
                iconEmoji = "🎉",
                badgeLabel = "Major Islamic Holiday",
                badgeColorHex = 0xFF10B981, // Green
                description = "Celebration marking the conclusion of Ramadan fasting. A day of joy, gratitude, congregational Eid prayer, wearing best clothes, and family visits.",
                recommendedDeeds = listOf(
                    "Paying Zakat al-Fitr before Eid prayer",
                    "Attending congregational Salat al-Eid",
                    "Takbeerat: Allahu Akbar, Allahu Akbar, La ilaha illallah...",
                    "Visiting relatives and giving gifts to children"
                ),
                approxIllumination = 0.02,
                moonPhaseName = "New Crescent (Hilal)",
                moonPhaseEmoji = "🌒"
            ),
            CanonicalEventDef(
                hijriMonth = 10,
                hijriDay = 2,
                titleEn = "Eid al-Fitr (2nd Day)",
                titleAr = "ثاني أيام عيد الفطر",
                category = IslamicEventCategory.MAJOR_HOLIDAY_EID,
                iconEmoji = "🎊",
                badgeLabel = "Eid Celebration",
                badgeColorHex = 0xFF059669,
                description = "Continuation of Eid al-Fitr festivities, strengthening bonds of kinship, and sharing festive meals.",
                recommendedDeeds = listOf(
                    "Maintaining ties of kinship (Silat ar-Rahim)",
                    "Sharing food with neighbours and community"
                ),
                approxIllumination = 0.05,
                moonPhaseName = "Waxing Crescent",
                moonPhaseEmoji = "🌒"
            ),
            CanonicalEventDef(
                hijriMonth = 10,
                hijriDay = 6,
                titleEn = "Sunnah Fasting of the 6 Days of Shawwal",
                titleAr = "صيام الست من شوال",
                category = IslamicEventCategory.FASTING_DAYS,
                iconEmoji = "🌿",
                badgeLabel = "Year-long Reward",
                badgeColorHex = 0xFF0284C7,
                description = "Fasting any 6 days during Shawwal after Ramadan yields the reward of fasting the entire continuous year as narrated in Sahih Muslim.",
                recommendedDeeds = listOf(
                    "Fasting 6 voluntary days throughout Shawwal",
                    "Consistency in post-Ramadan good habits"
                ),
                approxIllumination = 0.35,
                moonPhaseName = "Waxing Crescent",
                moonPhaseEmoji = "🌒"
            ),

            // Month 11: Dhu al-Qi'dah (Sacred Month)
            CanonicalEventDef(
                hijriMonth = 11,
                hijriDay = 1,
                titleEn = "Start of Sacred Month Dhu al-Qi'dah",
                titleAr = "غرة شهر ذو القعدة الحرام",
                category = IslamicEventCategory.MAJOR_HOLIDAY_EID,
                iconEmoji = "🕋",
                badgeLabel = "Sacred Month",
                badgeColorHex = 0xFF6366F1,
                description = "The 11th month and first of the consecutive sacred months leading into the Hajj season. Traditionally the month where pilgrims begin their journey.",
                recommendedDeeds = listOf(
                    "Abstaining from discord and disputes",
                    "Preparation for Hajj pilgrimage or local devotion",
                    "Voluntary fasting and charity"
                ),
                approxIllumination = 0.02,
                moonPhaseName = "New Crescent (Hilal)",
                moonPhaseEmoji = "🌒"
            ),

            // Month 12: Dhu al-Hijjah (Sacred Month of Hajj)
            CanonicalEventDef(
                hijriMonth = 12,
                hijriDay = 1,
                titleEn = "Start of the 10 Blessed Days of Dhu al-Hijjah",
                titleAr = "أول أيام العشر الأوائل من ذي الحجة",
                category = IslamicEventCategory.MAJOR_HOLIDAY_EID,
                iconEmoji = "🌟",
                badgeLabel = "Most Virtuous 10 Days",
                badgeColorHex = 0xFFF59E0B, // Gold
                description = "The greatest 10 days of the year, in which righteous deeds are more beloved to Allah than at any other time. Quran swore by them in Surah Al-Fajr.",
                recommendedDeeds = listOf(
                    "Abundant Tahleel (La ilaha illallah), Takbeer, and Tahmeed",
                    "Voluntary fasting during the first 9 days",
                    "Giving generous Sadaqah and helping the needy"
                ),
                approxIllumination = 0.02,
                moonPhaseName = "New Crescent (Hilal)",
                moonPhaseEmoji = "🌒"
            ),
            CanonicalEventDef(
                hijriMonth = 12,
                hijriDay = 8,
                titleEn = "Yawm at-Tarwiyah (Hajj Pilgrimage Begins)",
                titleAr = "يوم التروية (انطلاق مناسك الحج)",
                category = IslamicEventCategory.MAJOR_HOLIDAY_EID,
                iconEmoji = "🕋",
                badgeLabel = "Hajj Milestone",
                badgeColorHex = 0xFF0284C7,
                description = "The 8th day of Dhu al-Hijjah. Pilgrims enter Ihram and proceed to the tent city of Mina to spend the day in prayer and supplication before Arafah.",
                recommendedDeeds = listOf(
                    "Supplication (Talbiyah): Labbayka Allahumma Labbayk...",
                    "Prayers and spiritual preparation in Mina"
                ),
                approxIllumination = 0.55,
                moonPhaseName = "First Quarter (Half Moon)",
                moonPhaseEmoji = "🌓"
            ),
            CanonicalEventDef(
                hijriMonth = 12,
                hijriDay = 9,
                titleEn = "Day of Arafah (Yawm Arafah - Peak of Hajj)",
                titleAr = "يوم عرفة المبارك (ركن الحج الأعظم)",
                category = IslamicEventCategory.MAJOR_HOLIDAY_EID,
                iconEmoji = "🏔️",
                badgeLabel = "Peak of Hajj & Greatest Fast",
                badgeColorHex = 0xFFDC2626, // Crimson/Red
                description = "The central pillar of Hajj where millions gather at the Plain of Arafah. For non-pilgrims, fasting this day expiates sins of the previous year and coming year.",
                recommendedDeeds = listOf(
                    "Fasting on the Day of Arafah (for non-pilgrims)",
                    "Best Dua of the year: La ilaha illallahu wahdahu la shareeka lah...",
                    "Constant repentance, Salawat, and Dhikr until sunset"
                ),
                approxIllumination = 0.65,
                moonPhaseName = "Waxing Gibbous",
                moonPhaseEmoji = "🌔"
            ),
            CanonicalEventDef(
                hijriMonth = 12,
                hijriDay = 10,
                titleEn = "Eid al-Adha (Feast of the Sacrifice)",
                titleAr = "عيد الأضحى المبارك (يوم النحر)",
                category = IslamicEventCategory.MAJOR_HOLIDAY_EID,
                iconEmoji = "🐑",
                badgeLabel = "Major Islamic Holiday",
                badgeColorHex = 0xFF10B981, // Emerald Green
                description = "The 10th of Dhu al-Hijjah. Commemorates Prophet Ibrahim's (Abraham's) obedience to Allah. Features the Eid prayer and Udhiyah/Qurbani sacrifice.",
                recommendedDeeds = listOf(
                    "Salat al-Eid in congregation",
                    "Performing Qurbani / Udhiyah animal sacrifice",
                    "Distributing meat to the poor, relatives, and neighbors",
                    "Reciting the Takbeerat al-Tashreeq"
                ),
                approxIllumination = 0.75,
                moonPhaseName = "Waxing Gibbous",
                moonPhaseEmoji = "🌔"
            ),
            CanonicalEventDef(
                hijriMonth = 12,
                hijriDay = 11,
                titleEn = "Days of Tashreeq (11th - 13th Dhu al-Hijjah)",
                titleAr = "أيام التشريق المباركة",
                category = IslamicEventCategory.MAJOR_HOLIDAY_EID,
                iconEmoji = "🍖",
                badgeLabel = "Days of Eating & Dhikr",
                badgeColorHex = 0xFFD97706,
                description = "The 3 days following Eid al-Adha (11th, 12th, and 13th). Days of eating, drinking, remembering Allah, and stoning the Jamarat for pilgrims in Mina. Fasting is prohibited.",
                recommendedDeeds = listOf(
                    "Reciting Takbeerat after every obligatory prayer",
                    "Remembering Allah with meals and gatherings",
                    "Completing Hajj rites for pilgrims"
                ),
                approxIllumination = 0.85,
                moonPhaseName = "Waxing Gibbous",
                moonPhaseEmoji = "🌔"
            )
        )

        // Map canonical events to complete model
        canonicalEvents.forEach { def ->
            val (gYear, gMonth, gDay) = HijriDateCalculator.convertHijriToGregorian(
                hijriYear = hijriYear,
                hijriMonth = def.hijriMonth,
                hijriDay = def.hijriDay
            )

            val eventCal = Calendar.getInstance().apply {
                set(gYear, gMonth - 1, gDay, 12, 0, 0)
                set(Calendar.MILLISECOND, 0)
            }

            val todayCal = Calendar.getInstance().apply {
                set(refYear, refMonth - 1, refDay, 12, 0, 0)
                set(Calendar.MILLISECOND, 0)
            }

            val diffMillis = eventCal.timeInMillis - todayCal.timeInMillis
            val diffDays = (diffMillis / (1000 * 60 * 60 * 24)).toInt()

            val sdf = SimpleDateFormat("EEEE, MMMM d, yyyy", Locale.US)
            val gregorianFormatted = sdf.format(eventCal.time)

            val dayOfWeekSdf = SimpleDateFormat("EEEE", Locale.US)
            val dayOfWeek = dayOfWeekSdf.format(eventCal.time)

            val monthNameEn = HijriDateCalculator.HIJRI_MONTH_NAMES_EN.getOrElse(def.hijriMonth - 1) { "Unknown" }
            val monthNameAr = HijriDateCalculator.HIJRI_MONTH_NAMES_AR.getOrElse(def.hijriMonth - 1) { "" }

            val hijriFormatted = "${def.hijriDay} $monthNameEn $hijriYear AH"

            eventList.add(
                IslamicEventItem(
                    id = "canonical_${hijriYear}_${def.hijriMonth}_${def.hijriDay}",
                    titleEn = def.titleEn,
                    titleAr = def.titleAr,
                    hijriDay = def.hijriDay,
                    hijriMonth = def.hijriMonth,
                    hijriMonthNameEn = monthNameEn,
                    hijriMonthNameAr = monthNameAr,
                    hijriYear = hijriYear,
                    hijriFormatted = hijriFormatted,
                    gregorianYear = gYear,
                    gregorianMonth = gMonth,
                    gregorianDay = gDay,
                    gregorianFormatted = gregorianFormatted,
                    gregorianDayOfWeek = dayOfWeek,
                    daysRemaining = diffDays,
                    category = def.category,
                    moonPhaseName = def.moonPhaseName,
                    moonPhaseEmoji = def.moonPhaseEmoji,
                    approxIllumination = def.approxIllumination,
                    iconEmoji = def.iconEmoji,
                    badgeLabel = def.badgeLabel,
                    badgeColorHex = def.badgeColorHex,
                    description = def.description,
                    recommendedDeeds = def.recommendedDeeds,
                    isSacredMonth = HijriDateCalculator.SACRED_MONTHS.contains(def.hijriMonth),
                    isToday = diffDays == 0,
                    isUpcoming = diffDays >= 0
                )
            )
        }

        // 2. Add Significant Lunar Events: Ayyam al-Beed (The White Days) for all 12 Hijri months
        for (m in 1..12) {
            val monthNameEn = HijriDateCalculator.HIJRI_MONTH_NAMES_EN.getOrElse(m - 1) { "Month $m" }
            val monthNameAr = HijriDateCalculator.HIJRI_MONTH_NAMES_AR.getOrElse(m - 1) { "" }

            // 13th, 14th, 15th of the month (White Days)
            val whiteDay = 14 // Representing the middle full moon peak of the 3 days
            val (gYear, gMonth, gDay) = HijriDateCalculator.convertHijriToGregorian(
                hijriYear = hijriYear,
                hijriMonth = m,
                hijriDay = whiteDay
            )

            val eventCal = Calendar.getInstance().apply {
                set(gYear, gMonth - 1, gDay, 12, 0, 0)
                set(Calendar.MILLISECOND, 0)
            }

            val todayCal = Calendar.getInstance().apply {
                set(refYear, refMonth - 1, refDay, 12, 0, 0)
                set(Calendar.MILLISECOND, 0)
            }

            val diffMillis = eventCal.timeInMillis - todayCal.timeInMillis
            val diffDays = (diffMillis / (1000 * 60 * 60 * 24)).toInt()

            val sdf = SimpleDateFormat("EEEE, MMMM d, yyyy", Locale.US)
            val gregorianFormatted = sdf.format(eventCal.time)
            val dayOfWeekSdf = SimpleDateFormat("EEEE", Locale.US)
            val dayOfWeek = dayOfWeekSdf.format(eventCal.time)

            eventList.add(
                IslamicEventItem(
                    id = "white_days_${hijriYear}_$m",
                    titleEn = "Ayyam al-Beed (The White Days of $monthNameEn)",
                    titleAr = "أيام البيض لشهر $monthNameAr (13، 14، 15)",
                    hijriDay = 14,
                    hijriMonth = m,
                    hijriMonthNameEn = monthNameEn,
                    hijriMonthNameAr = monthNameAr,
                    hijriYear = hijriYear,
                    hijriFormatted = "13-15 $monthNameEn $hijriYear AH",
                    gregorianYear = gYear,
                    gregorianMonth = gMonth,
                    gregorianDay = gDay,
                    gregorianFormatted = gregorianFormatted,
                    gregorianDayOfWeek = dayOfWeek,
                    daysRemaining = diffDays,
                    category = IslamicEventCategory.LUNAR_WHITE_DAYS,
                    moonPhaseName = "Full Moon Peak (Badr)",
                    moonPhaseEmoji = "🌕",
                    approxIllumination = 1.0,
                    iconEmoji = "🌕",
                    badgeLabel = "Full Moon Sunnah Fast",
                    badgeColorHex = 0xFF38BDF8, // Light Sky Blue
                    description = "The 13th, 14th, and 15th of $monthNameEn when the moon is at full peak illumination. Fasting these 3 days each lunar month is an emphatic Prophetic Sunnah.",
                    recommendedDeeds = listOf(
                        "Fasting on the 13th, 14th, and 15th of $monthNameEn",
                        "Observing the brilliant full moon disc (Badr)",
                        "Night prayers and Dhikr under full lunar illumination"
                    ),
                    isSacredMonth = HijriDateCalculator.SACRED_MONTHS.contains(m),
                    isToday = diffDays in -1..1,
                    isUpcoming = diffDays >= 0
                )
            )
        }

        // 3. Add Significant Lunar Events: New Moon Crescent (Hilal) Sightings for each month
        for (m in 1..12) {
            val monthNameEn = HijriDateCalculator.HIJRI_MONTH_NAMES_EN.getOrElse(m - 1) { "Month $m" }
            val monthNameAr = HijriDateCalculator.HIJRI_MONTH_NAMES_AR.getOrElse(m - 1) { "" }

            val (gYear, gMonth, gDay) = HijriDateCalculator.convertHijriToGregorian(
                hijriYear = hijriYear,
                hijriMonth = m,
                hijriDay = 1
            )

            val eventCal = Calendar.getInstance().apply {
                set(gYear, gMonth - 1, gDay, 12, 0, 0)
                set(Calendar.MILLISECOND, 0)
            }

            val todayCal = Calendar.getInstance().apply {
                set(refYear, refMonth - 1, refDay, 12, 0, 0)
                set(Calendar.MILLISECOND, 0)
            }

            val diffMillis = eventCal.timeInMillis - todayCal.timeInMillis
            val diffDays = (diffMillis / (1000 * 60 * 60 * 24)).toInt()

            val sdf = SimpleDateFormat("EEEE, MMMM d, yyyy", Locale.US)
            val gregorianFormatted = sdf.format(eventCal.time)
            val dayOfWeekSdf = SimpleDateFormat("EEEE", Locale.US)
            val dayOfWeek = dayOfWeekSdf.format(eventCal.time)

            eventList.add(
                IslamicEventItem(
                    id = "hilal_sighting_${hijriYear}_$m",
                    titleEn = "Hilal Sighting & New Month: 1st $monthNameEn",
                    titleAr = "رؤية هلال غرة شهر $monthNameAr",
                    hijriDay = 1,
                    hijriMonth = m,
                    hijriMonthNameEn = monthNameEn,
                    hijriMonthNameAr = monthNameAr,
                    hijriYear = hijriYear,
                    hijriFormatted = "1 $monthNameEn $hijriYear AH",
                    gregorianYear = gYear,
                    gregorianMonth = gMonth,
                    gregorianDay = gDay,
                    gregorianFormatted = gregorianFormatted,
                    gregorianDayOfWeek = dayOfWeek,
                    daysRemaining = diffDays,
                    category = IslamicEventCategory.LUNAR_HILAL_SIGHTING,
                    moonPhaseName = "New Crescent (Hilal)",
                    moonPhaseEmoji = "🌒",
                    approxIllumination = 0.015,
                    iconEmoji = "🌒",
                    badgeLabel = "New Lunar Month",
                    badgeColorHex = 0xFFA855F7, // Violet
                    description = "The astronomical new crescent moon (Hilal) marking the official start of $monthNameEn. Crucial sighting night after sunset to confirm the Islamic calendar.",
                    recommendedDeeds = listOf(
                        "Looking for the young crescent moon after sunset",
                        "Reciting the Hilal Sighting Dua upon seeing the crescent",
                        "Setting Islamic monthly spiritual goals"
                    ),
                    isSacredMonth = HijriDateCalculator.SACRED_MONTHS.contains(m),
                    isToday = diffDays == 0,
                    isUpcoming = diffDays >= 0
                )
            )
        }

        // 4. Add Astronomical Lunar Highlights: Supermoons and Lunar Eclipses (Salat al-Khusoof)
        // Supermoons occur during closest perigee full moons (e.g. around mid-year full moons)
        val eclipseAndSupermoonDefs = listOf(
            LunarSpecialDef(
                hijriMonth = 3,
                hijriDay = 15,
                titleEn = "Perigee Supermoon (Super Badr)",
                titleAr = "القمر العملاق (بدر الحضيض الأقرب)",
                category = IslamicEventCategory.LUNAR_ASTRONOMICAL_ECLIPSE,
                iconEmoji = "✨",
                badgeLabel = "Astronomical Supermoon",
                badgeColorHex = 0xFFF59E0B,
                description = "The full moon coincides with lunar perigee (closest approach to Earth), appearing up to 14% larger and 30% brighter in the night sky.",
                recommendedDeeds = listOf(
                    "Contemplating the magnificent celestial creation of Allah",
                    "Observing lunar crater topography and maria",
                    "Qiyam al-Layl and Tasbeeh"
                ),
                approxIllumination = 1.0,
                moonPhaseName = "Perigee Supermoon",
                moonPhaseEmoji = "🌕"
            ),
            LunarSpecialDef(
                hijriMonth = 8,
                hijriDay = 14,
                titleEn = "Lunar Eclipse Window (Khusoof al-Qamar)",
                titleAr = "خسوف القمر (سنة صلاة الخسوف)",
                category = IslamicEventCategory.LUNAR_ASTRONOMICAL_ECLIPSE,
                iconEmoji = "🌘",
                badgeLabel = "Salat al-Khusoof",
                badgeColorHex = 0xFFEF4444, // Red
                description = "Lunar eclipse alignment where Earth's shadow falls across the full moon disc. In Islamic tradition, this sign calls the Ummah to perform Salat al-Khusoof (Eclipse Prayer).",
                recommendedDeeds = listOf(
                    "Performing congregational Salat al-Khusoof (Eclipse Prayer)",
                    "Prolonged Ruku and Sujood during eclipse",
                    "Repentance, charity, freeing slaves / helping the distressed"
                ),
                approxIllumination = 0.98,
                moonPhaseName = "Lunar Eclipse Window",
                moonPhaseEmoji = "🌘"
            ),
            LunarSpecialDef(
                hijriMonth = 9,
                hijriDay = 15,
                titleEn = "Ramadan Super Full Moon (Badr Ramadan)",
                titleAr = "بدر شهر رمضان المبارك الأبهى",
                category = IslamicEventCategory.LUNAR_ASTRONOMICAL_ECLIPSE,
                iconEmoji = "🌕",
                badgeLabel = "Ramadan Mid-Point",
                badgeColorHex = 0xFF10B981,
                description = "The halfway milestone of the holy month of Ramadan, illuminating mosques worldwide with pure silver moonlight during Taraweeh prayers.",
                recommendedDeeds = listOf(
                    "Renewing Ramadan fasting stamina and intentions",
                    "Intensifying Quran recitation for the 2nd half",
                    "Generous Iftar sponsorship and Sadaqah"
                ),
                approxIllumination = 1.0,
                moonPhaseName = "Full Moon (Badr)",
                moonPhaseEmoji = "🌕"
            )
        )

        eclipseAndSupermoonDefs.forEach { def ->
            val (gYear, gMonth, gDay) = HijriDateCalculator.convertHijriToGregorian(
                hijriYear = hijriYear,
                hijriMonth = def.hijriMonth,
                hijriDay = def.hijriDay
            )

            val eventCal = Calendar.getInstance().apply {
                set(gYear, gMonth - 1, gDay, 12, 0, 0)
                set(Calendar.MILLISECOND, 0)
            }

            val todayCal = Calendar.getInstance().apply {
                set(refYear, refMonth - 1, refDay, 12, 0, 0)
                set(Calendar.MILLISECOND, 0)
            }

            val diffMillis = eventCal.timeInMillis - todayCal.timeInMillis
            val diffDays = (diffMillis / (1000 * 60 * 60 * 24)).toInt()

            val sdf = SimpleDateFormat("EEEE, MMMM d, yyyy", Locale.US)
            val gregorianFormatted = sdf.format(eventCal.time)
            val dayOfWeekSdf = SimpleDateFormat("EEEE", Locale.US)
            val dayOfWeek = dayOfWeekSdf.format(eventCal.time)

            val monthNameEn = HijriDateCalculator.HIJRI_MONTH_NAMES_EN.getOrElse(def.hijriMonth - 1) { "Unknown" }
            val monthNameAr = HijriDateCalculator.HIJRI_MONTH_NAMES_AR.getOrElse(def.hijriMonth - 1) { "" }
            val hijriFormatted = "${def.hijriDay} $monthNameEn $hijriYear AH"

            eventList.add(
                IslamicEventItem(
                    id = "astro_${hijriYear}_${def.hijriMonth}_${def.hijriDay}",
                    titleEn = def.titleEn,
                    titleAr = def.titleAr,
                    hijriDay = def.hijriDay,
                    hijriMonth = def.hijriMonth,
                    hijriMonthNameEn = monthNameEn,
                    hijriMonthNameAr = monthNameAr,
                    hijriYear = hijriYear,
                    hijriFormatted = hijriFormatted,
                    gregorianYear = gYear,
                    gregorianMonth = gMonth,
                    gregorianDay = gDay,
                    gregorianFormatted = gregorianFormatted,
                    gregorianDayOfWeek = dayOfWeek,
                    daysRemaining = diffDays,
                    category = def.category,
                    moonPhaseName = def.moonPhaseName,
                    moonPhaseEmoji = def.moonPhaseEmoji,
                    approxIllumination = def.approxIllumination,
                    iconEmoji = def.iconEmoji,
                    badgeLabel = def.badgeLabel,
                    badgeColorHex = def.badgeColorHex,
                    description = def.description,
                    recommendedDeeds = def.recommendedDeeds,
                    isSacredMonth = HijriDateCalculator.SACRED_MONTHS.contains(def.hijriMonth),
                    isToday = diffDays == 0,
                    isUpcoming = diffDays >= 0
                )
            )
        }

        // Sort chronologically by Gregorian date (by Julian Day / daysRemaining)
        return eventList.sortedWith(
            compareBy<IslamicEventItem> { it.gregorianYear }
                .thenBy { it.gregorianMonth }
                .thenBy { it.gregorianDay }
                .thenBy { it.category.ordinal }
        )
    }

    /**
     * Fetches all upcoming events spanning the current Hijri year and the next Hijri year,
     * prioritizing upcoming items chronologically.
     */
    fun getUpcomingAndAnnualEvents(
        refYear: Int,
        refMonth: Int,
        refDay: Int
    ): Pair<Int, List<IslamicEventItem>> {
        val currentHijriResult = HijriDateCalculator.convertGregorianDate(refYear, refMonth, refDay)
        val currentHijriYear = currentHijriResult.hijriYear

        // Fetch for current year and next year to ensure full 365-day forward visibility
        val currentYearEvents = getEventsForHijriYear(currentHijriYear, refYear, refMonth, refDay)
        val nextYearEvents = getEventsForHijriYear(currentHijriYear + 1, refYear, refMonth, refDay)

        val combined = (currentYearEvents + nextYearEvents)
            .distinctBy { "${it.titleEn}_${it.hijriYear}_${it.hijriMonth}_${it.hijriDay}" }
            .sortedWith(
                compareBy<IslamicEventItem> { it.gregorianYear }
                    .thenBy { it.gregorianMonth }
                    .thenBy { it.gregorianDay }
            )

        return Pair(currentHijriYear, combined)
    }

    /**
     * Finds the next immediate upcoming major Islamic holiday or significant event.
     */
    fun getNextUpcomingEvent(
        refYear: Int,
        refMonth: Int,
        refDay: Int
    ): IslamicEventItem? {
        val (_, events) = getUpcomingAndAnnualEvents(refYear, refMonth, refDay)
        return events.firstOrNull { it.daysRemaining >= 0 }
    }

    // Helper internal definition classes
    private data class CanonicalEventDef(
        val hijriMonth: Int,
        val hijriDay: Int,
        val titleEn: String,
        val titleAr: String,
        val category: IslamicEventCategory,
        val iconEmoji: String,
        val badgeLabel: String,
        val badgeColorHex: Long,
        val description: String,
        val recommendedDeeds: List<String>,
        val approxIllumination: Double,
        val moonPhaseName: String,
        val moonPhaseEmoji: String
    )

    private data class LunarSpecialDef(
        val hijriMonth: Int,
        val hijriDay: Int,
        val titleEn: String,
        val titleAr: String,
        val category: IslamicEventCategory,
        val iconEmoji: String,
        val badgeLabel: String,
        val badgeColorHex: Long,
        val description: String,
        val recommendedDeeds: List<String>,
        val approxIllumination: Double,
        val moonPhaseName: String,
        val moonPhaseEmoji: String
    )
}
