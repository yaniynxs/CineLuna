package com.example

import android.app.NotificationManager
import android.content.Context
import android.os.Build
import android.view.WindowManager
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AppDatabase
import com.example.data.repository.AssistantRepository
import com.example.data.service.DefaultLunarAstronomyService
import com.example.ui.components.KabahDirectionTab
import com.example.ui.components.PrayerTab
import com.example.ui.viewmodel.AssistantViewModel
import com.example.utils.AutonomousErrorSelfHealingEngine
import com.example.utils.MoonPhaseCalculator
import com.example.utils.PrayerNotificationManager
import com.example.utils.PrayerNotificationPreferences
import com.example.utils.PrayerSoundMode
import com.example.utils.PrayerType
import com.example.utils.SafeBrowsingEngine
import com.example.utils.SpywareAndAdwareDefenseEngine
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Calendar
import java.util.TimeZone

/**
 * End-to-end reliability & consistency test suite verifying notification channels,
 * UTC/DST astronomical invariance, SafeBrowsing/Anti-Spyware guards, and phase forecasting.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AppReliabilityTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun testPrayerNotificationChannelsAndSoundModesAreDistinct() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        PrayerNotificationManager.createNotificationChannel(context)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val standard = nm.getNotificationChannel(PrayerNotificationManager.PRAYER_CHANNEL_ID)
            val athan = nm.getNotificationChannel(PrayerNotificationManager.PRAYER_ATHAN_CHANNEL_ID)
            val vibrate = nm.getNotificationChannel(PrayerNotificationManager.PRAYER_VIBRATE_CHANNEL_ID)
            val silent = nm.getNotificationChannel(PrayerNotificationManager.PRAYER_SILENT_CHANNEL_ID)

            assertNotNull("Standard prayer channel should exist", standard)
            assertNotNull("Madinah Athan channel should exist", athan)
            assertNotNull("Vibrate-only channel should exist", vibrate)
            assertNotNull("Silent channel should exist", silent)

            // Ensure Madinah Athan channel does not double-play sound over MadinahAthanPlayer
            assertEquals(null, athan?.sound)
            assertEquals(null, vibrate?.sound)
            assertEquals(null, silent?.sound)
        }

        // Verify preference roundtrip and safe trigger across sound modes
        val prefs = PrayerNotificationPreferences(
            masterEnabled = true,
            soundMode = PrayerSoundMode.MADINAH_ATHAN
        )
        PrayerNotificationManager.savePreferences(context, prefs)
        val restored = PrayerNotificationManager.getPreferences(context)
        assertEquals(PrayerSoundMode.MADINAH_ATHAN, restored.soundMode)

        // Should never throw SecurityException even in headless test environment
        PrayerNotificationManager.triggerTestPrayerNotification(context, PrayerType.FAJR)
    }

    @Test
    fun testMoonPhaseCalculatorIsInvariantAcrossTimezonesForSameInstant() {
        val instantMillis = 1794744000000L // Nov 15, 2026
        val utcCal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            timeInMillis = instantMillis
        }
        val laCal = Calendar.getInstance(TimeZone.getTimeZone("America/Los_Angeles")).apply {
            timeInMillis = instantMillis
        }

        val utcInfo = MoonPhaseCalculator.calculateMoonPhase(21.4225, 39.8262, utcCal)
        val laInfo = MoonPhaseCalculator.calculateMoonPhase(21.4225, 39.8262, laCal)

        assertEquals(utcInfo.illuminationPercentage, laInfo.illuminationPercentage, 0.01)
        assertEquals(utcInfo.moonAgeDays, laInfo.moonAgeDays, 0.01)
        assertEquals(utcInfo.phaseAngleDegrees, laInfo.phaseAngleDegrees, 0.01)
        assertEquals(utcInfo.distanceKm, laInfo.distanceKm, 0.1)
        assertEquals(utcInfo.altitudeDegrees, laInfo.altitudeDegrees, 0.01)
        assertEquals(utcInfo.azimuthDegrees, laInfo.azimuthDegrees, 0.01)
    }

    @Test
    fun testLunarServiceNextPhaseLookaheadCoversFullSynodicMonth() {
        val service = DefaultLunarAstronomyService.getInstance()
        val startMillis = 1794744000000L
        for (dayOffset in 0..29) {
            val report = service.calculateLunarPhase(
                latitude = 21.4225,
                longitude = 39.8262,
                timestampMillis = startMillis + dayOffset * 86_400_000L
            )
            assertTrue("nextNewMoonFormatted should be populated", report.nextNewMoonFormatted.isNotBlank())
            assertTrue("nextFullMoonFormatted should be populated", report.nextFullMoonFormatted.isNotBlank())
        }
    }

    @Test
    fun testSafeBrowsingAndSpywareDefenseConsistency() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()

        assertTrue(SafeBrowsingEngine.isApprovedTrustedSource("https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent"))
        assertTrue(SafeBrowsingEngine.isApprovedTrustedSource("https://www.windy.com/?satellite,21.4,39.8,7"))
        assertTrue(SafeBrowsingEngine.isApprovedTrustedSource("https://zoom.earth/maps/satellite/#view=21.4,39.8,8z"))
        assertFalse(SafeBrowsingEngine.isApprovedTrustedSource("https://untrusted-adware.example.com/track"))

        val (blockType, isBlocked) = SafeBrowsingEngine.checkUrlSecurity(context, "https://doubleclick.net/ads.js")
        assertTrue("Adware domain must be blocked", isBlocked)
        assertEquals(SafeBrowsingEngine.BlockType.ADWARE, blockType)

        val auditState = SpywareAndAdwareDefenseEngine.auditDeviceSecurity(context)
        assertTrue(auditState.isShieldActive)
        assertTrue(auditState.pegasusRiskScore in 0..100)
        assertTrue(auditState.adwareRiskScore in 0..100)
    }

    @Test
    fun testAstronomicalCalculatorsAreSafeAtPolesAndNonLatinLocales() {
        val originalLocale = java.util.Locale.getDefault()
        try {
            java.util.Locale.setDefault(java.util.Locale.forLanguageTag("ar-EG"))

            val polarMoon = com.example.utils.HijriAstronomyCalculator.calculateMoonPositionAtSunset(
                year = 2026,
                month = 6,
                day = 21,
                latitude = 90.0,
                longitude = 0.0,
                altitudeMeters = 500.0
            )
            assertFalse("Altitude must not be NaN", polarMoon.altitude.isNaN())
            assertFalse("Illumination must not be NaN", polarMoon.illumination.isNaN())
            assertTrue("Sunset time must use ASCII digits", Regex("\\d{2}:\\d{2}").matches(polarMoon.sunsetTimeStr))
            assertTrue("Moonset time must use ASCII digits", Regex("\\d{2}:\\d{2}").matches(polarMoon.moonsetTimeStr))

            val polarPrayer = com.example.utils.PrayerTimeCalculator.calculateTimes(
                latitude = 90.0,
                longitude = 0.0,
                year = 2026,
                month = 12,
                day = 21
            )
            assertTrue("Prayer dateStr must use ASCII digits", Regex("\\d{4}-\\d{2}-\\d{2}").matches(polarPrayer.dateStr))
            assertFalse(
                "Sun progress must not be NaN at poles",
                polarPrayer.precisionDetails?.solarMovement?.sunProgressPercent?.isNaN() == true
            )

            // Test antipodal Qibla distance (opposite Makkah) doesn't produce NaN
            val antipodeDist = com.example.utils.QiblaSensorEngine.calculateKaabaDistanceKm(-21.422487, -140.173794)
            assertFalse("Antipodal distance must not be NaN", antipodeDist.isNaN())
            assertTrue("Antipodal distance should be near half Earth circumference", antipodeDist > 19000.0)
        } finally {
            java.util.Locale.setDefault(originalLocale)
        }
    }

    @Test
    fun testMainActivityLaunchesVisiblyWithoutFlagSecureBlackout() {
        val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
        val activity = controller.get()

        val initialFlags = activity.window.attributes.flags
        assertEquals(
            "FLAG_SECURE must not be active by default so live/streaming displays do not black out",
            0,
            initialFlags and WindowManager.LayoutParams.FLAG_SECURE
        )
        assertFalse(
            "Screen privacy FLAG_SECURE state should default to opt-in (false)",
            SpywareAndAdwareDefenseEngine.defenseState.value.isScreenPrivacyActive
        )
        assertTrue(
            "Anti-tapjacking defense must remain enabled by default",
            SpywareAndAdwareDefenseEngine.defenseState.value.isAntiTapjackingActive
        )
        assertTrue(
            "MainActivity launch should complete without triggering unhandled exceptions",
            AutonomousErrorSelfHealingEngine.healingEvents.value.isEmpty()
        )

        // Opt-in toggle still enables and clears FLAG_SECURE properly
        SpywareAndAdwareDefenseEngine.setScreenPrivacy(activity, true)
        assertTrue(
            (activity.window.attributes.flags and WindowManager.LayoutParams.FLAG_SECURE) != 0
        )
        SpywareAndAdwareDefenseEngine.setScreenPrivacy(activity, false)
        assertEquals(0, activity.window.attributes.flags and WindowManager.LayoutParams.FLAG_SECURE)

        controller.pause().stop().destroy()
    }

    @Test
    fun testPrayerTabHasTimetableAtTopWithoutCompass() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = androidx.room.Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val repo = AssistantRepository(
                db.sightingLogDao(),
                db.chatDao(),
                db.noteDao(),
                db.taskDao(),
                db.lunarObservationDao()
            )
            val viewModel = AssistantViewModel(repo)

            composeTestRule.setContent {
                PrayerTab(viewModel = viewModel)
            }

            composeTestRule.onNodeWithTag("daily_prayer_schedule_card").assertIsDisplayed()
            composeTestRule.onNodeWithTag("qibla_compass_finder_card").assertDoesNotExist()
        } finally {
            db.close()
        }
    }

    @Test
    fun testKabahDirectionTabHostsQiblaCompass() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = androidx.room.Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val repo = AssistantRepository(
                db.sightingLogDao(),
                db.chatDao(),
                db.noteDao(),
                db.taskDao(),
                db.lunarObservationDao()
            )
            val viewModel = AssistantViewModel(repo)

            composeTestRule.setContent {
                KabahDirectionTab(viewModel = viewModel)
            }

            composeTestRule.onNodeWithTag("kabah_direction_tab_content").assertIsDisplayed()
            composeTestRule.onNodeWithTag("qibla_compass_finder_card").assertIsDisplayed()
        } finally {
            db.close()
        }
    }
}
