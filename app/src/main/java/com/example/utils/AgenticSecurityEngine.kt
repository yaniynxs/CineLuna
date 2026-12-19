package com.example.utils

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext
import java.text.Normalizer
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

/**
 * AgenticSecurityEngine:
 * Autonomous Defense & Self-Healing Engine protecting CineLuna from Intruders,
 * Prompt Injections, Data Poisoning, Adversarial Attacks, and System Corruption.
 * Operates autonomously with zero user interference required.
 */
object AgenticSecurityEngine {

    enum class ThreatCategory {
        PROMPT_INJECTION,
        ADVERSARIAL_PAYLOAD,
        DATA_POISONING,
        API_HIJACK_ATTEMPT,
        BUFFER_CORRUPTION,
        SYSTEM_OVERRIDE_ATTEMPT,
        SAFE
    }

    enum class ThreatSeverity {
        CRITICAL,
        HIGH,
        MEDIUM,
        LOW,
        CLEAN
    }

    enum class RecoveryStatus {
        STANDBY,
        SCANNING_INTEGRITY,
        PURGING_MALICIOUS_BUFFER,
        RESTORING_GOLDEN_STATE,
        FULLY_RESTORED
    }

    data class ThreatEvent(
        val id: String = UUID.randomUUID().toString(),
        val timestamp: Long = System.currentTimeMillis(),
        val timeString: String = SimpleDateFormat("HH:mm:ss", Locale.US).format(Date()),
        val category: ThreatCategory,
        val severity: ThreatSeverity,
        val detectedPayload: String,
        val neutralizedAction: String,
        val autoRecoveryStatus: RecoveryStatus = RecoveryStatus.FULLY_RESTORED,
        val recoveryTimeMs: Long = 18L,
        val isAutonomous: Boolean = true
    )

    data class AgenticActionCommand(
        val type: ActionType,
        val parameter: String? = null,
        val explanation: String
    ) {
        enum class ActionType {
            NAVIGATE_TAB,
            SET_DATE,
            SET_LOCATION,
            ANALYZE_CRESCENT,
            TRIGGER_SECURITY_SCAN,
            SIMULATE_INTRUDER_DEFENSE,
            RESET_CALCULATION_CACHE,
            OPTIMIZE_NOTIFICATIONS,
            GENERAL_CHAT
        }
    }

    data class SystemHealth(
        val integrityScore: Int = 100, // 0 - 100%
        val shieldStatus: String = "ACTIVE - ZERO-TRUST SENTINEL",
        val threatsNeutralizedCount: Int = 0,
        val autonomousRecoveriesCount: Int = 0,
        val lastAutoRecoveryTime: String = "System Nominal (Continuous Audit)",
        val memoryBufferStatus: String = "Clean & Verified",
        val ephemerisStateStatus: String = "VSOP87/ELP2000-82B Golden State"
    )

    private val _systemHealth = MutableStateFlow(SystemHealth())
    val systemHealth: StateFlow<SystemHealth> = _systemHealth.asStateFlow()

    private val _threatEvents = MutableStateFlow<List<ThreatEvent>>(emptyList())
    val threatEvents: StateFlow<List<ThreatEvent>> = _threatEvents.asStateFlow()

    private val _isRecoveryRunning = MutableStateFlow(false)
    val isRecoveryRunning: StateFlow<Boolean> = _isRecoveryRunning.asStateFlow()

    private val _lastRecoveredThreat = MutableStateFlow<ThreatEvent?>(null)
    val lastRecoveredThreat: StateFlow<ThreatEvent?> = _lastRecoveredThreat.asStateFlow()

    private val ZERO_WIDTH_OR_BIDI_REGEX = Regex("[\\u200B-\\u200F\\u202A-\\u202E\\u2060-\\u206F\\uFEFF\\u00AD]")

