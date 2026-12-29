package com.example.data

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.example.R
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import com.google.firebase.auth.userProfileChangeRequest
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

/**
 * Payload returned on successful Google / Gmail authentication (auto login or auto sign-up).
 */
data class GoogleSignInPayload(
    val uid: String,
    val displayName: String,
    val email: String,
    val photoUrl: String?,
    val isNewAccount: Boolean,
)

tailrec fun Context?.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

private fun deriveBestDisplayName(
    credentialName: String?,
    firebaseUser: FirebaseUser,
    email: String,
): String {
    val fromCred = credentialName?.trim()?.takeIf { it.isNotBlank() }
    if (fromCred != null) return fromCred.take(80)

    val fromFirebase = firebaseUser.displayName?.trim()?.takeIf { it.isNotBlank() }
    if (fromFirebase != null) return fromFirebase.take(80)

    // Derive a clean readable name from email prefix (e.g. "mahadev.tanti191@gmail.com" -> "Mahadev Tanti")
    val prefix = email.substringBefore("@")
        .replace(Regex("[._\\-]+"), " ")
        .replace(Regex("\\d+$"), "")
        .trim()
    val formatted = prefix.split(" ")
        .filter { it.isNotBlank() }
        .joinToString(" ") { word ->
            word.lowercase().replaceFirstChar { it.titlecase() }
        }
    return formatted.ifBlank { "Student" }.take(80)
}

private suspend fun finishFirebaseGoogleSignIn(
    token: String,
    credDisplayName: String?,
    credEmail: String?,
    credPhotoUrl: String?,
): GoogleSignInPayload {
    val authResult = Firebase.auth.signInWithCredential(
        GoogleAuthProvider.getCredential(token, null)
    ).await()
    val user = authResult.user
        ?: throw IllegalStateException("Firebase sign-in did not return a user.")

    val resolvedEmail = (credEmail?.takeIf { it.isNotBlank() }
        ?: user.email?.takeIf { it.isNotBlank() }
        ?: "student@devsamacademy.in").take(120)

    val resolvedName = deriveBestDisplayName(credDisplayName, user, resolvedEmail)

    // Automatically save displayName on Firebase Auth profile if missing (new Google accounts)
    if (user.displayName.isNullOrBlank() && resolvedName.isNotBlank()) {
        runCatching {
            val profileUpdate = userProfileChangeRequest {
                displayName = resolvedName
            }
            user.updateProfile(profileUpdate).await()
        }
    }

    val isNewUser = authResult.additionalUserInfo?.isNewUser ?: false
    return GoogleSignInPayload(
        uid = user.uid,
        displayName = resolvedName,
        email = resolvedEmail,
        photoUrl = credPhotoUrl ?: user.photoUrl?.toString(),
        isNewAccount = isNewUser,
    )
}

fun attemptAutoSignIn(
    context: Context,
    credentialManager: CredentialManager,
    onAuthSuccess: () -> Unit,
    onUnauthenticated: () -> Unit,
    scope: CoroutineScope,
) {
    if (Firebase.auth.currentUser != null) {
        onAuthSuccess()
        return
    }
    val activity = context.findActivity() ?: run {
        onUnauthenticated()
        return
    }
    val clientId = try {
        context.getString(R.string.default_web_client_id)
    } catch (_: Exception) {
        onUnauthenticated()
        return
    }
    val googleIdOption = GetGoogleIdOption.Builder()
        .setFilterByAuthorizedAccounts(true)
        .setServerClientId(clientId)
        .setAutoSelectEnabled(true)
        .build()
    val request = GetCredentialRequest.Builder()
        .addCredentialOption(googleIdOption)
        .build()

    scope.launch {
        try {
            val cred = credentialManager.getCredential(activity, request).credential
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val googleCred = GoogleIdTokenCredential.createFrom(cred.data)
                finishFirebaseGoogleSignIn(
                    token = googleCred.idToken,
                    credDisplayName = googleCred.displayName,
                    credEmail = googleCred.id,
                    credPhotoUrl = googleCred.profilePictureUri?.toString(),
                )
                onAuthSuccess()
            } else {
                onUnauthenticated()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            onUnauthenticated()
        }
    }
}

