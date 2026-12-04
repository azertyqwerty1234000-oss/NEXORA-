package com.example.auth

import android.content.Context
import android.content.SharedPreferences
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

@Serializable
data class SessionSnapshot(
    val userId: String = "",
    val issuedAtMs: Long = 0L,
    val lastValidatedAtMs: Long = 0L,
    val explicitSignOut: Boolean = false,
)

interface SessionCipher {
    fun encrypt(plainText: String): String
    fun decrypt(cipherText: String): String
}

class AndroidKeystoreSessionCipher(
    private val keyAlias: String = DEFAULT_KEY_ALIAS,
) : SessionCipher {

    @Volatile
    private var cachedKey: SecretKey? = null
    private val keyLock = Any()

    override fun encrypt(plainText: String): String {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
        val iv = cipher.iv
        val encrypted = cipher.doFinal(plainText.toByteArray(Charsets.UTF_8))
        val combined = ByteArray(1 + iv.size + encrypted.size)
        combined[0] = iv.size.toByte()
        System.arraycopy(iv, 0, combined, 1, iv.size)
        System.arraycopy(encrypted, 0, combined, 1 + iv.size, encrypted.size)
        return Base64.encodeToString(combined, Base64.NO_WRAP)
    }

    override fun decrypt(cipherText: String): String {
        val combined = Base64.decode(cipherText, Base64.NO_WRAP)
        require(combined.size > 2) { "Payload chiffré invalide" }
        val ivSize = combined[0].toInt() and 0xFF
        require(ivSize in 12..16 && combined.size > 1 + ivSize) { "IV invalide" }
        val iv = combined.copyOfRange(1, 1 + ivSize)
        val encrypted = combined.copyOfRange(1 + ivSize, combined.size)
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), GCMParameterSpec(GCM_TAG_LENGTH_BITS, iv))
        val plain = cipher.doFinal(encrypted)
        return String(plain, Charsets.UTF_8)
    }

    private fun getOrCreateKey(): SecretKey {
        cachedKey?.let { return it }
        return synchronized(keyLock) {
            cachedKey?.let { return it }
            val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
            val existingKey = (keyStore.getEntry(keyAlias, null) as? KeyStore.SecretKeyEntry)?.secretKey
            val resolved = existingKey ?: run {
                val keyGenerator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
                val spec = KeyGenParameterSpec.Builder(
                    keyAlias,
                    KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
                )
                    .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                    .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                    .setKeySize(256)
                    .build()
                keyGenerator.init(spec)
                keyGenerator.generateKey()
            }
            cachedKey = resolved
            resolved
        }
    }

    private companion object {
        const val ANDROID_KEYSTORE = "AndroidKeyStore"
        const val DEFAULT_KEY_ALIAS = "nexora_auth_session_key_v1"
        const val TRANSFORMATION = "AES/GCM/NoPadding"
        const val GCM_TAG_LENGTH_BITS = 128
    }
}

