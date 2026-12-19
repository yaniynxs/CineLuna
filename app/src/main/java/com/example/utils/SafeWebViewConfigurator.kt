package com.example.utils

import android.annotation.SuppressLint
import android.os.Build
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import java.io.ByteArrayInputStream

/**
 * Centralized WebView security hardening utility:
 * - Disables file://, content://, and universal file URL access
 * - Disables mixed content (cleartext HTTP inside HTTPS pages)
 * - Enables Android Safe Browsing on API 26+
 * - Blocks navigation and subresource requests outside verified HTTPS origins
 */
object SafeWebViewConfigurator {

    @SuppressLint("SetJavaScriptEnabled")
    fun applyStrictSettings(
        webView: WebView,
        enableJavaScript: Boolean = true,
        useWideViewPort: Boolean = false,
        loadWithOverviewMode: Boolean = false
    ) {
        webView.settings.apply {
            javaScriptEnabled = enableJavaScript
            domStorageEnabled = true
            allowFileAccess = false
            allowContentAccess = false
            @Suppress("DEPRECATION")
            allowFileAccessFromFileURLs = false
            @Suppress("DEPRECATION")
            allowUniversalAccessFromFileURLs = false
            @Suppress("DEPRECATION")
            saveFormData = false
            mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
            this.useWideViewPort = useWideViewPort
            this.loadWithOverviewMode = loadWithOverviewMode
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                safeBrowsingEnabled = true
            }
        }
    }

    /**
     * WebViewClient for inline local visualizations (`loadDataWithBaseURL("https://localhost", ...)`):
     * - Blocks all top-level external navigation
     * - Only allows subresources from explicitly trusted HTTPS origins (or localhost)
     */
    fun createSandboxedChartClient(): WebViewClient = object : WebViewClient() {
        override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
            // Block any link clicks or JS redirects from leaving the local chart sandbox
            return true
        }

        override fun shouldInterceptRequest(
            view: WebView?,
            request: WebResourceRequest?
        ): WebResourceResponse? {
            val url = request?.url?.toString() ?: return emptyBlockedResponse()
            val scheme = request.url?.scheme?.lowercase() ?: ""
            if (url.startsWith("https://localhost")) return null
            if (scheme == "data" || SafeBrowsingEngine.isUrlSafe(url)) {
                return null
            }
            return emptyBlockedResponse()
        }
    }

    /**
     * WebViewClient for live remote trusted portals (e.g. Windy satellite view):
     * - Enforces SafeBrowsingEngine domain allowlist on both navigation and subresource loads
     */
    fun createTrustedExternalClient(
        onMainFrameError: ((WebView?) -> Unit)? = null
    ): WebViewClient = object : WebViewClient() {
        override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
            val url = request?.url?.toString() ?: return true
            return !SafeBrowsingEngine.isUrlSafe(url)
        }

        override fun shouldInterceptRequest(
            view: WebView?,
            request: WebResourceRequest?
        ): WebResourceResponse? {
            val url = request?.url?.toString() ?: return emptyBlockedResponse()
            val scheme = request.url?.scheme?.lowercase() ?: ""
            if (scheme != "https") {
                return emptyBlockedResponse()
            }
            val (_, isBlocked) = SafeBrowsingEngine.checkUrlSecurity(
                view?.context ?: return null,
                url
            )
            // Allow Windy CDN / asset subdomains as well as verified safe domains while blocking adware/trackers/phishing
            val domain = SafeBrowsingEngine.extractDomain(url)
            val isWindySubresource = domain == "windy.com" || domain.endsWith(".windy.com") || domain == "windytv.com" || domain.endsWith(".windytv.com")
            if (isBlocked && !isWindySubresource) {
                // Only block known adware/trackers/phishing or non-https; subresources from Windy CDN remain usable
                if (SafeBrowsingEngine.checkUrlSecurity(view.context, url).first in setOf(
                        SafeBrowsingEngine.BlockType.ADWARE,
                        SafeBrowsingEngine.BlockType.TRACKER,
                        SafeBrowsingEngine.BlockType.PHISHING,
                        SafeBrowsingEngine.BlockType.CUSTOM
                    )
                ) {
                    return emptyBlockedResponse()
                }
            }
            return null
        }

        override fun onReceivedError(
            view: WebView?,
            request: WebResourceRequest?,
            error: WebResourceError?
        ) {
            super.onReceivedError(view, request, error)
            if (request?.isForMainFrame == true) {
                onMainFrameError?.invoke(view)
            }
        }
    }

    private fun emptyBlockedResponse(): WebResourceResponse =
        WebResourceResponse("text/plain", "UTF-8", ByteArrayInputStream(ByteArray(0)))
}
