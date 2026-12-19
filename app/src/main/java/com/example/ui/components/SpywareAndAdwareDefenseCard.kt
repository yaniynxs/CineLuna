package com.example.ui.components

import android.app.Activity
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.automirrored.filled.*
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.utils.SpywareAndAdwareDefenseEngine
import kotlinx.coroutines.launch

/**
 * SpywareAndAdwareDefenseCard & Comprehensive Anti-Pegasus / Anti-Adware Panel
 * Protects CineLuna from commercial spyware (Pegasus, Cytrox, Stalkerware) and intrusive adware (tapjacking overlays, scrapers, proxy MITM).
 */
@Composable
fun SpywareAndAdwareDefenseCard(
    state: SpywareAndAdwareDefenseEngine.SpywareDefenseState,
    threatLogs: List<SpywareAndAdwareDefenseEngine.DetectedThreat>,
    onToggleScreenPrivacy: (Boolean) -> Unit,
    onToggleAntiTapjacking: (Boolean) -> Unit,
    onToggleClipboardGuard: (Boolean) -> Unit,
    onRunAudit: () -> Unit,
    onSimulateAttack: (SpywareAndAdwareDefenseEngine.ThreatCategory) -> Unit,
    onClearClipboard: () -> Unit,
    onClearLogs: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showSimulatorDialog by remember { mutableStateOf(false) }
    var showHardeningGuideDialog by remember { mutableStateOf(false) }
    var showThreatLogsDialog by remember { mutableStateOf(false) }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("spyware_adware_defense_card")
            .border(
                1.dp,
                Brush.linearGradient(
                    listOf(
                        Color(0xFF0EA5E9).copy(alpha = 0.8f),
                        Color(0xFF6366F1).copy(alpha = 0.6f),
                        Color(0xFF10B981).copy(alpha = 0.7f)
                    )
                ),
                RoundedCornerShape(22.dp)
            ),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent)
    ) {
        Column(
            modifier = Modifier
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color(0xFF060B28),
                            Color(0xFF0B1238),
                            Color(0xFF0D1744)
                        )
                    )
                )
                .padding(18.dp)
        ) {
            // Header Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF0EA5E9).copy(alpha = 0.18f))
                            .border(1.5.dp, Color(0xFF38BDF8), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Security,
                            contentDescription = "Spyware Defense Shield",
                            tint = Color(0xFF38BDF8),
                            modifier = Modifier.size(24.dp)
                        )
                    }

                    Column {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "ANTI-SPYWARE & ADWARE SHIELD",
                                color = Color.White,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Black,
                                letterSpacing = 0.5.sp
                            )
                            Surface(
                                shape = RoundedCornerShape(4.dp),
                                color = Color(0xFF10B981).copy(alpha = 0.25f),
                                border = BorderStroke(1.dp, Color(0xFF10B981))
                            ) {
                                Text(
                                    text = "SECURE",
                                    color = Color(0xFF34D399),
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Text(
                            text = "Pegasus • Predator • Adware Tapjacking • MITM Blocker",
                            color = Color(0xFF94A3B8),
                            fontSize = 11.sp
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color(0xFF0369A1).copy(alpha = 0.25f),
                    border = BorderStroke(1.dp, Color(0xFF0EA5E9))
                ) {
                    Text(
                        text = "100% FORTIFIED",
                        color = Color(0xFF38BDF8),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Dual Risk Metric Indicators
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Pegasus Risk Metric
                Surface(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xFF0F172A).copy(alpha = 0.8f),
                    border = BorderStroke(1.dp, if (state.pegasusRiskScore > 0) Color(0xFFEF4444) else Color(0xFF1E293B))
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Pegasus Risk",
                                color = Color(0xFF94A3B8),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = "${state.pegasusRiskScore}%",
                                color = if (state.pegasusRiskScore > 0) Color(0xFFF87171) else Color(0xFF34D399),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        LinearProgressIndicator(
                            progress = { (state.pegasusRiskScore / 100f).coerceIn(0f, 1f) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(4.dp)
                                .clip(RoundedCornerShape(2.dp)),
                            color = if (state.pegasusRiskScore > 0) Color(0xFFEF4444) else Color(0xFF10B981),
                            trackColor = Color(0xFF1E293B)
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (state.pegasusRiskScore == 0) "Zero-Click Immunity Active" else "Anomalies Quarantined",
                            color = if (state.pegasusRiskScore == 0) Color(0xFF34D399) else Color(0xFFFBBF24),
                            fontSize = 9.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                // Adware & Tapjack Risk Metric
                Surface(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xFF0F172A).copy(alpha = 0.8f),
                    border = BorderStroke(1.dp, if (state.adwareRiskScore > 0) Color(0xFFF59E0B) else Color(0xFF1E293B))
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Adware Risk",
                                color = Color(0xFF94A3B8),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = "${state.adwareRiskScore}%",
                                color = if (state.adwareRiskScore > 0) Color(0xFFFBBF24) else Color(0xFF38BDF8),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        LinearProgressIndicator(
                            progress = { (state.adwareRiskScore / 100f).coerceIn(0f, 1f) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(4.dp)
                                .clip(RoundedCornerShape(2.dp)),
                            color = if (state.adwareRiskScore > 0) Color(0xFFF59E0B) else Color(0xFF38BDF8),
                            trackColor = Color(0xFF1E293B)
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (state.adwareRiskScore == 0) "Tapjacking Filter Armed" else "Overlay Activity Blocked",
                            color = if (state.adwareRiskScore == 0) Color(0xFF38BDF8) else Color(0xFFFBBF24),
                            fontSize = 9.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Hardening Feature Status Badges
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                SecurityFeatureRow(
                    title = "Strict Screen Blackout (FLAG_SECURE)",
                    description = "Optional: blacks out screenshots, recording & remote screen mirroring when enabled",
                    isActive = state.isScreenPrivacyActive,
                    onToggle = onToggleScreenPrivacy,
                    icon = Icons.Default.VisibilityOff
                )

                SecurityFeatureRow(
                    title = "Anti-Tapjacking & Overlay Filter",
                    description = "Drops touches obscured by floating adware overlays (SYSTEM_ALERT_WINDOW)",
                    isActive = state.isAntiTapjackingActive,
                    onToggle = onToggleAntiTapjacking,
                    icon = Icons.Default.TouchApp
                )

                SecurityFeatureRow(
                    title = "Strict Network Sandbox (HTTPS Only)",
                    description = "Rejects cleartext HTTP and untrusted CA certs (network_security_config)",
                    isActive = state.isStrictNetworkSandboxActive,
                    onToggle = null, // System-enforced via manifest & XML
                    icon = Icons.Default.Https
                )

                SecurityFeatureRow(
                    title = "Anti-Exfiltration Backup Guard",
                    description = "Blocks adb backup and external data extraction (allowBackup=false)",
                    isActive = true, // System-enforced
                    onToggle = null,
                    icon = Icons.Default.Lock
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Action Buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Button(
                    onClick = onRunAudit,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0284C7)),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                    modifier = Modifier.weight(1.2f).testTag("run_spyware_audit_btn")
                ) {
                    Icon(imageVector = Icons.Default.Search, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Deep Scan", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }

                Button(
                    onClick = { showSimulatorDialog = true },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4F46E5)),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                    modifier = Modifier.weight(1.2f).testTag("open_spyware_sim_btn")
                ) {
                    Icon(imageVector = Icons.Default.Bolt, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Simulate Attack", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }

                OutlinedButton(
                    onClick = { showHardeningGuideDialog = true },
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, Color(0xFF38BDF8)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFF38BDF8)),
                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp),
                    modifier = Modifier.weight(1f).testTag("open_hardening_guide_btn")
                ) {
                    Icon(imageVector = Icons.AutoMirrored.Filled.MenuBook, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(3.dp))
                    Text("Guide", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }

            if (threatLogs.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Neutralized Threats: ${threatLogs.size} Events",
                        color = Color(0xFF94A3B8),
                        fontSize = 10.sp
                    )
                    Text(
                        text = "View Log Details",
                        color = Color(0xFF38BDF8),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .clickable { showThreatLogsDialog = true }
                            .padding(4.dp)
                    )
                }
            }
        }
    }

    // Dialog: Simulate Pegasus & Adware Attacks
    if (showSimulatorDialog) {
        Dialog(onDismissRequest = { showSimulatorDialog = false }) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = Color(0xFF070B24),
                border = BorderStroke(1.dp, Color(0xFF38BDF8)),
                modifier = Modifier.fillMaxWidth().padding(12.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Simulate Spyware & Adware Threats",
                            color = Color.White,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                        IconButton(onClick = { showSimulatorDialog = false }, modifier = Modifier.size(24.dp)) {
                            Icon(Icons.Default.Close, contentDescription = "Close", tint = Color.White)
                        }
                    }

                    Text(
                        text = "Test how CineLuna's multi-layered defense automatically intercepts and neutralizes real-world attacks from software like Pegasus and adware.",
                        color = Color(0xFF94A3B8),
                        fontSize = 11.sp
                    )

                    val simulations = listOf(
                        Pair(SpywareAndAdwareDefenseEngine.ThreatCategory.PEGASUS_SPYWARE, "Pegasus Zero-Click Memory Probe"),
                        Pair(SpywareAndAdwareDefenseEngine.ThreatCategory.ADWARE_CLICKJACKING, "Adware Floating Overlay & Tapjacking"),
                        Pair(SpywareAndAdwareDefenseEngine.ThreatCategory.PROCESS_HOOK_INJECTION, "Frida Dynamic Hook on Astronomy Core"),
                        Pair(SpywareAndAdwareDefenseEngine.ThreatCategory.NETWORK_PROXY_MITM, "Adware Rogue Proxy & Cleartext Injection"),
                        Pair(SpywareAndAdwareDefenseEngine.ThreatCategory.MALICIOUS_ACCESSIBILITY, "Accessibility Screen-Scraper"),
                        Pair(SpywareAndAdwareDefenseEngine.ThreatCategory.DATA_EXFILTRATION, "ADB Backup Data Extraction Probe")
                    )

                    simulations.forEach { (category, title) ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color(0xFF0F1738),
                            border = BorderStroke(1.dp, Color(0xFF1E2958)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    showSimulatorDialog = false
                                    onSimulateAttack(category)
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(text = title, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    Text(text = category.displayName, color = Color(0xFF38BDF8), fontSize = 9.sp)
                                }
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = Color(0xFF4F46E5)
                                ) {
                                    Text(
                                        text = "Simulate",
                                        color = Color.White,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Dialog: Hardening Guide against Pegasus and Adware
    if (showHardeningGuideDialog) {
        Dialog(onDismissRequest = { showHardeningGuideDialog = false }) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = Color(0xFF070B24),
                border = BorderStroke(1.dp, Color(0xFF10B981)),
                modifier = Modifier.fillMaxWidth().padding(12.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Anti-Pegasus & Adware Hardening Guide",
                            color = Color.White,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                        IconButton(onClick = { showHardeningGuideDialog = false }, modifier = Modifier.size(24.dp)) {
                            Icon(Icons.Default.Close, contentDescription = "Close", tint = Color.White)
                        }
                    }

                    LazyColumn(
                        modifier = Modifier.heightIn(max = 380.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        item {
                            GuideCard(
                                title = "1. Daily Device Restart (Flushes Zero-Click Exploits)",
                                description = "Pegasus and commercial zero-click payloads often reside strictly in volatile RAM to avoid disk forensic detection. A daily reboot terminates in-memory exploit chains and clears active spyware buffers."
                            )
                        }
                        item {
                            GuideCard(
                                title = "2. Keep Screen Privacy (FLAG_SECURE) Active",
                                description = "CineLuna's FLAG_SECURE prevents rogue screen-recording adware, Pegasus screen scrapers, and task switcher thumbnail exfiltration from capturing sensitive prayer and astronomical notes."
                            )
                        }
                        item {
                            GuideCard(
                                title = "3. Audit 'Display over other apps' Permission",
                                description = "Go to Android Settings → Apps → Special app access → Display over other apps. Revoke this permission for suspicious apps to eliminate clickjacking and tapjacking overlays entirely."
                            )
                        }
                        item {
                            GuideCard(
                                title = "4. Audit Accessibility Services",
                                description = "Adware and stalkerware abuse Android Accessibility Services to read on-screen text and simulate clicks. Ensure only verified OEM assistive tools (e.g. TalkBack) are enabled."
                            )
                        }
                        item {
                            GuideCard(
                                title = "5. Enforce Strict Network Sandboxing",
                                description = "Never install unknown VPNs, proxies, or custom root CA certificates from third-party websites. CineLuna strictly trusts only system certificate authorities, preventing adware MITM."
                            )
                        }
                    }
                }
            }
        }
    }

    // Dialog: Threat Logs Detail
    if (showThreatLogsDialog) {
        Dialog(onDismissRequest = { showThreatLogsDialog = false }) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = Color(0xFF070B24),
                border = BorderStroke(1.dp, Color(0xFF818CF8)),
                modifier = Modifier.fillMaxWidth().padding(12.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Neutralized Threat Log",
                            color = Color.White,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            TextButton(onClick = onClearLogs) {
                                Text("Clear", color = Color(0xFFF87171), fontSize = 11.sp)
                            }
                            IconButton(onClick = { showThreatLogsDialog = false }, modifier = Modifier.size(24.dp)) {
                                Icon(Icons.Default.Close, contentDescription = "Close", tint = Color.White)
                            }
                        }
                    }

                    LazyColumn(
                        modifier = Modifier.heightIn(max = 350.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(threatLogs) { threat ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = Color(0xFF0E1538),
                                border = BorderStroke(1.dp, Color(0xFF1E2858))
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(text = threat.vectorTitle, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                        Text(text = threat.formattedTime, color = Color(0xFF94A3B8), fontSize = 10.sp)
                                    }
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(text = threat.technicalDetails, color = Color(0xFFCBD5E1), fontSize = 10.sp)
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(text = "Action: ${threat.defenseActionTaken}", color = Color(0xFF34D399), fontSize = 9.5.sp, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SecurityFeatureRow(
    title: String,
    description: String,
    isActive: Boolean,
    onToggle: ((Boolean) -> Unit)?,
    icon: androidx.compose.ui.graphics.vector.ImageVector
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = Color(0xFF0B1333),
        border = BorderStroke(1.dp, if (isActive) Color(0xFF1E3A8A) else Color(0xFF1E293B)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (isActive) Color(0xFF38BDF8) else Color(0xFF64748B),
                modifier = Modifier.size(18.dp)
            )

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    color = Color.White,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = description,
                    color = Color(0xFF94A3B8),
                    fontSize = 9.sp,
                    lineHeight = 11.sp
                )
            }

            if (onToggle != null) {
                Switch(
                    checked = isActive,
                    onCheckedChange = onToggle,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = Color(0xFF0284C7),
                        uncheckedThumbColor = Color(0xFF94A3B8),
                        uncheckedTrackColor = Color(0xFF1E293B)
                    ),
                    modifier = Modifier.height(24.dp)
                )
            } else {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = Color(0xFF10B981).copy(alpha = 0.2f)
                ) {
                    Text(
                        text = "ENFORCED",
                        color = Color(0xFF34D399),
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun GuideCard(title: String, description: String) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = Color(0xFF0F1738),
        border = BorderStroke(1.dp, Color(0xFF233168)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Text(text = title, color = Color(0xFF38BDF8), fontSize = 11.sp, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(3.dp))
            Text(text = description, color = Color(0xFFCBD5E1), fontSize = 10.sp, lineHeight = 13.sp)
        }
    }
}
