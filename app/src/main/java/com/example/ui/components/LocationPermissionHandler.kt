package com.example.ui.components

import android.Manifest
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.MultiplePermissionsState
import com.google.accompanist.permissions.rememberMultiplePermissionsState

/**
 * Handles location permissions using Accompanist Permissions library for
 * high-precision GPS lunar calculations, topocentric parallax, and observatory tracking.
 */
@OptIn(ExperimentalPermissionsApi::class)
@Composable
fun rememberLocationPermissionFlow(
    onPermissionGranted: () -> Unit
): LocationPermissionController {
    val context = LocalContext.current
    var showRationaleDialog by remember { mutableStateOf(false) }
    var showSettingsDialog by remember { mutableStateOf(false) }

    val permissionState = rememberMultiplePermissionsState(
        permissions = listOf(
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ),
        onPermissionsResult = { permissionsMap ->
            val isFineGranted = permissionsMap[Manifest.permission.ACCESS_FINE_LOCATION] == true
            val isCoarseGranted = permissionsMap[Manifest.permission.ACCESS_COARSE_LOCATION] == true
            if (isFineGranted || isCoarseGranted) {
                onPermissionGranted()
            }
        }
    )

    fun requestLocationAccess() {
        if (permissionState.allPermissionsGranted) {
            onPermissionGranted()
        } else if (permissionState.shouldShowRationale) {
            showRationaleDialog = true
        } else {
            permissionState.launchMultiplePermissionRequest()
        }
    }

    if (showRationaleDialog) {
        LocationPermissionRationaleDialog(
            onDismiss = { showRationaleDialog = false },
            onConfirm = {
                showRationaleDialog = false
                permissionState.launchMultiplePermissionRequest()
            }
        )
    }

    if (showSettingsDialog) {
        LocationPermissionSettingsDialog(
            onDismiss = { showSettingsDialog = false },
            onOpenSettings = {
                showSettingsDialog = false
                val intent = Intent(
                    Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    Uri.fromParts("package", context.packageName, null)
                ).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(intent)
            }
        )
    }

    return remember(permissionState, showRationaleDialog, showSettingsDialog) {
        LocationPermissionController(
            permissionState = permissionState,
            requestLocationAccess = { requestLocationAccess() },
            openSettingsDialog = { showSettingsDialog = true },
            openRationaleDialog = { showRationaleDialog = true }
        )
    }
}

@OptIn(ExperimentalPermissionsApi::class)
class LocationPermissionController(
    val permissionState: MultiplePermissionsState,
    val requestLocationAccess: () -> Unit,
    val openSettingsDialog: () -> Unit,
    val openRationaleDialog: () -> Unit
) {
    val isGranted: Boolean
        get() = permissionState.allPermissionsGranted

    val shouldShowRationale: Boolean
        get() = permissionState.shouldShowRationale
}

/**
 * A prominent banner displaying when location access is needed for accurate GPS coordinates
 * and observatory calculations, built with Accompanist Permissions.
 */
@OptIn(ExperimentalPermissionsApi::class)
@Composable
fun LocationPermissionCardBanner(
    controller: LocationPermissionController,
    modifier: Modifier = Modifier
) {
    // Only show if permissions are not granted
    AnimatedVisibility(
        visible = !controller.isGranted,
        modifier = modifier
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("location_permission_card_banner")
                .border(
                    width = 1.dp,
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            Color(0xFF3B82F6).copy(alpha = 0.6f),
                            Color(0xFF8B5CF6).copy(alpha = 0.4f)
                        )
                    ),
                    shape = RoundedCornerShape(12.dp)
                ),
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
            )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF3B82F6).copy(alpha = 0.15f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.GpsFixed,
                        contentDescription = "GPS Coordinates",
                        tint = Color(0xFF3B82F6),
                        modifier = Modifier.size(22.dp)
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "GPS Coordinates Needed",
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Enable GPS location access for exact lunar parallax and topocentric crescent visibility.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 11.sp,
                        lineHeight = 15.sp
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                Button(
                    onClick = { controller.requestLocationAccess() },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2563EB)),
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier.testTag("grant_gps_permission_button")
                ) {
                    Text(
                        text = "Enable GPS",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }
        }
    }
}

/**
 * Educational rationale dialog explaining why GPS coordinates are crucial for astronomical computations.
 */
@Composable
fun LocationPermissionRationaleDialog(
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.LocationOn,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "GPS Location for Moon Tracking",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        text = {
            Column {
                Text(
                    text = "Accurate moon phase calculations require topocentric coordinates from your device's GPS:",
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "• Topocentric Parallax: The moon's perceived elevation shifts up to 1° depending on your exact latitude and altitude.\n" +
                            "• Crescent Visibility: Royal Greenwich (Yallop) and Al-Khatim (Odeh) criteria calculate visibility at your exact local sunset.\n" +
                            "• Virtual Telescope Alignment: Calibrates azimuth and elevation angles to your handset orientation.",
                    fontSize = 12.sp,
                    lineHeight = 17.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
            ) {
                Text("Allow GPS Access")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Not Now")
            }
        }
    )
}

/**
 * Dialog when permission has been permanently denied, guiding user to App Settings.
 */
@Composable
fun LocationPermissionSettingsDialog(
    onDismiss: () -> Unit,
    onOpenSettings: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Settings,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Location Permission Required",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        text = {
            Text(
                text = "Location access was permanently denied. To obtain accurate GPS coordinates for topocentric lunar tracking, please grant location access in App Settings.",
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        },
        confirmButton = {
            Button(
                onClick = onOpenSettings,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
            ) {
                Text("Open Settings")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
