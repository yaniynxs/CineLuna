package com.example.utils

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.net.IDN
import java.net.URI
import java.util.Locale
import java.util.concurrent.atomic.AtomicLong

object SafeBrowsingEngine {

    enum class BlockType {
        ADWARE,
        PHISHING,
        TRACKER,
        CUSTOM,
        UNVERIFIED_SOURCE,
        SAFE
    }

    // Authoritative Approved & Trusted Source Domains (Zero-Trust Verified List)
    val APPROVED_TRUSTED_DOMAINS = setOf(
        "quran.com",
        "sunnah.com",
        "everyayah.com",
        "windy.com",
        "zoom.earth",
        "google.com",
        "maps.google.com",
        "generativelanguage.googleapis.com",
        "cdnjs.cloudflare.com",
        "unpkg.com",
        "developer.android.com",
        "android.com",
        "w3.org"
    )

    private val SAFE_EXTERNAL_SCHEMES = setOf("https", "http")

    data class BlockStats(
        val adwareBlocked: Int,
        val phishingBlocked: Int,
        val trackerBlocked: Int,
        val customBlocked: Int,
        val totalChecked: Int
    )

    data class AuditLogEntry(
        val id: Long,
        val timestamp: Long,
        val url: String,
        val domain: String,
        val blockType: BlockType,
        val isBlocked: Boolean
    )

    private const val PREFS_NAME = "safe_browsing_prefs"
    private const val KEY_SAFE_BROWSING = "enable_safe_browsing"
    private const val KEY_AD_BLOCKER = "enable_ad_blocker"
    private const val KEY_ANTI_TRACKING = "enable_anti_tracking"
    private const val KEY_CUSTOM_BLOCKS = "custom_blocked_domains"
    private const val KEY_STAT_ADWARE = "stat_adware"
    private const val KEY_STAT_PHISHING = "stat_phishing"
    private const val KEY_STAT_TRACKER = "stat_tracker"
    private const val KEY_STAT_CUSTOM = "stat_custom"
    private const val KEY_STAT_TOTAL = "stat_total_checked"

    // Default adware and tracker domains
    private val DEFAULT_AD_DOMAINS = setOf(
        "doubleclick.net",
        "googleads.g.doubleclick.net",
        "googlesyndication.com",
        "adservice.google.com",
        "adcolony.com",
        "applovin.com",
        "unityads.unity3d.com",
        "adnxs.com",
        "mopub.com",
        "outbrain.com",
        "taboola.com",
        "scorecardresearch.com",
        "flurry.com",
        "chartbeat.com",
        "quantserve.com",
        "crazyegg.com",
        "carbonads.net",
        "buysellads.com",
        "adskeeper.co.uk",
        "popads.net",
        "popcash.net",
        "propellerads.com",
        "clickadu.com",
        "adsterra.com",
        "bidvertiser.com",
        "infolinks.com",
        "yllix.com",
        "adnxs-simple.com"
    )

    // Default phishing, malware and scam domains
    private val DEFAULT_PHISHING_DOMAINS = setOf(
        "phishing-test-site.com",
        "paypal-security-update.com",
        "malicious-malware-site.org",
        "hijri-gift-scam.net",
        "quran-premium-unlocked.su",
        "sunnah-donation-malware.cc",
        "block-ads-scam.info",
        "free-ramadan-rewards.xyz",
        "get-rich-hijri.com",
        "halal-crypto-scam.co",
        "makkah-live-stream-malware.xyz",
        "kaaba-gold-scam.info",
        "islamic-charity-scam.net",
        "download-quran-apk-virus.cn"
    )

    // Default telemetry and tracking domains
    private val DEFAULT_TRACKER_DOMAINS = setOf(
        "google-analytics.com",
        "ssl.google-analytics.com",
        "crashlytics.com",
        "amplitude.com",
        "mixpanel.com",
        "facebook.com",
        "telemetry.sh",
        "telemetry.net",
        "stats.g.doubleclick.net",
        "tracking-pixel.com"
    )

    // Reactive log of recently audited/blocked requests (in-memory, up to 50 entries)
    private val _auditLogs = MutableStateFlow<List<AuditLogEntry>>(emptyList())
    val auditLogs: StateFlow<List<AuditLogEntry>> = _auditLogs.asStateFlow()

    private val logIdCounter = AtomicLong(0L)

