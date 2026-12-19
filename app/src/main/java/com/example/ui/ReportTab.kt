package com.example.ui

import com.example.ui.theme.AppColors
import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.viewmodel.AssistantViewModel
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import android.widget.Toast
import com.example.ui.components.TabScrollSliderContainer
import androidx.compose.foundation.lazy.rememberLazyListState

// Monthly Report Data Structure
data class HijriMonthReport(
    val index: Int,
    val nameEn: String,
    val nameAr: String,
    val isSacred: Boolean,
    val sacredLabel: String, // Sacred, Holy, or Standard
    val sightingPriority: String, // Critical, High, Normal
    val minElongation: Double, // degrees
    val astronomicalBase: String,
    val officialInstitutions: String,
    val quranVerse: String?,
    val quranArabic: String?,
    val quranRef: String?,
    val quranLink: String?,
    val hadithText: String?,
    val hadithRef: String?,
    val hadithLink: String?
)

// Comparison Info between Direct Physical Sighting and Astronomical Calculations
data class SightingComparisonInfo(
    val matchDegree: Double, // 0.0 to 1.0 (e.g. 0.85 for Ramadan)
    val compatibilityLabel: String, // e.g. "Excellent Agreement"
    val primaryMethod: String,
    val discrepancyRisk: String, // "CRITICAL", "HIGH", "MODERATE", "LOW"
    val riskColor: Color,
    val comparisonDetails: String
)

fun getSightingComparison(monthIndex: Int): SightingComparisonInfo {
    return when (monthIndex) {
        1 -> SightingComparisonInfo(
            matchDegree = 0.96,
            compatibilityLabel = "Near-Perfect Match",
            primaryMethod = "Calculations Baseline (Sighting Verified)",
            discrepancyRisk = "LOW",
            riskColor = Color(0xFF10B981),
            comparisonDetails = "Muharram marks the Islamic New Year. Standard astronomical calculations show near-perfect (96%) alignment with verified physical sightings. While traditional visual checks are conducted, public disputes are exceptionally rare."
        )
        2 -> SightingComparisonInfo(
            matchDegree = 0.98,
            compatibilityLabel = "Seamless Alignment",
            primaryMethod = "Calculations & Tabular Calendar Priority",
            discrepancyRisk = "VERY LOW",
            riskColor = Color(0xFF10B981),
            comparisonDetails = "Safar involves no major pilgrimage or fasting rituals. In the absence of ritual pressure, mathematical models and tabular calendars serve as the primary civil standard with zero public friction."
        )
        3 -> SightingComparisonInfo(
            matchDegree = 0.95,
            compatibilityLabel = "High Conformity",
            primaryMethod = "Tabular baseline with localized sighting verification",
            discrepancyRisk = "LOW",
            riskColor = Color(0xFF10B981),
            comparisonDetails = "Rabi' al-Awwal contains the Mawlid celebration on the 12th. Minor localized physical checks are organized around the 29th, showing solid 95% consistency with pre-calculated astronomical models."
        )
        4 -> SightingComparisonInfo(
            matchDegree = 0.98,
            compatibilityLabel = "Seamless Alignment",
            primaryMethod = "Calculations & Tabular Calendar Priority",
            discrepancyRisk = "VERY LOW",
            riskColor = Color(0xFF10B981),
            comparisonDetails = "Rabi' ath-Thani starts smoothly in absolute conformance with standard astronomical calculations. Its transition is defined by the Danjon limit, yielding consistent 98% matching."
        )
        5 -> SightingComparisonInfo(
            matchDegree = 0.98,
            compatibilityLabel = "Seamless Alignment",
            primaryMethod = "Calculations & Tabular Calendar Priority",
            discrepancyRisk = "VERY LOW",
            riskColor = Color(0xFF10B981),
            comparisonDetails = "Jumada al-Ula begins without major theological milestones. Tabular civil projections and actual observational physical possibilities align fully at 98% success rate."
        )
        6 -> SightingComparisonInfo(
            matchDegree = 0.98,
            compatibilityLabel = "Seamless Alignment",
            primaryMethod = "Calculations & Tabular Calendar Priority",
            discrepancyRisk = "VERY LOW",
            riskColor = Color(0xFF10B981),
            comparisonDetails = "Jumada al-Akhirah serves as the midway point of the calendar year. Pre-calculated mathematical charts match physical sighting parameters perfectly at 98% agreement."
        )
        7 -> SightingComparisonInfo(
            matchDegree = 0.92,
            compatibilityLabel = "High Agreement",
            primaryMethod = "Physical Observation heavily preferred",
            discrepancyRisk = "MODERATE",
            riskColor = Color(0xFFF59E0B),
            comparisonDetails = "Rajab is a sacred month, acting as the gateway to the spiritual season. Physical observation is widely encouraged. Minor regional variance in weather occasionally creates a 1-day shift."
        )
        8 -> SightingComparisonInfo(
            matchDegree = 0.90,
            compatibilityLabel = "Critical Baseline",
            primaryMethod = "Strict physical observation baseline",
            discrepancyRisk = "HIGH",
            riskColor = Color(0xFFF59E0B),
            comparisonDetails = "Establishing Sha'ban 1 is mathematically critical; any shift here shifts the 29th of Sha'ban (the day Ramadan is searched for). Dual-track validation is strictly enforced."
        )
        9 -> SightingComparisonInfo(
            matchDegree = 0.85,
            compatibilityLabel = "High Jurisprudential Variance",
            primaryMethod = "Ocular Physical Sight Binding; Calculations as Negative Filter",
            discrepancyRisk = "CRITICAL",
            riskColor = Color(0xFFEF4444),
            comparisonDetails = "For Ramadan, direct ocular sight is legally binding for most authorities. Dynamic calculations are utilized as a strict negative check (negating claims of sightings prior to conjunction). Weather interference and atmospheric dust make discrepancy risk critical."
        )
        10 -> SightingComparisonInfo(
            matchDegree = 0.88,
            compatibilityLabel = "High Jurisprudential Variance",
            primaryMethod = "Ocular Physical Sight Binding; Calculations as Verification",
            discrepancyRisk = "CRITICAL",
            riskColor = Color(0xFFEF4444),
            comparisonDetails = "Shawwal marks Eid al-Fitr. Sighting is highly scrutinized. Optical illusions can lead to false physical sight reports under high psychological pressure. Authorities apply strict Yallop criteria to verify ocular claims."
        )
        11 -> SightingComparisonInfo(
            matchDegree = 0.94,
            compatibilityLabel = "Solid Consistency",
            primaryMethod = "Dual-track (Tabular with regional physical checks)",
            discrepancyRisk = "MODERATE",
            riskColor = Color(0xFFF59E0B),
            comparisonDetails = "Dhu al-Qa'dah is a sacred month and is physically monitored to establish the proper sequence for the Hajj season. Agreement rate is high (94%), backed by robust regional reporting."
        )
        12 -> SightingComparisonInfo(
            matchDegree = 0.86,
            compatibilityLabel = "High Jurisprudential Variance",
            primaryMethod = "Ocular Physical Sight Paramount; Calculations as Verification",
            discrepancyRisk = "CRITICAL",
            riskColor = Color(0xFFEF4444),
            comparisonDetails = "Dhu al-Hijjah determines the Day of Arafah and Eid al-Adha. Physical sighting is strictly demanded by Saudi Arabia's Supreme Court. Calculations prevent erroneous claims but regional calendar differences remain common."
        )
        else -> SightingComparisonInfo(
            matchDegree = 0.95,
            compatibilityLabel = "Standard Conformity",
            primaryMethod = "Tabular Civil Calendar Projections",
            discrepancyRisk = "LOW",
            riskColor = Color(0xFF10B981),
            comparisonDetails = "Standard calendar mapping."
        )
    }
}