class SecureSessionStore(
    context: Context,
    private val cipher: SessionCipher = AndroidKeystoreSessionCipher(),
    private val clock: () -> Long = { System.currentTimeMillis() },
    val maxSessionDurationMs: Long = DEFAULT_MAX_SESSION_DURATION_MS,
    val maxInactivityDurationMs: Long = DEFAULT_MAX_INACTIVITY_DURATION_MS,
) {
    private val appContext = context.applicationContext
    private val prefs: SharedPreferences by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }
    private val json = Json { ignoreUnknownKeys = true }

    fun readSession(): SessionSnapshot? {
        val raw = prefs.getString(KEY_SESSION_BLOB, null) ?: return null
        return try {
            val decrypted = cipher.decrypt(raw)
            json.decodeFromString<SessionSnapshot>(decrypted)
        } catch (e: Exception) {
            Log.w(TAG, "Impossible de déchiffrer la session locale, réinitialisation sécurisée", e)
            prefs.edit().remove(KEY_SESSION_BLOB).apply()
            null
        }
    }

    suspend fun readSessionAsync(): SessionSnapshot? = withContext(Dispatchers.IO) {
        readSession()
    }

    fun recordAuthenticatedSession(userId: String, nowMs: Long = clock()) {
        if (userId.isBlank()) return
        val current = readSession()
        val issuedAt = if (
            current != null &&
            !current.explicitSignOut &&
            current.userId == userId &&
            !isSnapshotExpired(current, nowMs) &&
            current.issuedAtMs > 0L
        ) {
            current.issuedAtMs
        } else {
            nowMs
        }

        val updated = SessionSnapshot(
            userId = userId,
            issuedAtMs = issuedAt,
            lastValidatedAtMs = nowMs,
            explicitSignOut = false,
        )
        writeSession(updated)
    }

    suspend fun recordAuthenticatedSessionAsync(userId: String, nowMs: Long = clock()) =
        withContext(Dispatchers.IO) {
            recordAuthenticatedSession(userId, nowMs)
        }

    fun touchSessionValidation(userId: String, nowMs: Long = clock()) {
        val current = readSession()
        if (current == null || current.userId != userId || current.explicitSignOut) {
            recordAuthenticatedSession(userId, nowMs)
            return
        }
        writeSession(current.copy(lastValidatedAtMs = nowMs))
    }

    suspend fun touchSessionValidationAsync(userId: String, nowMs: Long = clock()) =
        withContext(Dispatchers.IO) {
            touchSessionValidation(userId, nowMs)
        }

    fun markExplicitSignOut(nowMs: Long = clock()) {
        writeSession(
            SessionSnapshot(
                userId = "",
                issuedAtMs = 0L,
                lastValidatedAtMs = nowMs,
                explicitSignOut = true,
            )
        )
    }

    suspend fun markExplicitSignOutAsync(nowMs: Long = clock()) = withContext(Dispatchers.IO) {
        markExplicitSignOut(nowMs)
    }

    fun clearForExpiration() {
        prefs.edit().remove(KEY_SESSION_BLOB).apply()
    }

    suspend fun clearForExpirationAsync() = withContext(Dispatchers.IO) {
        clearForExpiration()
    }

    fun isSessionExpired(nowMs: Long = clock()): Boolean {
        val snapshot = readSession() ?: return false
        if (snapshot.explicitSignOut || snapshot.userId.isBlank()) return false
        return isSnapshotExpired(snapshot, nowMs)
    }

    suspend fun isSessionExpiredAsync(nowMs: Long = clock()): Boolean = withContext(Dispatchers.IO) {
        isSessionExpired(nowMs)
    }

    fun shouldAttemptAutoRestore(nowMs: Long = clock()): Boolean {
        val snapshot = readSession() ?: return true
        if (snapshot.explicitSignOut) return false
        if (snapshot.userId.isNotBlank() && isSnapshotExpired(snapshot, nowMs)) return false
        return true
    }

    suspend fun shouldAttemptAutoRestoreAsync(nowMs: Long = clock()): Boolean =
        withContext(Dispatchers.IO) {
            shouldAttemptAutoRestore(nowMs)
        }

    private fun isSnapshotExpired(snapshot: SessionSnapshot, nowMs: Long): Boolean {
        if (snapshot.issuedAtMs <= 0L || snapshot.lastValidatedAtMs <= 0L) return true
        val totalAge = nowMs - snapshot.issuedAtMs
        val inactivity = nowMs - snapshot.lastValidatedAtMs
        return totalAge > maxSessionDurationMs || inactivity > maxInactivityDurationMs
    }

    private fun writeSession(snapshot: SessionSnapshot) {
        try {
            val encoded = json.encodeToString(snapshot)
            val encrypted = cipher.encrypt(encoded)
            prefs.edit().putString(KEY_SESSION_BLOB, encrypted).apply()
        } catch (e: Exception) {
            Log.e(TAG, "Erreur d'écriture sécurisée de la session", e)
        }
    }

    companion object {
        private const val TAG = "SecureSessionStore"
        private const val PREFS_NAME = "nexora_secure_session_prefs"
        private const val KEY_SESSION_BLOB = "encrypted_session_v1"
        const val DEFAULT_MAX_SESSION_DURATION_MS = 30L * 24L * 60L * 60L * 1000L // 30 jours
        const val DEFAULT_MAX_INACTIVITY_DURATION_MS = 14L * 24L * 60L * 60L * 1000L // 14 jours
    }
}
