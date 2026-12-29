package com.example.data

import android.app.Activity
import com.example.BuildConfig
import com.example.config.WhiteLabelConfig
import com.razorpay.Checkout
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit

enum class PaymentServerStatus {
    CHECKING,
    READY,
    OUTDATED_SERVER,
    KEYS_MISSING,
    OFFLINE,
}

data class CreatedRazorpayOrder(
    val razorpayOrderId: String,
    val amountPaise: Long,
    val currency: String,
    val keyId: String,
    val firestoreOrderId: String,
    val discountInr: Long,
    val finalAmountInr: Long,
)

data class VerifiedUnlockResult(
    val orderId: String,
    val itemId: String,
    val itemType: String,
    val status: String,
    val alreadyUnlocked: Boolean = false,
)

/**
 * Client-side Razorpay Standard Checkout bridge.
 * - Never embeds RAZORPAY_KEY_SECRET in the Android APK.
 * - Ignores *_NOT_SET placeholders from .env.example so Firestore & default public backend URL work cleanly.
 * - Precedence: AI Studio Secrets (BuildConfig) -> Firestore payment_config/main -> WhiteLabelConfig public URL.
 * - Includes Render free-tier cold-start /health warm-up and single transient retry.
 */
class RazorpayPaymentService {

    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(35, TimeUnit.SECONDS)
        .readTimeout(55, TimeUnit.SECONDS)
        .writeTimeout(35, TimeUnit.SECONDS)
        .build()

    private val warmUpClient = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .build()

    private val jsonMedia = "application/json; charset=utf-8".toMediaType()

    private fun cleanValue(raw: String): String {
        val trimmed = raw.trim()
        return if (trimmed.isBlank() || trimmed.endsWith("_NOT_SET", ignoreCase = true)) "" else trimmed
    }

    fun resolveKeyId(paymentConfig: PaymentConfig): String {
        val buildKey = cleanValue(BuildConfig.RAZORPAY_KEY_ID)
        if (buildKey.startsWith("rzp_")) return buildKey
        val remoteKey = cleanValue(paymentConfig.razorpayKeyId)
        return if (remoteKey.startsWith("rzp_")) remoteKey else ""
    }

    fun resolveBackendUrl(paymentConfig: PaymentConfig): String {
        val buildUrl = cleanValue(BuildConfig.PAYMENT_BACKEND_URL).trimEnd('/')
        if (buildUrl.startsWith("https://")) return buildUrl
        val remoteUrl = cleanValue(paymentConfig.backendBaseUrl).trimEnd('/')
        if (remoteUrl.startsWith("https://")) return remoteUrl
        return WhiteLabelConfig.DEFAULT_PAYMENT_BACKEND_URL.trimEnd('/')
    }

    fun isConfigured(paymentConfig: PaymentConfig): Boolean {
        if (!paymentConfig.razorpayEnabled) return false
        val key = resolveKeyId(paymentConfig)
        val url = resolveBackendUrl(paymentConfig)
        return key.startsWith("rzp_") && url.startsWith("https://")
    }

    suspend fun checkServerHealth(backendBaseUrl: String): PaymentServerStatus = withContext(Dispatchers.IO) {
        runCatching {
            val cleanBase = backendBaseUrl.trimEnd('/')
            if (!cleanBase.startsWith("https://")) return@runCatching PaymentServerStatus.OFFLINE
            val request = Request.Builder()
                .url("$cleanBase/health")
                .get()
                .build()
            warmUpClient.newCall(request).execute().use { response ->
                val raw = response.body?.string().orEmpty()
                when {
                    response.code == 404 -> PaymentServerStatus.OUTDATED_SERVER
                    response.isSuccessful -> {
                        val json = runCatching { JSONObject(raw) }.getOrNull()
                        if (json != null && json.has("credentialsReady") && !json.optBoolean("credentialsReady", false)) {
                            PaymentServerStatus.KEYS_MISSING
                        } else {
                            PaymentServerStatus.READY
                        }
                    }
                    else -> PaymentServerStatus.OFFLINE
                }
            }
        }.getOrDefault(PaymentServerStatus.OFFLINE)
    }

    private suspend fun executeWithWarmupRetry(
        request: Request,
        onWakingServer: (() -> Unit)? = null,
    ): Response {
        var lastError: IOException? = null
        repeat(2) { attempt ->
            try {
                val response = httpClient.newCall(request).execute()
                if (attempt == 0 && (response.code == 502 || response.code == 503 || response.code == 504)) {
                    response.close()
                    onWakingServer?.invoke()
                    delay(1500L)
                    return@repeat
                }
                return response
            } catch (io: IOException) {
                lastError = io
                if (attempt == 0) {
                    onWakingServer?.invoke()
                    delay(1500L)
                }
            }
        }
        throw lastError ?: IOException("Payment server is temporarily unavailable.")
    }