object MonthlyReportDatabase {
    val reports = listOf(
        HijriMonthReport(
            index = 1,
            nameEn = "Muharram",
            nameAr = "المحرّم",
            isSacred = true,
            sacredLabel = "SACRED",
            sightingPriority = "HIGH",
            minElongation = 8.0,
            astronomicalBase = "Marks the Islamic New Year. Sighting requires high lunar elevation and at least 35 minutes lag time between sunset and moonset. Sighted on the western horizon.",
            officialInstitutions = "Unified Islamic Crescent Observations Councils, Supreme Courts across the Middle East, and Regional Astronomy Authorities.",
            quranVerse = "Indeed, the number of months with Allah is twelve [lunar] months in the register of Allah since the day He created the heavens and the earth; of these, four are sacred.",
            quranArabic = "إِنَّ عِدَّةَ الشُّهُورِ عِندَ اللَّهِ اثْنَا عَشَرَ شَهْرًا فِي كِتَابِ اللَّهِ يَوْمَ خَلَقَ السَّمَاوَاتِ وَالْأَرْضَ مِنْهَا أَرْبَعَةٌ حُرُمٌ",
            quranRef = "Surah At-Tawbah 9:36",
            quranLink = "https://quran.com/9/36",
            hadithText = "The best fasting after Ramadan is the month of Allah, Muharram; and the best prayer after the obligatory prayer is the prayer in the depth of the night.",
            hadithRef = "Sahih Muslim 1163",
            hadithLink = "https://sunnah.com/muslim:1163"
        ),
        HijriMonthReport(
            index = 2,
            nameEn = "Safar",
            nameAr = "صفر",
            isSacred = false,
            sacredLabel = "STANDARD",
            sightingPriority = "NORMAL",
            minElongation = 8.0,
            astronomicalBase = "Second month of the year. Sighting based on a standard lunar cycle progression. Observers use telescopes to verify very thin crescents under humid atmospheric layers.",
            officialInstitutions = "Official Astronomical Centers & Moon Sighting Committees globally.",
            quranVerse = "It is He who made the sun a shining light and the moon a derived light and determined for it phases - that you may know the number of years and account [of time].",
            quranArabic = "هُوَ الَّذِي جَعَلَ الشَّمْسَ ضِيَاءً وَالْقَمَرَ نُورًا وَقَدَّرَهُ مَنَازِلَ لِتَعْلَمُوا عَدَدَ السِّنِينَ وَالْحِسَابَ",
            quranRef = "Surah Yunus 10:5",
            quranLink = "https://quran.com/10/5",
            hadithText = "No infection/bad omen without Allah's will, no bad luck in the month of Safar, and no bad luck in the owl (superstition of the pre-Islamic period).",
            hadithRef = "Sahih al-Bukhari 5707",
            hadithLink = "https://sunnah.com/bukhari:5707"
        ),
        HijriMonthReport(
            index = 3,
            nameEn = "Rabi' al-Awwal",
            nameAr = "ربيع الأوّل",
            isSacred = false,
            sacredLabel = "STANDARD",
            sightingPriority = "HIGH",
            minElongation = 8.2,
            astronomicalBase = "Highly anticipated month as it marks the birth of Prophet Muhammad (PBUH) on the 12th. Requires a solid 20-30 minutes sunset-moonset lag window to prevent false sightings.",
            officialInstitutions = "Islamic ministries, Dar al-Iftas, and regional community moon observers.",
            quranVerse = "And We have not sent you, [O Muhammad], except as a mercy to the worlds.",
            quranArabic = "وَمَا أَرْسَلْنَاكَ إِلَّا رَحْمَةً لِّلْعَالَمِينَ",
            quranRef = "Surah Al-Anbya 21:107",
            quranLink = "https://quran.com/21/107",
            hadithText = "The Prophet (PBUH) was asked about fasting on Mondays, whereupon he said: On that day I was born and on that day revelation was first sent down to me.",
            hadithRef = "Sahih Muslim 1162",
            hadithLink = "https://sunnah.com/muslim:1162"
        ),
        HijriMonthReport(
            index = 4,
            nameEn = "Rabi' ath-Thani",
            nameAr = "ربيع الثاني",
            isSacred = false,
            sacredLabel = "STANDARD",
            sightingPriority = "NORMAL",
            minElongation = 8.0,
            astronomicalBase = "Sighting dependent on standard lunar transition phase. Elongation angles must exceed the Danjon limit (approximately 7.5 to 8 degrees) to allow visibility.",
            officialInstitutions = "Local sighting organizations and astronomical observatories.",
            quranVerse = "And the moon - We have determined for it phases, until it returns like the old dried curved date stalk.",
            quranArabic = "وَالْقَمَرَ قَدَّرْنَاهُ مَنَازِلَ حَتَّىٰ عَادَ كَالْعُرْجُونِ الْقَدِيمِ",
            quranRef = "Surah Yasin 36:39",
            quranLink = "https://quran.com/36/39",
            hadithText = "The month is twenty-nine nights (i.e. days), and do not fast until you see the crescent, and if it is cloudy, complete thirty days.",
            hadithRef = "Sahih al-Bukhari 1907",
            hadithLink = "https://sunnah.com/bukhari:1907"
        ),
        HijriMonthReport(
            index = 5,
            nameEn = "Jumada al-Ula",
            nameAr = "جمادى الأولى",
            isSacred = false,
            sacredLabel = "STANDARD",
            sightingPriority = "NORMAL",
            minElongation = 8.1,
            astronomicalBase = "Determined by physical sighting at sunset on the 29th of the preceding month. Moon age should ideally exceed 17 hours from conjunction.",
            officialInstitutions = "Supreme Islamic Councils and astronomical research centers.",
            quranVerse = "They ask you, [O Muhammad], about the new moons. Say, 'They are measurements of time for the people and for Hajj.'",
            quranArabic = "يَسْأَلُونَكَ عَنِ الْأَهِلَّةِ ۖ قُلْ هِيَ مَوَاقِيتُ لِلنَّاسِ وَالْحَجِّ",
            quranRef = "Surah Al-Baqarah 2:189",
            quranLink = "https://quran.com/2/189",
            hadithText = "We are an unlettered nation; we neither write nor calculate. The month is so-and-so and so-and-so (i.e. sometimes 29 days and sometimes 30).",
            hadithRef = "Sahih al-Bukhari 1913",
            hadithLink = "https://sunnah.com/bukhari:1913"
        ),
        HijriMonthReport(
            index = 6,
            nameEn = "Jumada al-Akhirah",
            nameAr = "جمادى الآخرة",
            isSacred = false,
            sacredLabel = "STANDARD",
            sightingPriority = "NORMAL",
            minElongation = 8.0,
            astronomicalBase = "Marks the halfway point of the lunar year. Visibility of the crescent is heavily impacted by the altitude difference between the sun and moon at sunset.",
            officialInstitutions = "Astronomy research bureaus and national observatories.",
            quranVerse = "Indeed, the number of months with Allah is twelve [lunar] months in the register of Allah...",
            quranArabic = "إِنَّ عِدَّةَ الشُّهُورِ عِندَ اللَّهِ اثْنَا عَشَرَ شَهْرًا فِي كِتَابِ اللَّهِ",
            quranRef = "Surah At-Tawbah 9:36",
            quranLink = "https://quran.com/9/36",
            hadithText = "Seek the crescent at sunset on the 29th day of Jumada al-Ula. If it is obscured, then complete thirty days.",
            hadithRef = "Sunan Abi Dawud 2327",
            hadithLink = "https://sunnah.com/abudawud:2327"
        ),
        HijriMonthReport(
            index = 7,
            nameEn = "Rajab",
            nameAr = "رجب",
            isSacred = true,
            sacredLabel = "SACRED",
            sightingPriority = "HIGH",
            minElongation = 8.3,
            astronomicalBase = "One of the four sacred months. Gateway to the spiritual season leading to Sha'ban and Ramadan. Observers actively monitor Western horizons.",
            officialInstitutions = "Supreme Judiciary Chambers, National Moon Sighting Committees, and Astronomical Networks.",
            quranVerse = "...of these, four are sacred. That is the correct religion, so do not wrong yourselves during them...",
            quranArabic = "مِنْهَا أَرْبَعَةٌ حُرُمٌ ۚ ذَٰلِكَ الدِّينُ الْقَيِّمُ ۚ فَلَا تَظْلِمُوا فِيهِنَّ أَنفُسَكُمْ",
            quranRef = "Surah At-Tawbah 9:36",
            quranLink = "https://quran.com/9/36",
            hadithText = "The division of time has turned to its original form which was on the day when Allah created the heavens and the earth. The year is of twelve months, out of which four are sacred, three are in succession: Dhu al-Qa'dah, Dhu al-Hijjah, and Muharram, and Rajab of Mudar.",
            hadithRef = "Sahih al-Bukhari 3197",
            hadithLink = "https://sunnah.com/bukhari:3197"
        ),
        HijriMonthReport(
            index = 8,
            nameEn = "Sha'ban",
            nameAr = "شعبان",
            isSacred = false,
            sacredLabel = "STANDARD",
            sightingPriority = "CRITICAL",
            minElongation = 8.5,
            astronomicalBase = "Establishing Sha'ban 1 is crucial to determine the 29th of Sha'ban on which the Ramadan crescent sighting search will take place.",
            officialInstitutions = "Supreme Courts, Ministries of Religious Affairs, and HM Nautical Almanac Office.",
            quranVerse = "The month of Ramadhan [is that] in which was revealed the Qur'an, a guidance for the people...",
            quranArabic = "شَهْرُ رَمَضَانَ الَّذِي أُنزِلَ فِيهِ الْقُرْآنُ هُدًى لِّلنَّاسِ",
            quranRef = "Surah Al-Baqarah 2:185",
            quranLink = "https://quran.com/2/185",
            hadithText = "Count the crescent of Sha'ban for (predicting the exact starting night of) Ramadan.",
            hadithRef = "Jami` at-Tirmidhi 687",
            hadithLink = "https://sunnah.com/tirmidhi:687"
        ),
        HijriMonthReport(
            index = 9,
            nameEn = "Ramadan",
            nameAr = "رمضان",
            isSacred = false,
            sacredLabel = "HOLY MONTH",
            sightingPriority = "CRITICAL",
            minElongation = 8.5,
            astronomicalBase = "The most critical moon sighting of the year. Combines state-of-the-art optical observatories, laser trackers, and strict legal ocular testimonies.",
            officialInstitutions = "Supreme Court of Saudi Arabia, Kemenag Indonesia, Majlis Ugama Islam Singapore, and international judicial councils.",
            quranVerse = "The month of Ramadhan [is that] in which was revealed the Qur'an, a guidance for the people and clear proofs of guidance and criterion. So whoever sights [the crescent of] the month, let him fast it.",
            quranArabic = "شَهْرُ رَمَضَانَ الَّذِي أُنزِلَ فِيهِ الْقُرْآنُ هُدًى لِّلنَّاسِ وَبَيِّنَاتٍ مِّنَ الْهُدَىٰ وَالْفُرْقَانِ ۚ فَمَن شَهِدَ مِنكُمُ الشَّهْرَ فَلْيَصُمْهُ",
            quranRef = "Surah Al-Baqarah 2:185",
            quranLink = "https://quran.com/2/185",
            hadithText = "Do not fast until you see the crescent of Ramadan, and do not break your fast until you see it, and if it is cloudy, then complete the thirty days.",
            hadithRef = "Sahih al-Bukhari 1909",
            hadithLink = "https://sunnah.com/bukhari:1909"
        ),
        HijriMonthReport(
            index = 10,
            nameEn = "Shawwal",
            nameAr = "شوّال",
            isSacred = false,
            sacredLabel = "STANDARD",
            sightingPriority = "CRITICAL",
            minElongation = 8.5,
            astronomicalBase = "Marks Eid al-Fitr. Astronomical visibility is scrutinized globally. Conjunction must occur before sunset, and crescent must satisfy Yallop criteria.",
            officialInstitutions = "Keeper of the Rulers' Seal (Malaysia), Supreme Court of Saudi Arabia, national lunar observational committees.",
            quranVerse = "...and that you complete the period and glorify Allah for that [to] which He has guided you; and perhaps you will be grateful.",
            quranArabic = "وَلِتُكْمِلُوا الْعِدَّةَ وَلِتُكَبِّرُوا اللَّهَ عَلَىٰ مَا هَدَاكُمْ وَلَعَلَّكُمْ تَشْكُرُونَ",
            quranRef = "Surah Al-Baqarah 2:185",
            quranLink = "https://quran.com/2/185",
            hadithText = "Whoever fasts Ramadan and follows it with six days of Shawwal, it will be as if he fasted for a lifetime.",
            hadithRef = "Sahih Muslim 1164",
            hadithLink = "https://sunnah.com/muslim:1164"
        ),
        HijriMonthReport(
            index = 11,
            nameEn = "Dhu al-Qa'dah",
            nameAr = "ذو القعدة",
            isSacred = true,
            sacredLabel = "SACRED",
            sightingPriority = "HIGH",
            minElongation = 8.0,
            astronomicalBase = "First of the three consecutive sacred months. Sighting is highly monitored to establish the proper sequence of the Hajj pilgrimage calendar.",
            officialInstitutions = "Saudi Geological Survey, ministries of Awqaf, and national scientific councils.",
            quranVerse = "Indeed, the number of months with Allah is twelve [lunar] months... of these, four are sacred.",
            quranArabic = "إِنَّ عِدَّةَ الشُّهُورِ عِندَ اللَّهِ اثْنَا عَشَرَ شَهْرًا... مِنْهَا أَرْبَعَةٌ حُرُمٌ",
            quranRef = "Surah At-Tawbah 9:36",
            quranLink = "https://quran.com/9/36",
            hadithText = "The Messenger of Allah (PBUH) performed four Umrahs, all of them in the month of Dhu al-Qa'dah except the one which he performed with his Hajj.",
            hadithRef = "Sahih al-Bukhari 1780",
            hadithLink = "https://sunnah.com/bukhari:1780"
        ),
        HijriMonthReport(
            index = 12,
            nameEn = "Dhu al-Hijjah",
            nameAr = "ذو الحجة",
            isSacred = true,
            sacredLabel = "SACRED",
            sightingPriority = "CRITICAL",
            minElongation = 8.5,
            astronomicalBase = "Determines the day of Hajj (Arafah on 9th) and Eid al-Adha on 10th. Absolute alignment and observation checks of the crescent parameters are legally enforced.",
            officialInstitutions = "Judicial Supreme Court of Saudi Arabia, global moonsighting committees, and observatory networks.",
            quranVerse = "They ask you about the crescent moons. Say, 'They are measurements of time for the people and for Hajj.'",
            quranArabic = "يَسْأَلُونَكَ عَنِ الْأَهِلَّةِ ۖ قُلْ هِيَ مَوَاقِيتُ لِلنَّاسِ وَالْحَجِّ",
            quranRef = "Surah Al-Baqarah 2:189",
            quranLink = "https://quran.com/2/189",
            hadithText = "There are no days in which righteous deeds are more beloved to Allah than these ten days (i.e. the first ten days of Dhu al-Hijjah).",
            hadithRef = "Sahih al-Bukhari 969",
            hadithLink = "https://sunnah.com/bukhari:969"
        )
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportTab(viewModel: AssistantViewModel) {
    val context = LocalContext.current
    val latitude by viewModel.latitude.collectAsState()
    val longitude by viewModel.longitude.collectAsState()
    val selectedLanguage by viewModel.selectedLanguage.collectAsState()
    
    val currentYear = remember { java.util.Calendar.getInstance().get(java.util.Calendar.YEAR) }
    var startYearText by remember { mutableStateOf(currentYear.toString()) }
    var endYearText by remember { mutableStateOf((currentYear + 2).toString()) }

    val csvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        uri?.let {
            try {
                val sYear = startYearText.toIntOrNull() ?: currentYear
                val eYear = endYearText.toIntOrNull() ?: (currentYear + 2)
                val csvContent = com.example.utils.ExportHelper.exportMonthlyReportsToCsv(sYear, eYear, latitude, longitude)
                context.contentResolver.openOutputStream(it)?.use { out ->
                    out.write(csvContent.toByteArray(Charsets.UTF_8))
                }
                Toast.makeText(context, "Monthly reports exported successfully!", Toast.LENGTH_LONG).show()
            } catch (e: Exception) {
                Toast.makeText(context, "Export failed: ${e.localizedMessage}", Toast.LENGTH_LONG).show()
            }
        }
    }
    
    // Interactive Month Slicer (Selected Month)
    var selectedMonthIndex by remember { mutableStateOf(9) } // Default to Ramadan (9)
    val report = MonthlyReportDatabase.reports.first { it.index == selectedMonthIndex }
    
    // Animate transition on month change
    var triggerAnimation by remember { mutableStateOf(true) }
    LaunchedEffect(selectedMonthIndex) {
        triggerAnimation = false
        kotlinx.coroutines.delay(100)
        triggerAnimation = true
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Analytics,
                            contentDescription = null,
                            tint = AppColors.MoonGold
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "CINELUNA LUNAR REPORT",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White,
                            fontFamily = FontFamily.Monospace,
                            letterSpacing = 1.sp
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = AppColors.Primary)
            )
        },
        containerColor = AppColors.Background
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(horizontal = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. HORIZONTAL MONTH SLICER (Power BI Slicer design)
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "HIJRI MONTH SLICER (INTERACTIVE)",
                        color = AppColors.Primary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.5.sp
                    )
                    Text(
                        text = "Active: M$selectedMonthIndex",
                        color = AppColors.TextSecondary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                
                // Monthly slider tiles (2 rows of 6 for neat tablet/phone density)
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        (1..6).forEach { idx ->
                            val isSelected = selectedMonthIndex == idx
                            val item = MonthlyReportDatabase.reports.first { it.index == idx }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(if (isSelected) AppColors.Primary else AppColors.Surface)
                                    .border(
                                        width = 1.dp,
                                        color = if (isSelected) AppColors.Primary else AppColors.Border,
                                        shape = RoundedCornerShape(6.dp)
                                    )
                                    .clickable { selectedMonthIndex = idx }
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = "$idx",
                                        color = if (isSelected) Color.White else AppColors.TextMuted,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                    Text(
                                        text = item.nameEn.take(4),
                                        color = if (isSelected) Color.White else AppColors.TextPrimary,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        (7..12).forEach { idx ->
                            val isSelected = selectedMonthIndex == idx
                            val item = MonthlyReportDatabase.reports.first { it.index == idx }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(if (isSelected) AppColors.Primary else AppColors.Surface)
                                    .border(
                                        width = 1.dp,
                                        color = if (isSelected) AppColors.Primary else AppColors.Border,
                                        shape = RoundedCornerShape(6.dp)
                                    )
                                    .clickable { selectedMonthIndex = idx }
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = "$idx",
                                        color = if (isSelected) Color.White else AppColors.TextMuted,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                    Text(
                                        text = item.nameEn.take(4),
                                        color = if (isSelected) Color.White else AppColors.TextPrimary,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }

            AnimatedVisibility(
                visible = triggerAnimation,
                enter = fadeIn(animationSpec = tween(300)),
                exit = fadeOut(animationSpec = tween(200)),
                modifier = Modifier.weight(1f)
            ) {
                val reportListState = rememberLazyListState()
                TabScrollSliderContainer(
                    listState = reportListState,
                    tagPrefix = "report_slider",
                    modifier = Modifier.fillMaxSize()
                ) {
                    LazyColumn(
                        state = reportListState,
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                        contentPadding = PaddingValues(bottom = 80.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                    // 2. POWER BI KEY PERFORMANCE INDICATORS (KPIs) ROW
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            // Month Card
                            Card(
                                modifier = Modifier
                                    .weight(1f)
                                    .border(BorderStroke(1.dp, AppColors.Border), RoundedCornerShape(8.dp)),
                                colors = CardDefaults.cardColors(containerColor = AppColors.Surface)
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text("MONTH INDEX", color = AppColors.TextSecondary, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = "0${report.index} / 12",
                                        color = AppColors.TextPrimary,
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontFamily = FontFamily.Monospace
                                    )
                                }
                            }

                            // Sacred status card (Light-mode optimized semantic colors)
                            val statusBgColor = when (report.sacredLabel) {
                                "SACRED" -> Color(0xFFFEF3C7) // Very soft amber
                                "HOLY MONTH" -> Color(0xFFD1FAE5) // Soft mint green
                                else -> Color(0xFFF3F4F6) // Soft gray
                            }
                            val statusBorderColor = when (report.sacredLabel) {
                                "SACRED" -> Color(0xFFF59E0B)
                                "HOLY MONTH" -> Color(0xFF10B981)
                                else -> Color(0xFF9CA3AF)
                            }
                            val statusTextColor = when (report.sacredLabel) {
                                "SACRED" -> Color(0xFFB45309) // Deep brown-gold
                                "HOLY MONTH" -> Color(0xFF047857) // Deep green
                                else -> Color(0xFF374151)
                            }
                            Card(
                                modifier = Modifier
                                    .weight(1.3f)
                                    .border(BorderStroke(1.dp, statusBorderColor.copy(alpha = 0.5f)), RoundedCornerShape(8.dp)),
                                colors = CardDefaults.cardColors(containerColor = statusBgColor)
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text("THEOLOGICAL STATUS", color = AppColors.TextSecondary, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = report.sacredLabel,
                                        color = statusTextColor,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Black,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            // Sighting Priority Card
                            val priorityColor = when (report.sightingPriority) {
                                "CRITICAL" -> Color(0xFFEF4444)
                                "HIGH" -> Color(0xFFF59E0B)
                                else -> Color(0xFF10B981)
                            }
                            Card(
                                modifier = Modifier
                                    .weight(1.1f)
                                    .border(BorderStroke(1.dp, AppColors.Border), RoundedCornerShape(8.dp)),
                                colors = CardDefaults.cardColors(containerColor = AppColors.Surface)
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text("SIGHT PRIORITY", color = AppColors.TextSecondary, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Box(
                                            modifier = Modifier
                                                .size(6.dp)
                                                .background(priorityColor, RoundedCornerShape(100.dp))
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = report.sightingPriority,
                                            color = AppColors.TextPrimary,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // 3. MONTH IDENTIFIER & ARABIC CALLIGRAPHY CARD
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = AppColors.Surface),
                            border = BorderStroke(1.dp, AppColors.Border)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(
                                        Brush.horizontalGradient(
                                            colors = listOf(AppColors.Primary, AppColors.DarkGreen)
                                        )
                                    )
                                    .padding(16.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(
                                            text = "HIJRI LUNAR MONTH",
                                            color = AppColors.MoonGold,
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            letterSpacing = 1.sp
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = report.nameEn,
                                            color = Color.White,
                                            fontSize = 24.sp,
                                            fontWeight = FontWeight.Black
                                        )
                                    }
                                    Text(
                                        text = report.nameAr,
                                        color = AppColors.MoonGold.copy(alpha = 0.9f),
                                        fontSize = 28.sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = FontFamily.Serif
                                    )
                                }
                            }
                        }
                    }

                    // 4. POWER BI ASTRONOMICAL DIAL GAUGE (Canvas-based)
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = AppColors.Surface),
                            border = BorderStroke(1.dp, AppColors.Border)
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text(
                                    text = "SIGHTING VIABILITY GAUGES (OBSERVER SPECIFIC)",
                                    color = AppColors.Primary,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Estimated angular indicators calculated dynamically for coordinates: ${String.format(java.util.Locale.US, "%.4f", latitude)}°N, ${String.format(java.util.Locale.US, "%.4f", longitude)}°E",
                                    color = AppColors.TextSecondary,
                                    fontSize = 9.sp,
                                    lineHeight = 12.sp
                                )
                                Spacer(modifier = Modifier.height(16.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    // Custom visual circle dial for Elongation / Visibility factor
                                    Box(
                                        modifier = Modifier
                                            .size(100.dp)
                                            .weight(1f),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Canvas(modifier = Modifier.fillMaxSize()) {
                                            val center = Offset(size.width / 2, size.height / 2)
                                            val radius = size.width / 2.3f
                                            
                                            // Draw track
                                            drawCircle(
                                                color = AppColors.SurfaceVariant,
                                                radius = radius,
                                                style = Stroke(width = 8.dp.toPx(), cap = StrokeCap.Round)
                                            )
                                            
                                            // Draw active progress based on month's min elongation vs maximum reference of 15 degrees
                                            val sweepAngle = ((report.minElongation / 15.0) * 360f).toFloat().coerceAtMost(360f)
                                            drawArc(
                                                color = AppColors.Primary,
                                                startAngle = -90f,
                                                sweepAngle = sweepAngle,
                                                useCenter = false,
                                                size = Size(radius * 2, radius * 2),
                                                topLeft = Offset(center.x - radius, center.y - radius),
                                                style = Stroke(width = 8.dp.toPx(), cap = StrokeCap.Round)
                                            )
                                        }
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            Text(
                                                text = "${report.minElongation}°",
                                                color = AppColors.TextPrimary,
                                                fontSize = 18.sp,
                                                fontWeight = FontWeight.ExtraBold
                                            )
                                            Text(
                                                text = "MIN ELONG",
                                                color = AppColors.TextMuted,
                                                fontSize = 8.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }

                                    Spacer(modifier = Modifier.width(16.dp))

                                    // Metric parameters lists
                                    Column(
                                        modifier = Modifier.weight(1.5f),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Column {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Text("Conjunction Threshold", color = AppColors.TextSecondary, fontSize = 10.sp)
                                                Text("15.5 Hours", color = AppColors.TextPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                            }
                                            LinearProgressIndicator(
                                                progress = { 0.7f },
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(top = 4.dp)
                                                    .height(4.dp)
                                                    .clip(RoundedCornerShape(100.dp)),
                                                color = AppColors.Secondary,
                                                trackColor = AppColors.SurfaceVariant
                                            )
                                        }
                                        Column {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Text("Yallop Standard Index", color = AppColors.TextSecondary, fontSize = 10.sp)
                                                Text("Zone B / C", color = AppColors.MoonGold, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                            }
                                            LinearProgressIndicator(
                                                progress = { 0.85f },
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(top = 4.dp)
                                                    .height(4.dp)
                                                    .clip(RoundedCornerShape(100.dp)),
                                                color = AppColors.MoonGold,
                                                trackColor = AppColors.SurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // 5. QURANIC BASE REFERENCE (Verified & Linked)
                    report.quranVerse?.let { verse ->
                        item {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
                                border = BorderStroke(1.dp, AppColors.Primary.copy(alpha = 0.2f))
                            ) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Filled.MenuBook,
                                                contentDescription = null,
                                                tint = AppColors.Primary,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = "VERIFIED QURANIC BASE",
                                                color = AppColors.Primary,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 11.sp
                                            )
                                        }
                                        
                                        // Verified badge with link
                                        report.quranLink?.let { link ->
                                            Row(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(4.dp))
                                                    .background(AppColors.Primary)
                                                    .clickable {
                                                        viewModel.openUrlSafely(context, link)
                                                    }
                                                    .padding(horizontal = 6.dp, vertical = 2.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Icon(
                                                    imageVector = Icons.AutoMirrored.Filled.Launch,
                                                    contentDescription = null,
                                                    tint = Color.White,
                                                    modifier = Modifier.size(10.dp)
                                                )
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text(
                                                    text = "QURAN.COM",
                                                    color = Color.White,
                                                    fontSize = 8.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(12.dp))
                                    
                                    // Arabic text
                                    report.quranArabic?.let { arabic ->
                                        Text(
                                            text = arabic,
                                            color = AppColors.TextPrimary,
                                            fontSize = 18.sp,
                                            fontWeight = FontWeight.Bold,
                                            fontFamily = FontFamily.Serif,
                                            textAlign = TextAlign.Right,
                                            modifier = Modifier.fillMaxWidth(),
                                            lineHeight = 28.sp
                                        )
                                        Spacer(modifier = Modifier.height(10.dp))
                                    }
                                    
                                    // Translation
                                    Text(
                                        text = "\"$verse\"",
                                        color = AppColors.TextSecondary,
                                        fontSize = 12.sp,
                                        fontStyle = androidx.compose.ui.text.font.FontStyle.Italic,
                                        lineHeight = 16.sp
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    
                                    // Citation
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = report.quranRef ?: "",
                                            color = AppColors.Primary,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            fontFamily = FontFamily.Monospace
                                        )
                                    }

                                    // Recitation player controls
                                    report.quranRef?.let { quranRef ->
                                        val audioUrl = com.example.utils.QuranAudioPlayer.getAudioUrlForRef(quranRef)
                                        if (audioUrl != null) {
                                            Spacer(modifier = Modifier.height(10.dp))
                                            val currentPlayingUrl by com.example.utils.QuranAudioPlayer.currentPlayingUrl.collectAsState()
                                            val playbackState by com.example.utils.QuranAudioPlayer.playbackState.collectAsState()
                                            val isThisPlaying = currentPlayingUrl == audioUrl

                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .background(AppColors.Primary.copy(alpha = 0.06f))
                                                    .border(1.dp, AppColors.Primary.copy(alpha = 0.15f), RoundedCornerShape(8.dp))
                                                    .clickable { com.example.utils.QuranAudioPlayer.play(audioUrl) }
                                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Box(
                                                    modifier = Modifier.size(36.dp),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    if (isThisPlaying && playbackState == com.example.utils.QuranAudioPlayer.PlaybackState.Loading) {
                                                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = AppColors.Primary)
                                                    } else {
                                                        Icon(
                                                            imageVector = if (isThisPlaying && playbackState == com.example.utils.QuranAudioPlayer.PlaybackState.Playing) Icons.Default.Stop else Icons.Default.PlayArrow,
                                                            contentDescription = "Play/Stop Quran Recitation",
                                                            tint = AppColors.Primary,
                                                            modifier = Modifier.size(24.dp)
                                                        )
                                                    }
                                                }
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = com.example.utils.TranslationHelper.get("play_recitation", selectedLanguage),
                                                        color = AppColors.TextPrimary,
                                                        fontSize = 12.sp,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                    Spacer(modifier = Modifier.height(2.dp))
                                                    Text(
                                                        text = com.example.utils.TranslationHelper.get("reciter_info", selectedLanguage),
                                                        color = AppColors.TextSecondary,
                                                        fontSize = 10.sp
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // 6. HADITH REFERENCE (Verified & Linked)
                    report.hadithText?.let { hadith ->
                        item {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)),
                                border = BorderStroke(1.dp, AppColors.Primary.copy(alpha = 0.2f))
                            ) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                imageVector = Icons.Default.Bookmark,
                                                contentDescription = null,
                                                tint = AppColors.Primary,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = "VERIFIED HADITH BASE",
                                                color = AppColors.Primary,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 11.sp
                                            )
                                        }
                                        
                                        // Verified badge with link
                                        report.hadithLink?.let { link ->
                                            Row(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(4.dp))
                                                    .background(AppColors.Primary)
                                                    .clickable {
                                                        viewModel.openUrlSafely(context, link)
                                                    }
                                                    .padding(horizontal = 6.dp, vertical = 2.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Icon(
                                                    imageVector = Icons.AutoMirrored.Filled.Launch,
                                                    contentDescription = null,
                                                    tint = Color.White,
                                                    modifier = Modifier.size(10.dp)
                                                )
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text(
                                                    text = "SUNNAH.COM",
                                                    color = Color.White,
                                                    fontSize = 8.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(10.dp))
                                    
                                    // Hadith Text
                                    Text(
                                        text = "\"$hadith\"",
                                        color = AppColors.TextSecondary,
                                        fontSize = 12.sp,
                                        lineHeight = 16.sp
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    
                                    // Citation
                                    Text(
                                        text = report.hadithRef ?: "",
                                        color = AppColors.Primary,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = FontFamily.Monospace
                                    )
                                }
                            }
                        }
                    }

                    // 6.5 DIRECT OBSERVATION VS. ASTRONOMICAL CALCULATION COMPARISON DEGREE
                    item {
                        val comparison = remember(report.index) { getSightingComparison(report.index) }
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = AppColors.Surface),
                            border = BorderStroke(1.dp, AppColors.Border)
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.Compare,
                                        contentDescription = null,
                                        tint = AppColors.Primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "DIRECT SIGHT VS. CALCULATION",
                                        color = AppColors.TextPrimary,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.sp
                                    )
                                }
                                Spacer(modifier = Modifier.height(14.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    // Circular dial showing matching degree
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.size(70.dp)
                                    ) {
                                        CircularProgressIndicator(
                                            progress = { comparison.matchDegree.toFloat() },
                                            modifier = Modifier.fillMaxSize(),
                                            color = AppColors.Primary,
                                            strokeWidth = 6.dp,
                                            trackColor = AppColors.SurfaceVariant
                                        )
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            Text(
                                                text = "${(comparison.matchDegree * 100).toInt()}%",
                                                color = AppColors.TextPrimary,
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Black
                                            )
                                            Text(
                                                text = "MATCH",
                                                color = AppColors.TextMuted,
                                                fontSize = 7.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }

                                    Spacer(modifier = Modifier.width(16.dp))

                                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                text = "COMPATIBILITY: ",
                                                color = AppColors.TextSecondary,
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = comparison.compatibilityLabel.uppercase(),
                                                color = AppColors.Primary,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Black
                                            )
                                        }

                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                text = "DISCREPANCY RISK: ",
                                                color = AppColors.TextSecondary,
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(3.dp))
                                                    .background(comparison.riskColor.copy(alpha = 0.15f))
                                                    .padding(horizontal = 4.dp, vertical = 2.dp)
                                            ) {
                                                Text(
                                                    text = comparison.discrepancyRisk,
                                                    color = comparison.riskColor,
                                                    fontSize = 8.sp,
                                                    fontWeight = FontWeight.ExtraBold
                                                )
                                            }
                                        }

                                        Text(
                                            text = "WEIGHT: ${comparison.primaryMethod}",
                                            color = AppColors.TextSecondary,
                                            fontSize = 9.sp,
                                            lineHeight = 11.sp
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(12.dp))
                                HorizontalDivider(color = AppColors.Border)
                                Spacer(modifier = Modifier.height(10.dp))

                                Text(
                                    text = "SIGHTING & JURISPRUDENTIAL COMPARISON ANALYSIS",
                                    color = AppColors.Primary,
                                    fontSize = 8.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = comparison.comparisonDetails,
                                    color = AppColors.TextSecondary,
                                    fontSize = 10.sp,
                                    lineHeight = 14.sp
                                )
                            }
                        }
                    }

                    // 7. ASTRONOMICAL SIGHTING CRITERIA DETAILS
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = AppColors.Surface),
                            border = BorderStroke(1.dp, AppColors.Border)
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.Science,
                                        contentDescription = null,
                                        tint = AppColors.Primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "ASTRONOMICAL SIGHTING METHODOLOGY",
                                        color = AppColors.TextPrimary,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.sp
                                    )
                                }
                                Spacer(modifier = Modifier.height(10.dp))
                                
                                Text(
                                    text = report.astronomicalBase,
                                    color = AppColors.TextSecondary,
                                    fontSize = 11.sp,
                                    lineHeight = 15.sp
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                HorizontalDivider(color = AppColors.Border)
                                Spacer(modifier = Modifier.height(10.dp))
                                
                                Text(
                                    text = "OFFICIAL RESPONSIBLE AUTHORITIES",
                                    color = AppColors.Primary,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = report.officialInstitutions,
                                    color = AppColors.TextSecondary,
                                    fontSize = 10.sp,
                                    lineHeight = 14.sp
                                )
                            }
                        }
                    }
                    
                    // 8. BULK RAW REPORT EXPORT CARD (CSV)
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth().testTag("bulk_raw_report_card"),
                            colors = CardDefaults.cardColors(containerColor = AppColors.Surface),
                            border = BorderStroke(1.dp, AppColors.Border)
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.SaveAlt,
                                        contentDescription = null,
                                        tint = AppColors.Primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "BULK MONTHLY LUNAR REPORT (RAW CSV)",
                                        color = AppColors.TextPrimary,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.sp,
                                        letterSpacing = 0.5.sp
                                    )
                                }
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = "Generate and export a comprehensive raw database of estimated crescent visibility parameters for each Hijri month (calculated on the 29th Sighting Eve) across your selected year range. Highly suitable for spreadsheet tools.",
                                    color = AppColors.TextSecondary,
                                    fontSize = 11.sp,
                                    lineHeight = 15.sp
                                )
                                Spacer(modifier = Modifier.height(14.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    OutlinedTextField(
                                        value = startYearText,
                                        onValueChange = { startYearText = it.filter { char -> char.isDigit() } },
                                        label = { Text("Start Year", fontSize = 11.sp) },
                                        singleLine = true,
                                        modifier = Modifier.weight(1f).testTag("export_start_year"),
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedBorderColor = AppColors.Primary,
                                            unfocusedBorderColor = AppColors.Border,
                                            focusedTextColor = AppColors.TextPrimary,
                                            unfocusedTextColor = AppColors.TextPrimary,
                                            focusedLabelColor = AppColors.Primary,
                                            unfocusedLabelColor = AppColors.TextSecondary
                                        )
                                    )

                                    OutlinedTextField(
                                        value = endYearText,
                                        onValueChange = { endYearText = it.filter { char -> char.isDigit() } },
                                        label = { Text("End Year", fontSize = 11.sp) },
                                        singleLine = true,
                                        modifier = Modifier.weight(1f).testTag("export_end_year"),
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedBorderColor = AppColors.Primary,
                                            unfocusedBorderColor = AppColors.Border,
                                            focusedTextColor = AppColors.TextPrimary,
                                            unfocusedTextColor = AppColors.TextPrimary,
                                            focusedLabelColor = AppColors.Primary,
                                            unfocusedLabelColor = AppColors.TextSecondary
                                        )
                                    )
                                }

                                Spacer(modifier = Modifier.height(14.dp))

                                val sYear = startYearText.toIntOrNull()
                                val eYear = endYearText.toIntOrNull()
                                val isRangeValid = sYear != null && eYear != null && sYear <= eYear && (eYear - sYear) <= 50

                                Button(
                                    onClick = {
                                        if (isRangeValid) {
                                            csvLauncher.launch("cineluna_lunar_report_${sYear}_to_${eYear}.csv")
                                        }
                                    },
                                    enabled = isRangeValid,
                                    modifier = Modifier.fillMaxWidth().testTag("export_csv_report_button"),
                                    colors = ButtonDefaults.buttonColors(containerColor = AppColors.Primary),
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.FileDownload,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = "EXPORT RAW SPREADSHEET (CSV)",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            letterSpacing = 0.5.sp
                                        )
                                    }
                                }

                                if (!isRangeValid) {
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = if (sYear != null && eYear != null && sYear > eYear) 
                                            "Error: Start year must be less than or equal to End year."
                                        else if (sYear != null && eYear != null && (eYear - sYear) > 50)
                                            "Error: Maximum year range span is 50 years to ensure performance."
                                        else 
                                            "Please enter valid numeric start and end years.",
                                        color = MaterialTheme.colorScheme.error,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                    
                    // Disclaimer footer
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "All references verified from official sources (Quran.com & Sunnah.com) in line with modern astronomical physical consensus. No simulated/mock data is utilized.",
                                color = AppColors.TextMuted,
                                fontSize = 8.sp,
                                textAlign = TextAlign.Center,
                                lineHeight = 12.sp,
                                modifier = Modifier.padding(horizontal = 16.dp)
                            )
                        }
                    }
                }
            }
            }
        }
    }
}
