package com.example.ui.components

import android.os.Build
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.BrightnessAuto
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.AppThemeMode

/**
 * Reusable Theme Toggle IconButton for TopAppBars or headers.
 */
@Composable
fun ThemeToggleIconButton(
    isDarkTheme: Boolean,
    onToggleDarkTheme: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = Color.White
) {
    IconButton(
        onClick = onToggleDarkTheme,
        modifier = modifier.testTag("theme_toggle_btn")
    ) {
        Icon(
            imageVector = if (isDarkTheme) Icons.Default.WbSunny else Icons.Default.Bedtime,
            contentDescription = if (isDarkTheme) "Switch to Light Mode" else "Switch to Dark Mode",
            tint = tint
        )
    }
}

/**
 * Dedicated 1-tap TopAppBar toggle for Astronomical Night Mode (deep blues + high-contrast text
 * designed to preserve night vision during lunar & celestial observation).
 */
@Composable
fun NightModeToggleIconButton(
    isNightMode: Boolean,
    onToggleNightMode: () -> Unit,
    modifier: Modifier = Modifier
) {
    IconButton(
        onClick = onToggleNightMode,
        modifier = modifier
            .minimumInteractiveComponentSize()
            .testTag("night_mode_toggle_btn")
    ) {
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = if (isNightMode) Color(0xFF102A5C) else Color.White.copy(alpha = 0.12f),
            border = BorderStroke(
                width = 1.dp,
                color = if (isNightMode) Color(0xFF7CC4FF) else Color.White.copy(alpha = 0.28f)
            )
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.NightsStay,
                    contentDescription = if (isNightMode) "Disable Night Mode" else "Enable Night Mode",
                    tint = if (isNightMode) Color(0xFF7CC4FF) else Color.White,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = if (isNightMode) "NIGHT" else "Night",
                    color = if (isNightMode) Color(0xFFF3F7FF) else Color.White,
                    fontSize = 10.sp,
                    fontWeight = if (isNightMode) FontWeight.Bold else FontWeight.Medium,
                    letterSpacing = 0.4.sp
                )
            }
        }
    }
}

/**
 * Material Design 3 Theme Controls Card with:
 * - Dedicated 1-tap "Astronomical Night Mode" switch (deep blues + high-contrast text)
 * - 4-way Theme Mode Selector: System Default, Light Mode, Dark Mode, Night Mode
 * - Material 3 Dynamic Color support (Android 12+, automatically preserved in Night Mode)
 */
@Composable
fun ThemeToggleCard(
    themeMode: AppThemeMode,
    onThemeModeChange: (AppThemeMode) -> Unit,
    isDynamicColor: Boolean,
    onDynamicColorChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val isNightMode = themeMode == AppThemeMode.NIGHT

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("theme_toggle_card"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer
        ),
        border = if (isNightMode) BorderStroke(1.dp, MaterialTheme.colorScheme.outline) else null,
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = if (isNightMode) Icons.Default.NightsStay else Icons.Default.AutoAwesome,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "Theme & Appearance",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                // Active Mode Badge
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        text = themeMode.displayName,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            // Description of the active mode
            Text(
                text = when (themeMode) {
                    AppThemeMode.SYSTEM -> "Automatically aligns with your device's system dark and light schedule."
                    AppThemeMode.LIGHT -> "Ethereal Dawn daylight palette featuring crisp white surfaces and royal cosmic indigo."
                    AppThemeMode.DARK -> "Celestial Midnight palette with deep indigo surfaces and luminous starlight accents."
                    AppThemeMode.NIGHT -> "Astronomical Night Mode: deep observatory blues and high-contrast starlight text engineered to preserve night vision."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            // Prominent 1-Tap Astronomical Night Mode Switch
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (isNightMode) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                border = BorderStroke(
                    width = 1.dp,
                    color = if (isNightMode) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Default.NightsStay,
                            contentDescription = "Astronomical Night Mode Icon",
                            tint = if (isNightMode) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(22.dp)
                        )
                        Column {
                            Text(
                                text = "Astronomical Night Mode",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (isNightMode) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Deep blues & high-contrast text to preserve night vision",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (isNightMode) MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.88f) else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Switch(
                        checked = isNightMode,
                        onCheckedChange = { enabled ->
                            onThemeModeChange(if (enabled) AppThemeMode.NIGHT else AppThemeMode.DARK)
                        },
                        modifier = Modifier.testTag("night_mode_switch")
                    )
                }
            }

            // 2x2 Grid Selection for System, Light, Dark, and Night Mode
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("theme_mode_selector_row"),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AppThemeMode.entries.chunked(2).forEach { rowModes ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        rowModes.forEach { mode ->
                            val isSelected = themeMode == mode
                            val icon = when (mode) {
                                AppThemeMode.SYSTEM -> Icons.Default.BrightnessAuto
                                AppThemeMode.LIGHT -> Icons.Default.WbSunny
                                AppThemeMode.DARK -> Icons.Default.DarkMode
                                AppThemeMode.NIGHT -> Icons.Default.NightsStay
                            }

                            OutlinedButton(
                                onClick = { onThemeModeChange(mode) },
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("theme_mode_btn_${mode.name.lowercase()}"),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent,
                                    contentColor = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                ),
                                border = BorderStroke(
                                    width = if (isSelected) 1.5.dp else 1.dp,
                                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                ),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp)
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = mode.displayName,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = when (mode) {
                                            AppThemeMode.SYSTEM -> "System"
                                            AppThemeMode.LIGHT -> "Light"
                                            AppThemeMode.DARK -> "Dark"
                                            AppThemeMode.NIGHT -> "Night Mode"
                                        },
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        fontSize = 12.sp,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Dynamic Color Row (Android 12+)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Palette,
                            contentDescription = "Dynamic Color Icon",
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(22.dp)
                        )
                        Column {
                            Text(
                                text = "Material 3 Dynamic Color",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (isNightMode) {
                                    "Paused while Night Mode protects night vision"
                                } else {
                                    "Harmonize app palette with system wallpaper"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Switch(
                        checked = isDynamicColor,
                        enabled = !isNightMode,
                        onCheckedChange = onDynamicColorChange,
                        modifier = Modifier.testTag("dynamic_color_switch")
                    )
                }
            }
        }
    }
}

/**
 * Backward-compatible ThemeToggleCard overload taking Boolean isDarkTheme.
 */
@Composable
fun ThemeToggleCard(
    isDarkTheme: Boolean,
    onDarkThemeChange: (Boolean) -> Unit,
    isDynamicColor: Boolean,
    onDynamicColorChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    ThemeToggleCard(
        themeMode = if (isDarkTheme) AppThemeMode.DARK else AppThemeMode.LIGHT,
        onThemeModeChange = { mode ->
            when (mode) {
                AppThemeMode.DARK, AppThemeMode.NIGHT -> onDarkThemeChange(true)
                AppThemeMode.LIGHT -> onDarkThemeChange(false)
                AppThemeMode.SYSTEM -> onDarkThemeChange(false)
            }
        },
        isDynamicColor = isDynamicColor,
        onDynamicColorChange = onDynamicColorChange,
        modifier = modifier
    )
}