    suspend fun createServerOrder(
        backendBaseUrl: String,
        firebaseIdToken: String,
        itemId: String,
        itemType: String,
        couponCode: String?,
        orderCode: String,
        onWakingServer: (() -> Unit)? = null,
    ): Result<CreatedRazorpayOrder> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanBase = backendBaseUrl.trimEnd('/')
            val bodyJson = JSONObject().apply {
                put("itemId", itemId)
                put("itemType", if (itemType == "NOTE") "NOTE" else "COURSE")
                put("couponCode", couponCode?.trim()?.uppercase().orEmpty())
                put("orderCode", orderCode)
            }
            val request = Request.Builder()
                .url("$cleanBase/razorpay/create-order")
                .addHeader("Authorization", "Bearer $firebaseIdToken")
                .post(bodyJson.toString().toRequestBody(jsonMedia))
                .build()

            executeWithWarmupRetry(request, onWakingServer).use { response ->
                val raw = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    val msg = runCatching { JSONObject(raw).optString("error") }.getOrNull()
                        ?.takeIf { it.isNotBlank() }
                        ?: if (response.code == 404) {
                            "Render server is running outdated code (missing /razorpay/create-order). Redeploy razorpay-backend-example."
                        } else {
                            "Could not start payment (${response.code})."
                        }
                    throw IllegalStateException(msg)
                }
                val obj = JSONObject(raw)
                val rzpOrderId = obj.getString("razorpayOrderId")
                CreatedRazorpayOrder(
                    razorpayOrderId = rzpOrderId,
                    amountPaise = obj.getLong("amountPaise"),
                    currency = obj.optString("currency", "INR"),
                    keyId = obj.optString("keyId"),
                    firestoreOrderId = obj.optString("firestoreOrderId"),
                    discountInr = obj.optLong("discountInr", 0L),
                    finalAmountInr = obj.optLong("finalAmountInr", obj.getLong("amountPaise") / 100L),
                )
            }
        }
    }

    suspend fun verifyAndUnlock(
        backendBaseUrl: String,
        firebaseIdToken: String,
        pending: PendingRazorpayPayment,
        onWakingServer: (() -> Unit)? = null,
    ): Result<VerifiedUnlockResult> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanBase = backendBaseUrl.trimEnd('/')
            val bodyJson = JSONObject().apply {
                put("orderCode", pending.orderCode)
                put("firestoreOrderId", pending.firestoreOrderId)
                put("razorpayOrderId", pending.razorpayOrderId)
                put("razorpayPaymentId", pending.razorpayPaymentId)
                put("razorpaySignature", pending.razorpaySignature)
                put("itemId", pending.itemId)
                put("itemType", pending.itemType)
            }
            val request = Request.Builder()
                .url("$cleanBase/razorpay/verify-and-unlock")
                .addHeader("Authorization", "Bearer $firebaseIdToken")
                .post(bodyJson.toString().toRequestBody(jsonMedia))
                .build()

            executeWithWarmupRetry(request, onWakingServer).use { response ->
                val raw = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    val msg = runCatching { JSONObject(raw).optString("error") }.getOrNull()
                        ?.takeIf { it.isNotBlank() }
                        ?: "Payment verification failed (${response.code})."
                    throw IllegalStateException(msg)
                }
                val obj = JSONObject(raw)
                VerifiedUnlockResult(
                    orderId = obj.optString("orderId", pending.firestoreOrderId),
                    itemId = obj.optString("itemId", pending.itemId),
                    itemType = obj.optString("itemType", pending.itemType),
                    status = obj.optString("status", "APPROVED"),
                    alreadyUnlocked = obj.optBoolean("alreadyUnlocked", false),
                )
            }
        }
    }

    fun openStandardCheckout(
        activity: Activity,
        keyId: String,
        razorpayOrderId: String,
        amountPaise: Long,
        currency: String,
        merchantName: String,
        title: String,
        description: String,
        studentName: String,
        studentEmail: String,
        studentPhone: String,
    ) {
        val checkout = Checkout()
        checkout.setKeyID(keyId)
        val options = JSONObject().apply {
            put("name", merchantName.ifBlank { "DevSam Academy" })
            put("description", description.ifBlank { title }.take(120))
            put("order_id", razorpayOrderId)
            put("currency", currency.ifBlank { "INR" })
            put("amount", amountPaise)
            put("theme", JSONObject().put("color", "#4F46E5"))
            put(
                "prefill",
                JSONObject().apply {
                    if (studentName.isNotBlank()) put("name", studentName)
                    if (studentEmail.isNotBlank()) put("email", studentEmail)
                    if (studentPhone.isNotBlank()) put("contact", studentPhone)
                },
            )
            put(
                "retry",
                JSONObject().apply {
                    put("enabled", true)
                    put("max_count", 2)
                },
            )
            put(
                "method",
                JSONObject().apply {
                    put("upi", true)
                    put("card", true)
                    put("netbanking", true)
                    put("wallet", true)
                },
            )
            put(
                "config",
                JSONObject().put(
                    "display",
                    JSONObject().put(
                        "preferences",
                        JSONObject().put("show_default_blocks", true),
                    ),
                ),
            )
        }
        checkout.open(activity, options)
    }
}
