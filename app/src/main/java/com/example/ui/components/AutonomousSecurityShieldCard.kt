package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LockReset
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.VpnKey
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import com.example.utils.AutonomousErrorSelfHealingEngine
import com.example.utils.PostQuantumSecurityEngine

/**
 * Autonomous Threat Defense & Auto-Restore Sentinel Card
 * 
 * Provides real-time visibility into the 3 core defense pillars:
 * 1. AUTOMATIC PROTECT: Instant boundary quarantine of external threats (spoofed GPS, injection, hooks).
 * 2. AUTOMATIC RESTORE: Zeroizes volatile buffers and restores verified golden ephemeris state.
 * 3. AUTOMATIC UPDATE SECURITY: Reseeds entropy, rotates ML-KEM-1024 lattice keys, updates immune memory.
 */
@Composable
fun AutonomousSecurityShieldCard(
    pqcState: PostQuantumSecurityEngine.PqcShieldState,
    currentStage: PostQuantumSecurityEngine.AutonomousStage,
    lastResult: PostQuantumSecurityEngine.AutonomousThreatResult?,
    isCureRunning: Boolean,
    onTestOutsideThreat: (PostQuantumSecurityEngine.OutsideThreatSource) -> Unit,
    onOpenSecurityConsole: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showThreatPicker by remember { mutableStateOf(false) }
    val selfHealingHealth by AutonomousErrorSelfHealingEngine.engineHealth.collectAsStateWithLifecycle()
    val coroutineScope = rememberCoroutineScope()
    var isSimulatingErrorHeal by remember { mutableStateOf(false) }
    var lastHealedInfo by remember { mutableStateOf<String?>(null) }

    val infiniteTransition = rememberInfiniteTransition(label = "shield_pulse")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseScale"
    )

    val isAlertState = currentStage != PostQuantumSecurityEngine.AutonomousStage.IDLE &&
            currentStage != PostQuantumSecurityEngine.AutonomousStage.COMPLETED_IMMUNE

    val cardBorderBrush = if (isAlertState) {
        Brush.linearGradient(listOf(Color(0xFFEF4444), Color(0xFFF59E0B)))
    } else {
        Brush.linearGradient(
            listOf(
                Color(0xFF10B981).copy(alpha = 0.8f),
                Color(0xFF6366F1).copy(alpha = 0.5f),
                Color(0xFF38BDF8).copy(alpha = 0.4f)
            )
        )
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("autonomous_security_shield_card")
            .border(1.dp, cardBorderBrush, RoundedCornerShape(20.dp)),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Column(
            modifier = Modifier
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFF090D2A), // Deep cosmic obsidian
                            Color(0xFF0F1542), // Midnight starlight blue
                            Color(0xFF131B50)
                        )
                    )
                )
                .padding(18.dp)
        ) {
            // Header Row: Pulsing Shield, Title & NIST Level Badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .scale(if (isAlertState) pulseScale else 1.0f)
                            .clip(CircleShape)
                            .background(
                                if (isAlertState) Color(0xFFEF4444).copy(alpha = 0.2f)
                                else Color(0xFF10B981).copy(alpha = 0.18f)
                            )
                            .border(
                                1.5.dp,
                                if (isAlertState) Color(0xFFEF4444) else Color(0xFF34D399),
                                CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isAlertState) Icons.Default.Warning else Icons.Default.Shield,
                            contentDescription = "Security Shield",
                            tint = if (isAlertState) Color(0xFFF87171) else Color(0xFF34D399),
                            modifier = Modifier.size(24.dp)
                        )
                    }

                    Column {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "AUTONOMOUS THREAT SENTINEL",
                                color = Color.White,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Black,
                                letterSpacing = 0.8.sp
                            )
                            Surface(
                                shape = RoundedCornerShape(4.dp),
                                color = Color(0xFF10B981).copy(alpha = 0.25f),
                                border = BorderStroke(1.dp, Color(0xFF10B981))
                            ) {
                                Text(
                                    text = "NIST L5",
                                    color = Color(0xFF34D399),
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = if (isCureRunning) "Executing Autonomous Triple Action..." else "Auto-Protect • Auto-Restore • Security Update",
                            color = if (isCureRunning) Color(0xFFFBBF24) else Color(0xFF94A3B8),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (isAlertState) Color(0xFFEF4444).copy(alpha = 0.2f) else Color(0xFF059669).copy(alpha = 0.25f),
                    border = BorderStroke(1.dp, if (isAlertState) Color(0xFFEF4444) else Color(0xFF10B981))
                ) {
                    Text(
                        text = if (isAlertState) "MITIGATING" else "100% NOMINAL",
                        color = if (isAlertState) Color(0xFFF87171) else Color(0xFF34D399),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // 3 Pillar Highlights: Auto-Protect, Auto-Restore, Update Security
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Pillar 1: Auto-Protect
                PillarBox(
                    icon = Icons.Default.Security,
                    label = "Auto-Protect",
                    subtext = "Perimeter Sandbox",
                    isActive = currentStage == PostQuantumSecurityEngine.AutonomousStage.STAGE_1_PROTECT,
                    accentColor = Color(0xFF38BDF8),
                    modifier = Modifier.weight(1f)
                )

                // Pillar 2: Auto-Restore
                PillarBox(
                    icon = Icons.Default.LockReset,
                    label = "Auto-Restore",
                    subtext = "Golden State Rollback",
                    isActive = currentStage == PostQuantumSecurityEngine.AutonomousStage.STAGE_2_RESTORE,
                    accentColor = Color(0xFFFBBF24),
                    modifier = Modifier.weight(1f)
                )

                // Pillar 3: Update Security
                PillarBox(
                    icon = Icons.Default.VpnKey,
                    label = "Update Security",
                    subtext = "ML-KEM Key Rotate",
                    isActive = currentStage == PostQuantumSecurityEngine.AutonomousStage.STAGE_3_UPDATE_SEC,
                    accentColor = Color(0xFFA78BFA),
                    modifier = Modifier.weight(1f)
                )
            }

            // Live Execution Progress Bar if active
            AnimatedVisibility(
                visible = isCureRunning,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                Column(modifier = Modifier.padding(top = 12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = when (currentStage) {
                                PostQuantumSecurityEngine.AutonomousStage.STAGE_1_PROTECT -> "🛡️ [1/3] Quarantining outside threat at perimeter..."
                                PostQuantumSecurityEngine.AutonomousStage.STAGE_2_RESTORE -> "🔄 [2/3] Zeroizing buffers & restoring golden state..."
                                PostQuantumSecurityEngine.AutonomousStage.STAGE_3_UPDATE_SEC -> "⚡ [3/3] Rotating ML-KEM keys & learning signature..."
                                else -> "Autonomous protection active..."
                            },
                            color = Color(0xFFFBBF24),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                        CircularProgressIndicator(
                            modifier = Modifier.size(14.dp),
                            color = Color(0xFFFBBF24),
                            strokeWidth = 2.dp
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    LinearProgressIndicator(
                        progress = {
                            when (currentStage) {
                                PostQuantumSecurityEngine.AutonomousStage.STAGE_1_PROTECT -> 0.33f
                                PostQuantumSecurityEngine.AutonomousStage.STAGE_2_RESTORE -> 0.66f
                                PostQuantumSecurityEngine.AutonomousStage.STAGE_3_UPDATE_SEC -> 0.95f
                                else -> 1.0f
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.dp)
                            .clip(RoundedCornerShape(2.dp)),
                        color = Color(0xFFFBBF24),
                        trackColor = Color(0xFF1E293B)
                    )
                }
            }

            // Recent Neutralized Vector Summary (if available)
            if (lastResult != null && !isCureRunning) {
                Spacer(modifier = Modifier.height(12.dp))
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xFF1E1B4B).copy(alpha = 0.6f),
                    border = BorderStroke(1.dp, Color(0xFF4338CA).copy(alpha = 0.6f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = Color(0xFF34D399),
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = "Last Outside Threat Neutralized in ${lastResult.totalRecoveryTimeMs}ms",
                                color = Color(0xFF34D399),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Vector: ${lastResult.vectorDescription}",
                            color = Color(0xFFCBD5E1),
                            fontSize = 11.sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Rotated Key: ${lastResult.rotatedKeyFingerprint}",
                                color = Color(0xFFA5B4FC),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "•",
                                color = Color(0xFF64748B)
                            )
                            Text(
                                text = "Signature: ${lastResult.learnedSignatureHash}",
                                color = Color(0xFF38BDF8),
                                fontSize = 10.sp
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Autonomous Error Self-Fixer & Dynamic Protection Status Panel
            Spacer(modifier = Modifier.height(12.dp))
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = Color(0xFF0F172A).copy(alpha = 0.7f),
                border = BorderStroke(1.dp, Color(0xFF10B981).copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Shield,
                                contentDescription = null,
                                tint = Color(0xFF34D399),
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "AUTONOMOUS SELF-PROTECTION & HEAL",
                                color = Color(0xFF34D399),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.5.sp
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = Color(0xFF10B981).copy(alpha = 0.2f)
                        ) {
                            Text(
                                text = "100% IMMUNE",
                                color = Color(0xFF34D399),
                                fontSize = 9.sp,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Errors Auto-Fixed",
                                color = Color(0xFF94A3B8),
                                fontSize = 10.sp
                            )
                            Text(
                                text = "${selfHealingHealth.totalErrorsAutoFixed} Repaired (Zero Crash)",
                                color = Color(0xFFF1F5F9),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Holes Self-Healed",
                                color = Color(0xFF94A3B8),
                                fontSize = 10.sp
                            )
                            Text(
                                text = "${selfHealingHealth.holesPatchedCount + pqcState.totalAttacksNeutralized} Quarantined",
                                color = Color(0xFF38BDF8),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Advance Protections",
                                color = Color(0xFF94A3B8),
                                fontSize = 10.sp
                            )
                            Text(
                                text = "${selfHealingHealth.activeAdvanceRulesCount} Rules Minted",
                                color = Color(0xFFA5B4FC),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    if (lastHealedInfo != null) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = lastHealedInfo!!,
                            color = Color(0xFF34D399),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Action Buttons: Quick Intruder Threat Test + Error Auto-Fix Test + Console
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Button(
                    onClick = { showThreatPicker = true },
                    enabled = !isCureRunning && !isSimulatingErrorHeal,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF4F46E5),
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                    modifier = Modifier
                        .weight(1.3f)
                        .testTag("test_outside_threat_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.Bolt,
                        contentDescription = null,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Intruder Defense",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Button(
                    onClick = {
                        coroutineScope.launch {
                            isSimulatingErrorHeal = true
                            val event = AutonomousErrorSelfHealingEngine.simulateErrorAndAutoHeal(
                                AutonomousErrorSelfHealingEngine.SimulatedErrorType.ASTRONOMY_ARITHMETIC_NAN
                            )
                            lastHealedInfo = "Auto-Fixed ${event.errorType} in ${event.healingDurationMs}ms -> Minted ${event.newlyMintedRule.ruleId}"
                            isSimulatingErrorHeal = false
                        }
                    },
                    enabled = !isCureRunning && !isSimulatingErrorHeal,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF0D9488),
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                    modifier = Modifier
                        .weight(1.3f)
                        .testTag("test_error_autofix_btn")
                ) {
                    if (isSimulatingErrorHeal) {
                        CircularProgressIndicator(
                            color = Color.White,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(14.dp)
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = null,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Test Auto-Fix",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                OutlinedButton(
                    onClick = onOpenSecurityConsole,
                    border = BorderStroke(1.dp, Color(0xFFA5B4FC).copy(alpha = 0.7f)),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFA5B4FC)),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("open_security_console_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.Speed,
                        contentDescription = null,
                        modifier = Modifier.size(13.dp)
                    )
                    Spacer(modifier = Modifier.width(3.dp))
                    Text(
                        text = "Console",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }

    // Interactive Threat Vector Selection Dialog
    if (showThreatPicker) {
        OutsideThreatPickerDialog(
            onDismiss = { showThreatPicker = false },
            onSelectThreat = { threatSource ->
                showThreatPicker = false
                onTestOutsideThreat(threatSource)
            }
        )
    }
}

@Composable
private fun PillarBox(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    subtext: String,
    isActive: Boolean,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    val bgColor by animateColorAsState(
        targetValue = if (isActive) accentColor.copy(alpha = 0.25f) else Color(0xFF0F172A).copy(alpha = 0.7f),
        label = "pillarBg"
    )
    val borderColor by animateColorAsState(
        targetValue = if (isActive) accentColor else Color(0xFF334155).copy(alpha = 0.6f),
        label = "pillarBorder"
    )

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = bgColor,
        border = BorderStroke(1.dp, borderColor)
    ) {
        Column(
            modifier = Modifier.padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (isActive) accentColor else Color(0xFFCBD5E1),
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = label,
                color = if (isActive) accentColor else Color.White,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtext,
                color = Color(0xFF94A3B8),
                fontSize = 8.sp,
                textAlign = TextAlign.Center,
                lineHeight = 10.sp
            )
        }
    }
}

@Composable
fun OutsideThreatPickerDialog(
    onDismiss: () -> Unit,
    onSelectThreat: (PostQuantumSecurityEngine.OutsideThreatSource) -> Unit
) {
    var selectedCategoryFilter by remember { mutableStateOf(0) } // 0: All, 1: Outsider, 2: Insider

    val allThreats = listOf(
        // Outsider threats
        Triple(
            PostQuantumSecurityEngine.OutsideThreatSource.EXTERNAL_GPS_SPOOFING,
            "Outsider: Fake GPS Telemetry Spoofing",
            "External attacker broadcasts manipulated coordinates to skew crescent sighting & prayer ephemeris."
        ),
        Triple(
            PostQuantumSecurityEngine.OutsideThreatSource.ADVERSARIAL_PROMPT_PAYLOAD,
            "Outsider: Hostile Prompt Injection",
            "Jailbreak prompt attempting to exfiltrate secret keys, bypass guardrails, or corrupt celestial prompt states."
        ),
        Triple(
            PostQuantumSecurityEngine.OutsideThreatSource.EXTERNAL_NETWORK_INJECTION,
            "Outsider: MITM Network Payload Tampering",
            "Untrusted network endpoint injects forged astronomical packets with corrupted HMAC signatures."
        ),
        Triple(
            PostQuantumSecurityEngine.OutsideThreatSource.MEMORY_BUFFER_CORRUPTION,
            "Outsider: Ephemeris Memory Poisoning",
            "Hostile external probe attempts dirty memory overwrite of planetary VSOP87 calculation tables."
        ),
        Triple(
            PostQuantumSecurityEngine.OutsideThreatSource.UNAUTHORIZED_SQL_MUTATION,
            "Outsider: Database SQL Injection Probe",
            "Malicious SQL query injection targeting Room SQLite lunar observation entities & notes."
        ),
        Triple(
            PostQuantumSecurityEngine.OutsideThreatSource.OBSERVATORY_TELEMETRY_TAMPER,
            "Outsider: Telemetry Stream Forgery",
            "Corrupted azimuth/altitude feed from untrusted external server aiming to spoof telescope alignment."
        ),
        // Insider threats
        Triple(
            PostQuantumSecurityEngine.OutsideThreatSource.RUNTIME_INSTRUMENTATION_HOOK,
            "Insider: Frida/Xposed Method Hooking",
            "Hostile dynamic instrumentation framework hooks HijriAstronomyCalculator or prayer time routines."
        ),
        Triple(
            PostQuantumSecurityEngine.OutsideThreatSource.INSIDER_DEBUGGER_PTRACE_PROBE,
            "Insider: Debugger ptrace Attachment",
            "Rogue background process attaches debugger/tracer to process memory to dump session keys."
        ),
        Triple(
            PostQuantumSecurityEngine.OutsideThreatSource.INSIDER_MEMORY_BUFFER_INSPECTION,
            "Insider: Volatile Heap Memory Inspection",
            "Compromised local thread inspects application memory buffers to extract volatile lattice secrets."
        ),
        Triple(
            PostQuantumSecurityEngine.OutsideThreatSource.INSIDER_REFLECTION_TAMPER,
            "Insider: Hostile Reflection & Bytecode Probe",
            "Privilege escalation attempt using Java reflection to bypass internal boundary protections."
        ),
        Triple(
            PostQuantumSecurityEngine.OutsideThreatSource.INSIDER_SQLITE_DIRECT_MANIPULATION,
            "Insider: Direct SQLite File Hijack",
            "Unauthorized local process attempts direct SQLite file access bypassing Room DAO access controls."
        )
    )

    val displayedThreats = remember(selectedCategoryFilter) {
        when (selectedCategoryFilter) {
            1 -> allThreats.filter { it.first.threatOrigin == PostQuantumSecurityEngine.ThreatOrigin.OUTSIDER }
            2 -> allThreats.filter { it.first.threatOrigin == PostQuantumSecurityEngine.ThreatOrigin.INSIDER }
            else -> allThreats
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = Color(0xFF070B24),
            border = BorderStroke(1.5.dp, Color(0xFF4F46E5)),
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = Color(0xFF4F46E5).copy(alpha = 0.25f),
                            border = BorderStroke(1.dp, Color(0xFF818CF8)),
                            modifier = Modifier.size(34.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Shield,
                                    contentDescription = null,
                                    tint = Color(0xFF818CF8),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        Column {
                            Text(
                                text = "Intruder Defense & Self-Healing",
                                color = Color.White,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Outsider & Insider Threat Interception",
                                color = Color(0xFF94A3B8),
                                fontSize = 10.sp
                            )
                        }
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.size(28.dp)) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close",
                            tint = Color(0xFF94A3B8),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                // Architecture explanation banner
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color(0xFF10173D),
                    border = BorderStroke(1.dp, Color(0xFF26336B))
                ) {
                    Text(
                        text = "Any intrusion or probed hole triggers automatic Protect, zero-trust Restore (golden state rollback), and dynamically mints a brand-new Advance Protection Rule permanently immunizing CineLuna.",
                        color = Color(0xFFCBD5E1),
                        fontSize = 10.sp,
                        lineHeight = 14.sp,
                        modifier = Modifier.padding(10.dp)
                    )
                }

                // Category Filter Pills
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val filterLabels = listOf("All Vectors (11)", "Outsider (6)", "Insider (5)")
                    filterLabels.forEachIndexed { idx, label ->
                        val isSelected = selectedCategoryFilter == idx
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = if (isSelected) Color(0xFF4F46E5) else Color(0xFF131B4D),
                            border = BorderStroke(1.dp, if (isSelected) Color(0xFFA5B4FC) else Color(0xFF26336B)),
                            modifier = Modifier
                                .weight(1f)
                                .clickable { selectedCategoryFilter = idx }
                        ) {
                            Text(
                                text = label,
                                color = if (isSelected) Color.White else Color(0xFF94A3B8),
                                fontSize = 9.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(vertical = 6.dp, horizontal = 2.dp)
                            )
                        }
                    }
                }

                // Vector Items List
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 380.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(displayedThreats) { (source, title, desc) ->
                        val isOutsider = source.threatOrigin == PostQuantumSecurityEngine.ThreatOrigin.OUTSIDER
                        val badgeColor = if (isOutsider) Color(0xFF38BDF8) else Color(0xFFF43F5E)

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color(0xFF0F153E),
                            border = BorderStroke(1.dp, Color(0xFF232D60)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelectThreat(source) }
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(4.dp),
                                            color = badgeColor.copy(alpha = 0.2f),
                                            border = BorderStroke(1.dp, badgeColor.copy(alpha = 0.6f))
                                        ) {
                                            Text(
                                                text = if (isOutsider) "OUTSIDER" else "INSIDER",
                                                color = badgeColor,
                                                fontSize = 8.sp,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                            )
                                        }

                                        Text(
                                            text = title,
                                            color = Color(0xFFF1F5F9),
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }

                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = Color(0xFF4F46E5),
                                        modifier = Modifier.padding(start = 4.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Bolt,
                                                contentDescription = null,
                                                tint = Color.White,
                                                modifier = Modifier.size(11.dp)
                                            )
                                            Spacer(modifier = Modifier.width(2.dp))
                                            Text(
                                                text = "Test",
                                                color = Color.White,
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(3.dp))
                                Text(
                                    text = desc,
                                    color = Color(0xFF94A3B8),
                                    fontSize = 9.5.sp,
                                    lineHeight = 12.sp
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
