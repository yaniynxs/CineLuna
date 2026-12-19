package com.example

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import com.example.data.model.SightingLogEntity
import com.example.ui.theme.MyApplicationTheme
import com.github.takahirom.roborazzi.RobolectricDeviceQualifiers
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = RobolectricDeviceQualifiers.Pixel8, sdk = [36])
class GreetingScreenshotTest {

  @get:Rule val composeTestRule = createComposeRule()

  @Test
  fun greeting_screenshot() {
    // Render a mock layout representing a CineLuna sighting record
    val mockLog = SightingLogEntity(
        id = 1,
        dateString = "2026-07-08",
        hijriMonth = "23 Muharram 1448 AH",
        latitude = 21.4225,
        longitude = 39.8262,
        altitude = 12.4,
        azimuth = 285.6,
        elongation = 14.2,
        sighted = true,
        isCloudy = false,
        notes = "Crescent visible clearly at Sunset. Pristine horizon conditions.",
        timestamp = System.currentTimeMillis()
    )

    composeTestRule.setContent {
      MyApplicationTheme(darkTheme = true, dynamicColor = false) {
        com.example.LogsTab(
            logs = listOf(mockLog),
            onDeleteLog = {},
            onClearAllLogs = {}
        )
      }
    }

    composeTestRule.onRoot().captureRoboImage(filePath = "src/test/screenshots/greeting.png")
  }
}
