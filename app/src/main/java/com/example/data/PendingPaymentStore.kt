package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONObject

private val Context.pendingPaymentDataStore by preferencesDataStore(name = "pending_payment_recovery")

/**
 * Local crash/network-drop recovery record for captured Razorpay payments awaiting
 * server-side HMAC verification & atomic Firestore unlock.
 */
data class PendingRazorpayPayment(
    val orderCode: String,
    val firestoreOrderId: String,
    val razorpayOrderId: String,
    val razorpayPaymentId: String,
    val razorpaySignature: String,
    val itemId: String,
    val itemType: String,
    val itemTitle: String,
    val mrpInr: Long,
    val salePriceInr: Long,
    val discountInr: Long,
    val finalAmountInr: Long,
    val couponCode: String?,
)

class PendingPaymentStore(private val context: Context) {

    private val pendingJsonKey = stringPreferencesKey("pending_razorpay_json")

    val pendingPayment: Flow<PendingRazorpayPayment?> = context.pendingPaymentDataStore.data.map { prefs ->
        val raw = prefs[pendingJsonKey].orEmpty()
        if (raw.isBlank()) null else parseJson(raw)
    }

    suspend fun save(payment: PendingRazorpayPayment) {
        val json = JSONObject().apply {
            put("orderCode", payment.orderCode)
            put("firestoreOrderId", payment.firestoreOrderId)
            put("razorpayOrderId", payment.razorpayOrderId)
            put("razorpayPaymentId", payment.razorpayPaymentId)
            put("razorpaySignature", payment.razorpaySignature)
            put("itemId", payment.itemId)
            put("itemType", payment.itemType)
            put("itemTitle", payment.itemTitle)
            put("mrpInr", payment.mrpInr)
            put("salePriceInr", payment.salePriceInr)
            put("discountInr", payment.discountInr)
            put("finalAmountInr", payment.finalAmountInr)
            put("couponCode", payment.couponCode.orEmpty())
        }.toString()
        context.pendingPaymentDataStore.edit { it[pendingJsonKey] = json }
    }

    suspend fun clear() {
        context.pendingPaymentDataStore.edit { it.remove(pendingJsonKey) }
    }

    private fun parseJson(raw: String): PendingRazorpayPayment? = runCatching {
        val obj = JSONObject(raw)
        val paymentId = obj.optString("razorpayPaymentId")
        val itemId = obj.optString("itemId")
        if (paymentId.isBlank() || itemId.isBlank()) return@runCatching null
        PendingRazorpayPayment(
            orderCode = obj.optString("orderCode"),
            firestoreOrderId = obj.optString("firestoreOrderId"),
            razorpayOrderId = obj.optString("razorpayOrderId"),
            razorpayPaymentId = paymentId,
            razorpaySignature = obj.optString("razorpaySignature"),
            itemId = itemId,
            itemType = obj.optString("itemType").ifBlank { "COURSE" },
            itemTitle = obj.optString("itemTitle"),
            mrpInr = obj.optLong("mrpInr", 0L),
            salePriceInr = obj.optLong("salePriceInr", 0L),
            discountInr = obj.optLong("discountInr", 0L),
            finalAmountInr = obj.optLong("finalAmountInr", 0L),
            couponCode = obj.optString("couponCode").takeIf { it.isNotBlank() },
        )
    }.getOrNull()
}
