package com.example.data

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import com.google.firebase.Firebase
import com.google.firebase.FirebaseException
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.PhoneAuthCredential
import com.google.firebase.auth.PhoneAuthOptions
import com.google.firebase.auth.PhoneAuthProvider
import com.google.firebase.auth.auth
import java.util.concurrent.TimeUnit

sealed interface PhoneOtpState {
    data object Idle : PhoneOtpState
    data object Sending : PhoneOtpState
    data class CodeSent(
        val verificationId: String,
        val phoneE164: String,
        val isAutoVerified: Boolean = false,
    ) : PhoneOtpState
    data object Verifying : PhoneOtpState
    data class Verified(val phoneE164: String, val firebaseUid: String?) : PhoneOtpState
    data class Error(
        val message: String,
        val requiresConsoleSetup: Boolean = false,
    ) : PhoneOtpState
}

/**
 * Production Firebase Phone Authentication OTP controller.
 * Uses Firebase Auth's real-time SMS delivery (`PhoneAuthProvider.verifyPhoneNumber`)
 * with ForceResendingToken support and instant auto-retrieval when available.
 */
class RealPhoneOtpManager {
    private var lastVerificationId: String? = null
    private var resendToken: PhoneAuthProvider.ForceResendingToken? = null
    private var lastPhoneE164: String? = null

    fun hasActiveSession(): Boolean = !lastVerificationId.isNullOrBlank()

    fun clearSession() {
        lastVerificationId = null
        resendToken = null
        lastPhoneE164 = null
    }

    fun sendOtp(
        context: Context,
        phoneE164: String,
        isResend: Boolean = false,
        onState: (PhoneOtpState) -> Unit,
    ) {
        val activity = context.findActivity()
        if (activity == null) {
            onState(PhoneOtpState.Error("Unable to start SMS verification on this screen."))
            return
        }
        val cleanPhone = phoneE164.trim()
        if (!cleanPhone.startsWith("+") || cleanPhone.filter { it.isDigit() }.length < 10) {
            onState(PhoneOtpState.Error("Please enter a valid mobile number with country code."))
            return
        }

        onState(PhoneOtpState.Sending)
        lastPhoneE164 = cleanPhone

        val callbacks = object : PhoneAuthProvider.OnVerificationStateChangedCallbacks() {
            override fun onVerificationCompleted(credential: PhoneAuthCredential) {
                onState(PhoneOtpState.Verifying)
                Firebase.auth.signInWithCredential(credential)
                    .addOnSuccessListener { result ->
                        onState(PhoneOtpState.Verified(cleanPhone, result.user?.uid))
                    }
                    .addOnFailureListener { err ->
                        onState(PhoneOtpState.Error(mapFirebaseError(err)))
                    }
            }

            override fun onVerificationFailed(e: FirebaseException) {
                val code = (e as? FirebaseAuthException)?.errorCode.orEmpty()
                val msg = e.message.orEmpty()
                val needsSetup = code.contains("OPERATION_NOT_ALLOWED", true) ||
                    code.contains("APP_NOT_AUTHORIZED", true) ||
                    code.contains("MISSING_CLIENT_IDENTIFIER", true) ||
                    msg.contains("BILLING_NOT_ENABLED", true) ||
                    msg.contains("operation-not-allowed", true) ||
                    msg.contains("SMS unable to be sent", true)

                val friendly = when {
                    needsSetup ->
                        "SMS OTP isn't active on Firebase Console yet. Enable Phone Sign-In (and Blaze SMS billing) in Firebase Console, or sign in instantly with Google / Gmail below."
                    code == "ERROR_INVALID_PHONE_NUMBER" ->
                        "Invalid mobile number. Please check your 10-digit +91 number."
                    code == "ERROR_TOO_MANY_REQUESTS" || code == "ERROR_QUOTA_EXCEEDED" ->
                        "Too many OTP requests right now. Please wait a minute or use Google / Gmail Sign-In."
                    else -> mapFirebaseError(e)
                }
                onState(PhoneOtpState.Error(friendly, requiresConsoleSetup = needsSetup))
            }

            override fun onCodeSent(
                verificationId: String,
                token: PhoneAuthProvider.ForceResendingToken,
            ) {
                lastVerificationId = verificationId
                resendToken = token
                onState(PhoneOtpState.CodeSent(verificationId, cleanPhone))
            }
        }

        val builder = PhoneAuthOptions.newBuilder(Firebase.auth)
            .setPhoneNumber(phoneE164)
            .setTimeout(60L, TimeUnit.SECONDS)
            .setActivity(activity)
            .setCallbacks(callbacks)

        if (isResend && resendToken != null) {
            builder.setForceResendingToken(resendToken!!)
        }

        try {
            PhoneAuthProvider.verifyPhoneNumber(builder.build())
        } catch (e: Exception) {
            onState(PhoneOtpState.Error(mapFirebaseError(e), requiresConsoleSetup = true))
        }
    }

    fun verifyCode(
        code: String,
        onState: (PhoneOtpState) -> Unit,
    ) {
        val verificationId = lastVerificationId
        val phone = lastPhoneE164.orEmpty()
        if (verificationId.isNullOrBlank()) {
            onState(PhoneOtpState.Error("No active SMS OTP session. Please tap Resend OTP or verify via Google Sign-In.", requiresConsoleSetup = true))
            return
        }
        if (code.length != 6) {
            onState(PhoneOtpState.Error("Enter the 6-digit OTP received via SMS."))
            return
        }
        onState(PhoneOtpState.Verifying)
        val credential = PhoneAuthProvider.getCredential(verificationId, code)
        Firebase.auth.signInWithCredential(credential)
            .addOnSuccessListener { result ->
                onState(PhoneOtpState.Verified(phone, result.user?.uid))
            }
            .addOnFailureListener { err ->
                val msg = mapFirebaseError(err)
                onState(PhoneOtpState.Error(msg))
            }
    }

    private fun mapFirebaseError(err: Throwable): String {
        val code = (err as? FirebaseAuthException)?.errorCode.orEmpty()
        return when (code) {
            "ERROR_INVALID_VERIFICATION_CODE" -> "Incorrect OTP. Please double-check the 6-digit SMS code."
            "ERROR_SESSION_EXPIRED" -> "OTP expired. Please tap Resend OTP."
            "ERROR_INVALID_PHONE_NUMBER" -> "Please enter a valid mobile number with country code."
            else -> err.localizedMessage ?: "OTP verification failed. Please try again."
        }
    }
}