/**
 * Interactive 1-tap Google / Gmail Sign-In using Jetpack Credential Manager.
 * Always executes inside a caller-supplied lifecycle-safe scope (pass root Activity/App scope
 * so AuthStateListener recomposition never cancels sign-in mid-flight).
 * Automatically falls back from GetSignInWithGoogleOption to GetGoogleIdOption (one option per request)
 * if Play Services returns NoCredentialException, and automatically signs up new users with their real Gmail name.
 */
fun onGoogleSignInClicked(
    context: Context,
    credentialManager: CredentialManager,
    onAuthSuccess: (GoogleSignInPayload) -> Unit,
    onAuthError: (String) -> Unit,
    scope: CoroutineScope,
    onAuthCancelled: () -> Unit = {},
) {
    val activity = context.findActivity() ?: run {
        onAuthError("Unable to launch Google Sign-In without an Activity context.")
        return
    }
    val clientId = try {
        context.getString(R.string.default_web_client_id)
    } catch (_: Exception) {
        onAuthError("Google Sign-In configuration missing: default_web_client_id not found.")
        return
    }

    scope.launch {
        try {
            val credential = try {
                // Primary: full Google Sign-In bottom sheet (single option per request for API 36+ responsiveness)
                val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
                val primaryRequest = GetCredentialRequest.Builder()
                    .addCredentialOption(signInOption)
                    .build()
                credentialManager.getCredential(activity, primaryRequest).credential
            } catch (noCred: NoCredentialException) {
                Log.w("Auth", "Primary Google Sign-In returned NoCredentialException, trying GoogleIdOption fallback: ${noCred.message}")
                val fallbackOption = GetGoogleIdOption.Builder()
                    .setFilterByAuthorizedAccounts(false)
                    .setServerClientId(clientId)
                    .setAutoSelectEnabled(false)
                    .build()
                val fallbackRequest = GetCredentialRequest.Builder()
                    .addCredentialOption(fallbackOption)
                    .build()
                credentialManager.getCredential(activity, fallbackRequest).credential
            }

            if (credential is CustomCredential && credential.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val googleCred = GoogleIdTokenCredential.createFrom(credential.data)
                val payload = withContext(NonCancellable) {
                    finishFirebaseGoogleSignIn(
                        token = googleCred.idToken,
                        credDisplayName = googleCred.displayName,
                        credEmail = googleCred.id,
                        credPhotoUrl = googleCred.profilePictureUri?.toString(),
                    )
                }
                onAuthSuccess(payload)
            } else {
                Log.e("Auth", "Unexpected credential type: ${credential::class.java.name} / ${credential.type}")
                onAuthError("Selected account did not return a Google ID token. Please try another Gmail account.")
            }
        } catch (e: GetCredentialCancellationException) {
            Log.w("Auth", "Google Sign-In flow cancelled or dismissed: ${e.message}", e)
            onAuthCancelled()
        } catch (e: CancellationException) {
            throw e
        } catch (e: NoCredentialException) {
            Log.w("Auth", "No Google account available on device: ${e.message}")
            onAuthError("No Google / Gmail account found on this device. Add a Gmail account in Settings and try again.")
        } catch (e: GetCredentialException) {
            Log.e("Auth", "Credential Manager error (${e.type}): ${e.errorMessage}", e)
            onAuthError(
                e.errorMessage?.toString()?.takeIf { it.isNotBlank() }
                    ?: "Google Sign-In could not complete (${e.type}). Please try again."
            )
        } catch (e: FirebaseAuthException) {
            Log.e("Auth", "Firebase Auth signInWithCredential failed (${e.errorCode}): ${e.message}", e)
            onAuthError("Firebase login failed (${e.errorCode}): ${e.localizedMessage ?: "Please try again."}")
        } catch (e: Exception) {
            Log.e("Auth", "Google Sign-In failed", e)
            onAuthError(e.localizedMessage ?: "Google Sign-In failed. Please try again.")
        }
    }
}

fun signOutUser(
    credentialManager: CredentialManager,
    scope: CoroutineScope,
    onSignOutComplete: () -> Unit = {},
) {
    scope.launch {
        withContext(NonCancellable) {
            try {
                credentialManager.clearCredentialState(ClearCredentialStateRequest())
            } catch (e: Exception) {
                Log.w("Auth", "Failed to clear credential state: ${e.message}")
            } finally {
                Firebase.auth.signOut()
                onSignOutComplete()
            }
        }
    }
}
