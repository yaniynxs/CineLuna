package com.example

import android.content.Context
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AppDatabase
import com.example.data.repository.AssistantRepository
import com.example.ui.components.NightModeToggleIconButton
import com.example.ui.components.ThemeToggleCard
import com.example.ui.theme.AppColors
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.LocalExtendedColorScheme
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.viewmodel.AssistantViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class NightModeThemeTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private fun createViewModel(context: Context): AssistantViewModel {
        val db = AppDatabase.getDatabase(context)
        val repo = AssistantRepository(
            db.sightingLogDao(),
            db.chatDao(),
            db.noteDao(),
            db.taskDao(),
            db.lunarObservationDao(),
            db.lunarPhaseNoteDao()
        )
        return AssistantViewModel(repo)
    }

    @Test
    fun viewModelNightModeTogglesRestoresPreviousModeAndPersists() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val vm = createViewModel(context)
        vm.initSecuritySettings(context)

        // Start in Light Mode, toggle Night Mode on, then toggle off -> must return to Light Mode
        vm.setThemeMode(AppThemeMode.LIGHT)
        assertFalse(vm.isNightMode.value)
        assertFalse(vm.isDarkTheme.value)

        vm.toggleNightObservationMode()
        assertEquals(AppThemeMode.NIGHT, vm.themeMode.value)
        assertTrue(vm.isNightMode.value)
        assertTrue(vm.isDarkTheme.value)

        // Create a second ViewModel and verify NIGHT mode was persisted in SharedPreferences
        val restoredVm = createViewModel(context)
        restoredVm.initAppearancePreferences(context)
        assertEquals(AppThemeMode.NIGHT, restoredVm.themeMode.value)
        assertTrue(restoredVm.isNightMode.value)

        // Disabling Night Mode restores previous non-night mode (LIGHT)
        restoredVm.setNightObservationMode(false)
        assertEquals(AppThemeMode.LIGHT, restoredVm.themeMode.value)
        assertFalse(restoredVm.isNightMode.value)
    }

    @Test
    fun nightModeUiToggleAppliesDeepBlueHighContrastPalette() {
        var activeMode by mutableStateOf(AppThemeMode.LIGHT)
        var resolvedBg by mutableStateOf(Color.Unspecified)
        var resolvedOnBg by mutableStateOf(Color.Unspecified)
        var resolvedIsNight by mutableStateOf(false)

        composeTestRule.setContent {
            MyApplicationTheme(themeMode = activeMode, dynamicColor = true) {
                resolvedBg = MaterialTheme.colorScheme.background
                resolvedOnBg = MaterialTheme.colorScheme.onBackground
                resolvedIsNight = LocalExtendedColorScheme.current.isNightMode

                ThemeToggleCard(
                    themeMode = activeMode,
                    onThemeModeChange = { activeMode = it },
                    isDynamicColor = true,
                    onDynamicColorChange = {}
                )
                NightModeToggleIconButton(
                    isNightMode = activeMode == AppThemeMode.NIGHT,
                    onToggleNightMode = {
                        activeMode = if (activeMode == AppThemeMode.NIGHT) AppThemeMode.LIGHT else AppThemeMode.NIGHT
                    }
                )
            }
        }

        composeTestRule.waitForIdle()
        assertFalse(resolvedIsNight)

        // Toggle via TopAppBar Night Mode button
        composeTestRule.onNodeWithTag("night_mode_toggle_btn").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()

        assertEquals(AppThemeMode.NIGHT, activeMode)
        assertTrue(resolvedIsNight)
        assertEquals(AppColors.AstroObservationCanvas, resolvedBg)
        assertEquals(AppColors.AstroObservationTextPrimary, resolvedOnBg)

        // Verify ThemeToggleCard switch and mode selector exist and work cleanly
        composeTestRule.onNodeWithTag("night_mode_switch").assertIsDisplayed()
        composeTestRule.onNodeWithTag("theme_mode_btn_dark").performClick()
        composeTestRule.waitForIdle()
        assertEquals(AppThemeMode.DARK, activeMode)
        assertFalse(resolvedIsNight)

        composeTestRule.onNodeWithTag("theme_mode_btn_night").performClick()
        composeTestRule.waitForIdle()
        assertEquals(AppThemeMode.NIGHT, activeMode)
        assertTrue(resolvedIsNight)
    }
}
