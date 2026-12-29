package com.example.data

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.util.Base64
import android.util.Log
import com.example.config.AuthConfig
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.concurrent.TimeUnit

data class PkcePair(
    val codeVerifier: String,
    val codeChallenge: String,
)

data class TruecallerVerifiedUser(
    val uid: String,
    val phoneE164: String,
    val displayName: String,
    val email: String?,
)

object PhoneHintAndTruecaller {
    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(12, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .writeTimeout(12, TimeUnit.SECONDS)
            .build()
    }

    /**
     * Strips '+91', leading country code '91' (when 12 digits), or leading '0' (when 11 digits)
     * and returns a clean 10-digit Indian mobile number if valid, otherwise null.
     */
    fun normalizeIndianTenDigits(raw: String): String? {
        val digits = raw.filter { it.isDigit() }
        val normalized = when {
            digits.length == 12 && digits.startsWith("91") -> digits.removePrefix("91")
            digits.length == 11 && digits.startsWith("0") -> digits.removePrefix("0")
            digits.length == 10 -> digits
            else -> return null
        }
        return if (normalized.length == 10 && normalized.first() in '6'..'9') {
            normalized
        } else {
            null
        }
    }

    /**
     * Checks whether Truecaller (`com.truecaller`) is installed on the Android device.
     * Requires `<queries><package android:name="com.truecaller" /></queries>` in AndroidManifest.
     */
    fun isTruecallerInstalled(context: Context): Boolean {
        return try {
            val pm = context.packageManager
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getPackageInfo(
                    AuthConfig.TRUECALLER_PACKAGE_ID,
                    PackageManager.PackageInfoFlags.of(0),
                )
            } else {
                @Suppress("DEPRECATION")
                pm.getPackageInfo(AuthConfig.TRUECALLER_PACKAGE_ID, 0)
            }
            true
        } catch (_: PackageManager.NameNotFoundException) {
            false
        } catch (e: Exception) {
            Log.w("Truecaller", "Package check failed: ${e.message}")
            false
        }
    }

    /**
     * Opens Truecaller directly in Google Play Store, falling back to HTTPS if Play Store app is unavailable.
     */
    fun openTruecallerInPlayStore(context: Context) {
        val marketIntent = Intent(Intent.ACTION_VIEW, Uri.parse(AuthConfig.TRUECALLER_MARKET_URI)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(marketIntent)
        } catch (_: ActivityNotFoundException) {
            val webIntent = Intent(Intent.ACTION_VIEW, Uri.parse(AuthConfig.TRUECALLER_PLAY_STORE_URL)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            runCatching { context.startActivity(webIntent) }
        }
    }

    /**
     * Generates a cryptographically strong RFC 7636 PKCE verifier + SHA-256 Base64URL challenge.
     */
    fun generatePkcePair(): PkcePair {
        val bytes = ByteArray(48)
        SecureRandom().nextBytes(bytes)
        val verifier = Base64.encodeToString(
            bytes,
            Base64.URL_SAFE or Base64.NO_PADDING or Base64.NO_WRAP,
        )
        val digest = MessageDigest.getInstance("SHA-256").digest(verifier.toByteArray(Charsets.US_ASCII))
        val challenge = Base64.encodeToString(
            digest,
            Base64.URL_SAFE or Base64.NO_PADDING or Base64.NO_WRAP,
        )
        return PkcePair(codeVerifier = verifier, codeChallenge = challenge)
    }

    /**
     * Exchanges a real Truecaller OAuth `authorizationCode` + PKCE `codeVerifier`
     * with the serverless backend (`/api/truecaller-verify`) and signs into Firebase Auth
     * via `signInWithCustomToken`.
     */
    suspend fun exchangeAndSignInWithTruecaller(
        authorizationCode: String,
        codeVerifier: String,
    ): Result<TruecallerVerifiedUser> = withContext(Dispatchers.IO) {
        val endpoint = AuthConfig.truecallerVerifyApiUrl
        if (endpoint.isBlank() || !endpoint.startsWith("https://")) {
            return@withContext Result.failure(
                IllegalStateException(
                    "Truecaller backend URL is not configured yet. Please sign in with Google / Gmail or SMS OTP."
                )
            )
        }

        try {
            val json = JSONObject().apply {
                put("authorizationCode", authorizationCode)
                put("codeVerifier", codeVerifier)
            }
            val body = json.toString().toRequestBody("application/json; charset=utf-8".toMediaType())
            val request = Request.Builder()
                .url(endpoint)
                .post(body)
                .build()

            httpClient.newCall(request).execute().use { response ->
                val rawBody = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    val serverMsg = runCatching { JSONObject(rawBody).optString("error") }.getOrNull()
                    return@withContext Result.failure(
                        IllegalStateException(
                            serverMsg?.takeIf { it.isNotBlank() }
                                ?: "Truecaller verification failed (HTTP ${response.code})."
                        )
                    )
                }

                val obj = JSONObject(rawBody)
                val customToken = obj.optString("customToken")
                if (customToken.isBlank()) {
                    return@withContext Result.failure(
                        IllegalStateException("Verification server did not return a Firebase token.")
                    )
                }
                val profile = obj.optJSONObject("profile")
                val authResult = Firebase.auth.signInWithCustomToken(customToken).await()
                val uid = authResult.user?.uid
                    ?: return@withContext Result.failure(
                        IllegalStateException("Firebase sign-in returned an empty user.")
                    )

                Result.success(
                    TruecallerVerifiedUser(
                        uid = uid,
                        phoneE164 = profile?.optString("phoneE164").orEmpty(),
                        displayName = profile?.optString("displayName").orEmpty(),
                        email = profile?.optString("email")?.takeIf { it.isNotBlank() },
                    )
                )
            }
        } catch (e: Exception) {
            Log.e("Truecaller", "Token exchange failed", e)
            Result.failure(e)
        }
    }
}
