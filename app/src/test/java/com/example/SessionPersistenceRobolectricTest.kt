package com.example

import android.content.Context
import android.util.Base64
import androidx.test.core.app.ApplicationProvider
import com.example.auth.SecureSessionStore
import com.example.auth.SessionCipher
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SessionPersistenceRobolectricTest {

    private lateinit var context: Context
    private lateinit var testCipher: SessionCipher
    private var currentTimeMs: Long = 1_700_000_000_000L

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        context.getSharedPreferences("nexora_secure_session_prefs", Context.MODE_PRIVATE)
            .edit()
            .clear()
            .commit()

        val keyGen = KeyGenerator.getInstance("AES").apply { init(256) }
        val secretKey: SecretKey = keyGen.generateKey()
        testCipher = object : SessionCipher {
            override fun encrypt(plainText: String): String {
                val cipher = Cipher.getInstance("AES/GCM/NoPadding")
                cipher.init(Cipher.ENCRYPT_MODE, secretKey)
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
                val ivSize = combined[0].toInt() and 0xFF
                val iv = combined.copyOfRange(1, 1 + ivSize)
                val encrypted = combined.copyOfRange(1 + ivSize, combined.size)
                val cipher = Cipher.getInstance("AES/GCM/NoPadding")
                cipher.init(Cipher.DECRYPT_MODE, secretKey, GCMParameterSpec(128, iv))
                return String(cipher.doFinal(encrypted), Charsets.UTF_8)
            }
        }
        currentTimeMs = 1_700_000_000_000L
    }

    private fun newStore(): SecureSessionStore = SecureSessionStore(
        context = context,
        cipher = testCipher,
        clock = { currentTimeMs },
    )

    @Test
    fun session_persists_across_reopen_and_allows_auto_restore() {
        val initialStore = newStore()
        initialStore.recordAuthenticatedSession("user_nexora_42", currentTimeMs)

        // Simule la fermeture puis la réouverture (ex. fermeture/réouverture de Chrome)
        currentTimeMs += 6L * 60L * 60L * 1000L
        val reopenedStore = newStore()
        val restored = reopenedStore.readSession()

        assertNotNull(restored)
        assertEquals("user_nexora_42", restored?.userId)
        assertFalse(restored?.explicitSignOut ?: true)
        assertFalse(reopenedStore.isSessionExpired())
        assertTrue(reopenedStore.shouldAttemptAutoRestore())
    }

    @Test
    fun voluntary_sign_out_persists_and_blocks_silent_relogin() {
        val store = newStore()
        store.recordAuthenticatedSession("user_nexora_42", currentTimeMs)
        store.markExplicitSignOut(currentTimeMs + 1000L)

        // Simule la réouverture après une déconnexion volontaire depuis le profil
        currentTimeMs += 60_000L
        val reopenedStore = newStore()
        val snapshot = reopenedStore.readSession()

        assertNotNull(snapshot)
        assertTrue(snapshot?.explicitSignOut == true)
        assertFalse(reopenedStore.isSessionExpired())
        assertFalse(reopenedStore.shouldAttemptAutoRestore())

        // Une nouvelle connexion manuelle réactive la persistance
        reopenedStore.recordAuthenticatedSession("user_nexora_42", currentTimeMs)
        assertFalse(reopenedStore.readSession()?.explicitSignOut ?: true)
        assertTrue(reopenedStore.shouldAttemptAutoRestore())
    }

    @Test
    fun session_expires_after_inactivity_or_max_lifetime() {
        val store = newStore()
        val t0 = currentTimeMs
        store.recordAuthenticatedSession("user_nexora_42", t0)

        // 15 jours sans validation (> 14 jours d'inactivité max)
        currentTimeMs = t0 + 15L * 24L * 60L * 60L * 1000L
        val inactiveStore = newStore()
        assertTrue(inactiveStore.isSessionExpired())
        assertFalse(inactiveStore.shouldAttemptAutoRestore())

        inactiveStore.clearForExpiration()
        assertNull(inactiveStore.readSession())
        assertFalse(inactiveStore.isSessionExpired())
        assertTrue(inactiveStore.shouldAttemptAutoRestore())

        // Nouvelle session validée régulièrement mais dépassant 30 jours au total
        val t1 = currentTimeMs
        inactiveStore.recordAuthenticatedSession("user_nexora_42", t1)
        inactiveStore.touchSessionValidation("user_nexora_42", t1 + 10L * 24L * 60L * 60L * 1000L)
        inactiveStore.touchSessionValidation("user_nexora_42", t1 + 20L * 24L * 60L * 60L * 1000L)
        currentTimeMs = t1 + 31L * 24L * 60L * 60L * 1000L

        val agedStore = newStore()
        assertTrue(agedStore.isSessionExpired())
        assertFalse(agedStore.shouldAttemptAutoRestore())
    }

    @Test
    fun validation_preserves_issued_at_and_recovers_from_corrupted_blob() {
        val store = newStore()
        val t0 = currentTimeMs
        store.recordAuthenticatedSession("user_nexora_42", t0)

        currentTimeMs = t0 + 2L * 60L * 60L * 1000L
        store.recordAuthenticatedSession("user_nexora_42", currentTimeMs)
        val snapshot = store.readSession()
        assertEquals(t0, snapshot?.issuedAtMs)
        assertEquals(currentTimeMs, snapshot?.lastValidatedAtMs)

        // Simule un blob chiffré corrompu : réinitialisation propre sans crash
        context.getSharedPreferences("nexora_secure_session_prefs", Context.MODE_PRIVATE)
            .edit()
            .putString("encrypted_session_v1", "not-valid-cipher-payload")
            .commit()

        assertNull(newStore().readSession())
        assertTrue(newStore().shouldAttemptAutoRestore())
    }

    @Test
    fun async_session_helpers_persist_and_expire_off_main_thread() = kotlinx.coroutines.test.runTest {
        val store = newStore()
        store.recordAuthenticatedSessionAsync("user_async_7", currentTimeMs)

        val snapshot = store.readSessionAsync()
        assertNotNull(snapshot)
        assertEquals("user_async_7", snapshot?.userId)
        assertTrue(store.shouldAttemptAutoRestoreAsync(currentTimeMs + 1000L))
        assertFalse(store.isSessionExpiredAsync(currentTimeMs + 1000L))

        store.markExplicitSignOutAsync(currentTimeMs + 2000L)
        assertFalse(store.shouldAttemptAutoRestoreAsync(currentTimeMs + 3000L))
    }
}