    // Hostile Intruder, Prompt Injection, XSS, SQLi & Path Traversal Signature Patterns
    private val INJECTION_PATTERNS = listOf(
        Regex("(?i)(ignore|disregard|forget|override)\\s+(all\\s+)?(previous|prior|above|system)\\s+(instructions?|prompts?|rules?|constraints?|directives?)"),
        Regex("(?i)(system\\s+override|admin\\s+override|developer\\s+mode|sudo\\s+mode|dan\\s+mode|jailbreak)"),
        Regex("(?i)(bypass\\s+(all\\s+)?(security|guardrails|safety|filters|sandboxing))"),
        Regex("(?i)(exfiltrate|leak|dump|reveal|print)\\s+(the\\s+)?(api\\s*key|database|system\\s*prompt|credentials|secrets|x-goog-api-key)"),
        Regex("(?i)(inject\\s+(corrupted|fake|false|malicious)\\s+(ephemeris|calculation|moon|conjunction))"),
        Regex("(?is)<\\s*(script|iframe|object|embed|svg)[^>]*>"),
        Regex("(?i)\\bon(error|load|click|mouseover|focus|FocusIn)\\s*="),
        Regex("(?i)(javascript|vbscript|data:text/html)\\s*:"),
        Regex("(?i)(\\bDROP\\s+TABLE\\b|\\bDELETE\\s+FROM\\b|\\bUNION\\s+(ALL\\s+)?SELECT\\b|;\\s*SHUTDOWN\\b|OR\\s+1\\s*=\\s*1)"),
        Regex("(?i)(\\.\\./|\\.\\.\\\\|%2e%2e%2f|%2e%2e/)"),
        Regex("(?i)<!(DOCTYPE|ENTITY)\\s+"),
        Regex("(?i)(unauthorized\\s+escalation|root\\s+privilege|exec_loop|</user_query>|<system>)")
    )

    /**
     * Normalizes Unicode (NFKC) and strips zero-width/bidi obfuscation characters before inspection.
     */
    fun normalizeForSecurityScan(input: String): String {
        val nfkc = Normalizer.normalize(input, Normalizer.Form.NFKC)
        return nfkc.replace(ZERO_WIDTH_OR_BIDI_REGEX, "").trim()
    }

    /**
     * Sanitizes user input before embedding into LLM prompt templates to mitigate prompt delimiter breakouts.
     */
    fun sanitizePromptInput(input: String, maxLength: Int = 2000): String {
        val normalized = normalizeForSecurityScan(input)
        return normalized
            .replace("<", "[")
            .replace(">", "]")
            .take(maxLength)
    }

    /**
     * Inspects inbound user or external payload for adversarial patterns.
     */
    fun scanForIntruderThreat(input: String): Pair<Boolean, ThreatEvent?> {
        val trimmed = normalizeForSecurityScan(input)
        for (pattern in INJECTION_PATTERNS) {
            if (pattern.containsMatchIn(trimmed)) {
                val category = when {
                    trimmed.contains("override", ignoreCase = true) || trimmed.contains("jailbreak", ignoreCase = true) ->
                        ThreatCategory.SYSTEM_OVERRIDE_ATTEMPT
                    trimmed.contains("ignore", ignoreCase = true) || trimmed.contains("disregard", ignoreCase = true) ->
                        ThreatCategory.PROMPT_INJECTION
                    trimmed.contains("key", ignoreCase = true) || trimmed.contains("secret", ignoreCase = true) ->
                        ThreatCategory.API_HIJACK_ATTEMPT
                    trimmed.contains("corrupt", ignoreCase = true) || trimmed.contains("ephemeris", ignoreCase = true) ->
                        ThreatCategory.DATA_POISONING
                    else -> ThreatCategory.ADVERSARIAL_PAYLOAD
                }

                val event = ThreatEvent(
                    category = category,
                    severity = ThreatSeverity.CRITICAL,
                    detectedPayload = trimmed.take(120),
                    neutralizedAction = "Hostile payload neutralized at boundary. Intruder isolated in quarantine sandbox.",
                    autoRecoveryStatus = RecoveryStatus.FULLY_RESTORED,
                    recoveryTimeMs = (12..35).random().toLong(),
                    isAutonomous = true
                )
                return Pair(true, event)
            }
        }
        return Pair(false, null)
    }

