package com.example.auth

import android.app.Activity
import android.content.Context
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import com.example.R
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.Firebase
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

private const val TAG = "Auth"
private const val TOKEN_REFRESH_MARGIN_MS = 5 * 60 * 1000L

sealed interface SessionValidationResult {
    data object Valid : SessionValidationResult
    data class Expired(val reason: String) : SessionValidationResult
}

suspend fun validateFirebaseSession(
    user: FirebaseUser,
    sessionStore: SecureSessionStore,
    nowMs: Long = System.currentTimeMillis(),
): SessionValidationResult {
    if (sessionStore.isSessionExpiredAsync(nowMs)) {
        return SessionValidationResult.Expired("Votre session a expiré. Veuillez vous reconnecter.")
    }

    return try {
        val currentToken = user.getIdToken(false).await()
        val expMs = currentToken.expirationTimestamp * 1000L
        if (expMs <= nowMs + TOKEN_REFRESH_MARGIN_MS) {
            user.getIdToken(true).await()
        }
        sessionStore.recordAuthenticatedSessionAsync(user.uid, nowMs)
        SessionValidationResult.Valid
    } catch (e: CancellationException) {
        throw e
    } catch (e: FirebaseAuthInvalidUserException) {
        Log.w(TAG, "Firebase user invalid or disabled: ${e.errorCode}", e)
        SessionValidationResult.Expired("Votre session a expiré ou votre compte n'est plus actif. Veuillez vous reconnecter.")
    } catch (e: FirebaseAuthInvalidCredentialsException) {
        Log.w(TAG, "Firebase session credentials expired: ${e.errorCode}", e)
        SessionValidationResult.Expired("Votre session a expiré. Veuillez vous reconnecter.")
    } catch (e: FirebaseNetworkException) {
        // Offline or slow connection: keep the local persisted session intact.
        Log.w(TAG, "Network unavailable while validating session; preserving local session", e)
        sessionStore.touchSessionValidationAsync(user.uid, nowMs)
        SessionValidationResult.Valid
    } catch (e: Exception) {
        Log.w(TAG, "Transient error checking session; preserving local session", e)
        SessionValidationResult.Valid
    }
}

fun attemptAutoSignIn(
    context: Context,
    credentialManager: CredentialManager,
    sessionStore: SecureSessionStore,
    onAuthSuccess: () -> Unit,
    onUnauthenticated: () -> Unit,
    onSessionExpired: (String) -> Unit = {},
    scope: CoroutineScope,
) {
    val existingUser = Firebase.auth.currentUser
    if (existingUser != null) {
        scope.launch {
            when (val result = validateFirebaseSession(existingUser, sessionStore)) {
                is SessionValidationResult.Valid -> onAuthSuccess()
                is SessionValidationResult.Expired -> {
                    expireSession(credentialManager, sessionStore)
                    onSessionExpired(result.reason)
                }
            }
        }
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
    val targetContext = (context as? Activity) ?: context

    scope.launch {
        if (!sessionStore.shouldAttemptAutoRestoreAsync()) {
            if (sessionStore.isSessionExpiredAsync()) {
                sessionStore.clearForExpirationAsync()
                onSessionExpired("Votre session a expiré. Veuillez vous reconnecter.")
            } else {
                onUnauthenticated()
            }
            return@launch
        }

        try {
            val cred = credentialManager.getCredential(targetContext, request).credential
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                val authResult = Firebase.auth.signInWithCredential(
                    GoogleAuthProvider.getCredential(token, null)
                ).await()
                authResult.user?.uid?.let { uid ->
                    sessionStore.recordAuthenticatedSessionAsync(uid)
                }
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

fun onGoogleSignInClicked(
    context: Context,
    credentialManager: CredentialManager,
    sessionStore: SecureSessionStore,
    onAuthSuccess: () -> Unit,
    onAuthError: (String) -> Unit,
    scope: CoroutineScope,
    onAuthCancelled: () -> Unit = {},
) {
    val clientId = try {
        context.getString(R.string.default_web_client_id)
    } catch (_: Exception) {
        onAuthError("Configuration Google Sign-In manquante (default_web_client_id introuvable).")
        return
    }
    val activity = context as? Activity
    if (activity == null) {
        onAuthError("Contexte d'activité introuvable pour l'authentification.")
        return
    }

    val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
    val request = GetCredentialRequest.Builder()
        .addCredentialOption(signInOption)
        .build()

    scope.launch {
        try {
            val cred = credentialManager.getCredential(activity, request).credential
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                val authResult = Firebase.auth.signInWithCredential(
                    GoogleAuthProvider.getCredential(token, null)
                ).await()
                authResult.user?.uid?.let { uid ->
                    sessionStore.recordAuthenticatedSessionAsync(uid)
                }
                onAuthSuccess()
            } else {
                onAuthError("Type d'identifiant inattendu.")
            }
        } catch (e: GetCredentialCancellationException) {
            Log.w(TAG, "Google Sign-In flow cancelled or dismissed: ${e.message}", e)
            onAuthCancelled()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Google Sign-In failed", e)
            onAuthError(e.localizedMessage ?: "Échec de la connexion Google.")
        }
    }
}

fun signOut(
    credentialManager: CredentialManager,
    sessionStore: SecureSessionStore,
    scope: CoroutineScope,
    onSignOutComplete: () -> Unit = {},
) {
    scope.launch {
        withContext(NonCancellable) {
            sessionStore.markExplicitSignOutAsync()
            try {
                credentialManager.clearCredentialState(ClearCredentialStateRequest())
            } catch (e: Exception) {
                Log.w(TAG, "Failed to clear credential state: ${e.message}")
            } finally {
                Firebase.auth.signOut()
                onSignOutComplete()
            }
        }
    }
}

suspend fun expireSession(
    credentialManager: CredentialManager,
    sessionStore: SecureSessionStore,
) {
    withContext(NonCancellable) {
        sessionStore.clearForExpirationAsync()
        try {
            credentialManager.clearCredentialState(ClearCredentialStateRequest())
        } catch (e: Exception) {
            Log.w(TAG, "Failed to clear credential state on expiration: ${e.message}")
        } finally {
            Firebase.auth.signOut()
        }
    }
}
