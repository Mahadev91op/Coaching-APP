package com.example.config

import com.example.BuildConfig

/**
 * White-label authentication feature flags and external provider endpoints for DevSam Academy.
 * Swap client IDs and endpoint URLs via BuildConfig/.env (AI Studio Secrets panel) without editing UI.
 */
object AuthConfig {
    const val ENABLE_GOOGLE_GMAIL_AUTH = true
    const val ALLOW_TRUECALLER_FALLBACK_TO_GMAIL = true
    const val REQUIRE_TRUECALLER_AUTH = false
    const val REQUIRE_PHONE_AFTER_GOOGLE = false

    const val TRUECALLER_PACKAGE_ID = "com.truecaller"
    const val TRUECALLER_MARKET_URI = "market://details?id=com.truecaller"
    const val TRUECALLER_PLAY_STORE_URL =
        "https://play.google.com/store/apps/details?id=com.truecaller"

    /**
     * Set in AI Studio Secrets / .env when Truecaller Developer Portal client is registered.
     * Example: https://your-domain.vercel.app/api/truecaller-verify
     */
    val truecallerClientId: String
        get() = try {
            BuildConfig::class.java.getField("TRUECALLER_CLIENT_ID").get(null) as? String ?: ""
        } catch (_: Exception) {
            ""
        }

    val truecallerVerifyApiUrl: String
        get() = try {
            BuildConfig::class.java.getField("TRUECALLER_VERIFY_API_URL").get(null) as? String ?: ""
        } catch (_: Exception) {
            ""
        }

    val isTruecallerBackendConfigured: Boolean
        get() = truecallerClientId.isNotBlank() && truecallerVerifyApiUrl.startsWith("https://")
}