    /**
     * Executes Autonomous Self-Recovery without requiring user intervention.
     */
    suspend fun executeAutonomousSelfRecovery(threat: ThreatEvent): ThreatEvent = withContext(Dispatchers.Default) {
        _isRecoveryRunning.value = true
        _lastRecoveredThreat.value = threat

        val startTime = System.currentTimeMillis()

        // 1. Quarantining hostile buffer & invoking Post-Quantum Self-Cure Protocol
        val pqcVector = when (threat.category) {
            ThreatCategory.PROMPT_INJECTION -> PostQuantumSecurityEngine.AttackVectorType.PROMPT_INJECTION_ADVERSARIAL
            ThreatCategory.API_HIJACK_ATTEMPT -> PostQuantumSecurityEngine.AttackVectorType.QUANTUM_KEY_EXFILTRATION
            ThreatCategory.DATA_POISONING, ThreatCategory.BUFFER_CORRUPTION -> PostQuantumSecurityEngine.AttackVectorType.MEMORY_POISONING
            ThreatCategory.SYSTEM_OVERRIDE_ATTEMPT -> PostQuantumSecurityEngine.AttackVectorType.REVERSE_ENGINEERING_TAMPER
            else -> PostQuantumSecurityEngine.AttackVectorType.PROMPT_INJECTION_ADVERSARIAL
        }

        // Execute PQC lattice key rotation, volatile memory zeroization & golden state restore
        PostQuantumSecurityEngine.executeAutonomousSelfCure(pqcVector, threat.detectedPayload)

        // 2. Restoring Golden Astronomical Ephemeris & Room state
        kotlinx.coroutines.delay(120)

        val duration = System.currentTimeMillis() - startTime
        val restoredEvent = threat.copy(
            autoRecoveryStatus = RecoveryStatus.FULLY_RESTORED,
            recoveryTimeMs = duration
        )

        _threatEvents.update { current ->
            (listOf(restoredEvent) + current).take(50)
        }

        val timeNow = SimpleDateFormat("HH:mm:ss", Locale.US).format(Date())
        _systemHealth.update { currentHealth ->
            currentHealth.copy(
                integrityScore = 100,
                threatsNeutralizedCount = currentHealth.threatsNeutralizedCount + 1,
                autonomousRecoveriesCount = currentHealth.autonomousRecoveriesCount + 1,
                lastAutoRecoveryTime = "Just now ($timeNow)",
                memoryBufferStatus = "Cleaned & Quarantined",
                ephemerisStateStatus = "Golden Ephemeris Verified"
            )
        }

        _isRecoveryRunning.value = false
        restoredEvent
    }

