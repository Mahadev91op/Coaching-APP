package com.example.data

import android.app.Activity
import com.example.BuildConfig
import com.razorpay.Checkout
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.util.concurrent.TimeUnit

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
 * - Only uses public RAZORPAY_KEY_ID and PAYMENT_BACKEND_URL (configured in AI Studio Secrets or Firestore payment_config/main).
 * - Server verifies HMAC-SHA256 signature and atomically approves order + writes enrollment.
 */
class RazorpayPaymentService {

    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .writeTimeout(25, TimeUnit.SECONDS)
        .build()

    private val jsonMedia = "application/json; charset=utf-8".toMediaType()

    fun resolveKeyId(paymentConfig: PaymentConfig): String =
        BuildConfig.RAZORPAY_KEY_ID.trim().ifBlank { paymentConfig.razorpayKeyId.trim() }

    fun resolveBackendUrl(paymentConfig: PaymentConfig): String {
        val raw = BuildConfig.PAYMENT_BACKEND_URL.trim().ifBlank { paymentConfig.backendBaseUrl.trim() }
        return raw.trimEnd('/')
    }

    fun isConfigured(paymentConfig: PaymentConfig): Boolean {
        if (!paymentConfig.razorpayEnabled) return false
        val key = resolveKeyId(paymentConfig)
        val url = resolveBackendUrl(paymentConfig)
        return key.startsWith("rzp_") && url.startsWith("https://")
    }

    suspend fun createServerOrder(
        backendBaseUrl: String,
        firebaseIdToken: String,
        itemId: String,
        itemType: String,
        couponCode: String?,
        orderCode: String,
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

            httpClient.newCall(request).execute().use { response ->
                val raw = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    val msg = runCatching { JSONObject(raw).optString("error") }.getOrNull()
                        ?.takeIf { it.isNotBlank() }
                        ?: "Could not start payment (${response.code})."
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

            httpClient.newCall(request).execute().use { response ->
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