    // Preference Getters & Setters
    fun isSafeBrowsingEnabled(context: Context): Boolean {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_SAFE_BROWSING, true)
    }

    fun setSafeBrowsingEnabled(context: Context, enabled: Boolean) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_SAFE_BROWSING, enabled)
            .apply()
    }

    fun isAdBlockerEnabled(context: Context): Boolean {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_AD_BLOCKER, true)
    }

    fun setAdBlockerEnabled(context: Context, enabled: Boolean) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_AD_BLOCKER, enabled)
            .apply()
    }

    fun isAntiTrackingEnabled(context: Context): Boolean {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_ANTI_TRACKING, true)
    }

    fun setAntiTrackingEnabled(context: Context, enabled: Boolean) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_ANTI_TRACKING, enabled)
            .apply()
    }

    fun getCustomBlockedDomains(context: Context): Set<String> {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getStringSet(KEY_CUSTOM_BLOCKS, emptySet())?.toSet() ?: emptySet()
    }

    fun addCustomBlockedDomain(context: Context, domain: String) {
        val trimmed = normalizeHost(domain)
        if (trimmed.isEmpty()) return
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val current = prefs.getStringSet(KEY_CUSTOM_BLOCKS, emptySet())?.toMutableSet() ?: mutableSetOf()
        current.add(trimmed)
        prefs.edit().putStringSet(KEY_CUSTOM_BLOCKS, current).apply()
    }

    fun removeCustomBlockedDomain(context: Context, domain: String) {
        val trimmed = normalizeHost(domain)
        if (trimmed.isEmpty()) return
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val current = prefs.getStringSet(KEY_CUSTOM_BLOCKS, emptySet())?.toMutableSet() ?: return
        if (current.remove(trimmed)) {
            prefs.edit().putStringSet(KEY_CUSTOM_BLOCKS, current).apply()
        }
    }

    // Statistics management
    fun getStats(context: Context): BlockStats {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return BlockStats(
            adwareBlocked = prefs.getInt(KEY_STAT_ADWARE, 0),
            phishingBlocked = prefs.getInt(KEY_STAT_PHISHING, 0),
            trackerBlocked = prefs.getInt(KEY_STAT_TRACKER, 0),
            customBlocked = prefs.getInt(KEY_STAT_CUSTOM, 0),
            totalChecked = prefs.getInt(KEY_STAT_TOTAL, 0)
        )
    }

    fun clearStats(context: Context) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putInt(KEY_STAT_ADWARE, 0)
            .putInt(KEY_STAT_PHISHING, 0)
            .putInt(KEY_STAT_TRACKER, 0)
            .putInt(KEY_STAT_CUSTOM, 0)
            .putInt(KEY_STAT_TOTAL, 0)
            .apply()
    }

    private fun incrementStat(context: Context, key: String) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val current = prefs.getInt(key, 0)
        prefs.edit().putInt(key, current + 1).apply()
    }

    private fun normalizeHost(rawHost: String): String {
        val clean = rawHost.trim().trimEnd('.').lowercase(Locale.US)
        if (clean.isEmpty() || clean.any { it.isWhitespace() || it == '@' || it == '\\' }) {
            return ""
        }
        return try {
            IDN.toASCII(clean, IDN.ALLOW_UNASSIGNED).lowercase(Locale.US)
        } catch (_: Exception) {
            ""
        }
    }

    private data class ParsedUrlInfo(
        val scheme: String,
        val host: String,
        val hasUserInfo: Boolean
    )

    private fun parseUrlStrict(urlString: String): ParsedUrlInfo? {
        val trimmed = urlString.trim()
        if (trimmed.isEmpty() || trimmed.any { it.isISOControl() }) return null
        return try {
            val javaUri = URI(trimmed)
            val scheme = javaUri.scheme?.lowercase(Locale.US).orEmpty()
            val hasUserInfo = javaUri.rawUserInfo != null
            val host = normalizeHost(javaUri.host.orEmpty())
            if (host.isEmpty()) {
                val androidUri = Uri.parse(trimmed)
                val androidScheme = androidUri.scheme?.lowercase(Locale.US) ?: scheme
                val androidUserInfo = androidUri.userInfo != null || hasUserInfo
                val androidHost = normalizeHost(androidUri.host.orEmpty())
                ParsedUrlInfo(androidScheme, androidHost, androidUserInfo)
            } else {
                ParsedUrlInfo(scheme, host, hasUserInfo)
            }
        } catch (_: Exception) {
            try {
                val androidUri = Uri.parse(trimmed)
                val scheme = androidUri.scheme?.lowercase(Locale.US).orEmpty()
                val hasUserInfo = androidUri.userInfo != null || trimmed.substringAfter("://", "").substringBefore('/').contains('@')
                val host = normalizeHost(androidUri.host.orEmpty())
                ParsedUrlInfo(scheme, host, hasUserInfo)
            } catch (_: Exception) {
                null
            }
        }
    }

    private fun hostMatchesRule(host: String, rule: String): Boolean {
        val cleanHost = host.trim().lowercase(Locale.US)
        val cleanRule = rule.trim().trimEnd('.').lowercase(Locale.US)
        if (cleanHost.isEmpty() || cleanRule.isEmpty()) return false
        return cleanHost == cleanRule || cleanHost.endsWith(".$cleanRule")
    }

    /**
     * Checks whether a URL uses an allowed external web scheme (https or http) and no dangerous scheme.
     */
    fun isAllowedWebScheme(urlString: String, requireHttps: Boolean = true): Boolean {
        val parsed = parseUrlStrict(urlString) ?: return false
        if (parsed.hasUserInfo || parsed.host.isEmpty()) return false
        return if (requireHttps) parsed.scheme == "https" else parsed.scheme in SAFE_EXTERNAL_SCHEMES
    }

    // Verification helper: strictly enforces HTTPS and verified host with dot-boundary matching
    fun isApprovedTrustedSource(urlString: String): Boolean {
        val parsed = parseUrlStrict(urlString) ?: return false
        if (parsed.scheme != "https" || parsed.hasUserInfo || parsed.host.isEmpty()) {
            return false
        }
        return APPROVED_TRUSTED_DOMAINS.any { approved ->
            hostMatchesRule(parsed.host, approved)
        }
    }

    fun isUrlSafe(urlString: String): Boolean = isApprovedTrustedSource(urlString)

    // Main Security Checking Function
    fun checkUrlSecurity(context: Context, urlString: String): Pair<BlockType, Boolean> {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val safeBrowsingEnabled = prefs.getBoolean(KEY_SAFE_BROWSING, true)
        val adBlockerEnabled = prefs.getBoolean(KEY_AD_BLOCKER, true)
        val antiTrackingEnabled = prefs.getBoolean(KEY_ANTI_TRACKING, true)
        val customDomains = prefs.getStringSet(KEY_CUSTOM_BLOCKS, emptySet()) ?: emptySet()

        incrementStat(context, KEY_STAT_TOTAL)

        val cleanUrl = urlString.trim()
        val parsed = parseUrlStrict(cleanUrl)
        val domain = parsed?.host.orEmpty()

        // 0. Reject dangerous/non-HTTPS schemes, empty hosts, and @ userinfo spoofing immediately
        if (parsed == null || parsed.scheme != "https" || parsed.hasUserInfo || domain.isEmpty()) {
            incrementStat(context, KEY_STAT_PHISHING)
            addAuditLog(cleanUrl, domain.ifEmpty { cleanUrl.take(40) }, BlockType.PHISHING, true)
            return Pair(BlockType.PHISHING, true)
        }

        // 1. Check custom blocks (always active regardless of other switches if set)
        if (customDomains.any { custom -> custom.isNotBlank() && hostMatchesRule(domain, custom) }) {
            incrementStat(context, KEY_STAT_CUSTOM)
            addAuditLog(cleanUrl, domain, BlockType.CUSTOM, true)
            return Pair(BlockType.CUSTOM, true)
        }

        // 2. Check phishing/malware
        if (safeBrowsingEnabled && DEFAULT_PHISHING_DOMAINS.any { hostMatchesRule(domain, it) }) {
            incrementStat(context, KEY_STAT_PHISHING)
            addAuditLog(cleanUrl, domain, BlockType.PHISHING, true)
            return Pair(BlockType.PHISHING, true)
        }

        // 3. Check adware
        if (adBlockerEnabled && DEFAULT_AD_DOMAINS.any { hostMatchesRule(domain, it) }) {
            incrementStat(context, KEY_STAT_ADWARE)
            addAuditLog(cleanUrl, domain, BlockType.ADWARE, true)
            return Pair(BlockType.ADWARE, true)
        }

        // 4. Check trackers
        if (antiTrackingEnabled && DEFAULT_TRACKER_DOMAINS.any { hostMatchesRule(domain, it) }) {
            incrementStat(context, KEY_STAT_TRACKER)
            addAuditLog(cleanUrl, domain, BlockType.TRACKER, true)
            return Pair(BlockType.TRACKER, true)
        }

        // 5. Verify against Approved & Trusted Domain Whitelist
        if (!isApprovedTrustedSource(cleanUrl)) {
            incrementStat(context, KEY_STAT_PHISHING)
            addAuditLog(cleanUrl, domain, BlockType.UNVERIFIED_SOURCE, true)
            return Pair(BlockType.UNVERIFIED_SOURCE, true)
        }

        // Safe & Verified
        addAuditLog(cleanUrl, domain, BlockType.SAFE, false)
        return Pair(BlockType.SAFE, false)
    }

    // Extraction helper using strict URI parsing to avoid @ / ? / # / scheme spoofing
    fun extractDomain(url: String): String {
        val parsed = parseUrlStrict(url)
        if (parsed != null && parsed.host.isNotEmpty()) {
            return parsed.host
        }
        var host = url.trim().lowercase(Locale.US)
        val schemeEnd = host.indexOf("://")
        if (schemeEnd != -1) {
            host = host.substring(schemeEnd + 3)
        }
        val pathStart = host.indexOfAny(charArrayOf('/', '?', '#'))
        if (pathStart != -1) {
            host = host.substring(0, pathStart)
        }
        val atIndex = host.lastIndexOf('@')
        if (atIndex != -1) {
            host = host.substring(atIndex + 1)
        }
        val colonIndex = host.indexOf(':')
        if (colonIndex != -1) {
            host = host.substring(0, colonIndex)
        }
        return normalizeHost(host)
    }

    // Thread-safe audit log management
    private fun addAuditLog(url: String, domain: String, type: BlockType, isBlocked: Boolean) {
        val entry = AuditLogEntry(
            id = logIdCounter.incrementAndGet(),
            timestamp = System.currentTimeMillis(),
            url = url,
            domain = domain,
            blockType = type,
            isBlocked = isBlocked
        )
        _auditLogs.update { current ->
            (listOf(entry) + current).take(50)
        }
    }

    fun clearAuditLogs() {
        _auditLogs.value = emptyList()
    }
}