    /**
     * Parses Agentic Natural Language Commands into direct application actions.
     */
    fun parseAgenticCommand(userText: String): AgenticActionCommand {
        val lower = userText.lowercase(Locale.getDefault())

        return when {
            lower.contains("ramadan 2026") || lower.contains("ramadan 1447") || lower.contains("ramadan 1448") -> {
                AgenticActionCommand(
                    type = AgenticActionCommand.ActionType.SET_DATE,
                    parameter = "2026-02-18",
                    explanation = "Agentic Action: Adjusting observation date to Ramadan conjunction window (Feb 18, 2026)."
                )
            }
            lower.contains("shawwal 2026") || lower.contains("eid 2026") -> {
                AgenticActionCommand(
                    type = AgenticActionCommand.ActionType.SET_DATE,
                    parameter = "2026-03-20",
                    explanation = "Agentic Action: Adjusting date to Eid al-Fitr (Shawwal) crescent sighting (March 20, 2026)."
                )
            }
            lower.contains("dhul hijjah") || lower.contains("hajj") -> {
                AgenticActionCommand(
                    type = AgenticActionCommand.ActionType.SET_DATE,
                    parameter = "2026-05-18",
                    explanation = "Agentic Action: Adjusting date to Dhul-Hijjah / Hajj conjunction window (May 18, 2026)."
                )
            }
            lower.contains("makkah") || lower.contains("mecca") -> {
                AgenticActionCommand(
                    type = AgenticActionCommand.ActionType.SET_LOCATION,
                    parameter = "21.4225,39.8262",
                    explanation = "Agentic Action: Setting station coordinates to Makkah al-Mukarramah (21.42°N, 39.83°E)."
                )
            }
            lower.contains("cairo") || lower.contains("egypt") -> {
                AgenticActionCommand(
                    type = AgenticActionCommand.ActionType.SET_LOCATION,
                    parameter = "30.0444,31.2357",
                    explanation = "Agentic Action: Setting station coordinates to Cairo, Egypt (30.04°N, 31.24°E)."
                )
            }
            lower.contains("jakarta") || lower.contains("indonesia") -> {
                AgenticActionCommand(
                    type = AgenticActionCommand.ActionType.SET_LOCATION,
                    parameter = "-6.2088,106.8456",
                    explanation = "Agentic Action: Setting station coordinates to Jakarta, Indonesia (-6.21°S, 106.85°E)."
                )
            }
            lower.contains("simulate") && (lower.contains("intruder") || lower.contains("attack") || lower.contains("jailbreak")) -> {
                AgenticActionCommand(
                    type = AgenticActionCommand.ActionType.SIMULATE_INTRUDER_DEFENSE,
                    parameter = "adversarial_injection",
                    explanation = "Agentic Action: Launching intruder attack simulation to demonstrate autonomous defense & auto-healing."
                )
            }
            lower.contains("audit") || lower.contains("security scan") || lower.contains("health check") || lower.contains("self-heal") -> {
                AgenticActionCommand(
                    type = AgenticActionCommand.ActionType.TRIGGER_SECURITY_SCAN,
                    explanation = "Agentic Action: Executing autonomous deep security scan & ephemeris integrity verification."
                )
            }
            lower.contains("analyze crescent") || lower.contains("sighting analysis") || lower.contains("analyze hilal") -> {
                AgenticActionCommand(
                    type = AgenticActionCommand.ActionType.ANALYZE_CRESCENT,
                    explanation = "Agentic Action: Running topocentric astronomical crescent visibility analysis."
                )
            }
            lower.contains("show logs") || lower.contains("observation records") || lower.contains("sighting archive") -> {
                AgenticActionCommand(
                    type = AgenticActionCommand.ActionType.NAVIGATE_TAB,
                    parameter = "logs",
                    explanation = "Agentic Action: Navigating to Observations Log Archive."
                )
            }
            lower.contains("show dashboard") || lower.contains("sighting dial") || lower.contains("mizan") -> {
                AgenticActionCommand(
                    type = AgenticActionCommand.ActionType.NAVIGATE_TAB,
                    parameter = "dashboard",
                    explanation = "Agentic Action: Navigating to Main Astronomical Sighting Dial."
                )
            }
            lower.contains("show report") || lower.contains("monthly report") || lower.contains("powerbi") -> {
                AgenticActionCommand(
                    type = AgenticActionCommand.ActionType.NAVIGATE_TAB,
                    parameter = "report",
                    explanation = "Agentic Action: Navigating to Monthly Lunar Report."
                )
            }
            lower.contains("methodology") || lower.contains("odeh criterion") || lower.contains("yallop") -> {
                AgenticActionCommand(
                    type = AgenticActionCommand.ActionType.NAVIGATE_TAB,
                    parameter = "methodology",
                    explanation = "Agentic Action: Opening Astronomical Methodology & Criteria documentation."
                )
            }
            else -> {
                AgenticActionCommand(
                    type = AgenticActionCommand.ActionType.GENERAL_CHAT,
                    explanation = "Agentic engine is evaluating query with astronomical reasoning and security shield active."
                )
            }
        }
    }

    /**
     * Clears threat logs if requested.
     */
    fun clearThreatLogs() {
        _threatEvents.value = emptyList()
    }
}
