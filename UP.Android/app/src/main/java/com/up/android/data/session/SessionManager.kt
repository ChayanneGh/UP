package com.up.android.data.session

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import com.up.android.data.model.LoginResponse
import com.up.android.data.model.UserSession
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONObject
import java.nio.charset.StandardCharsets
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

interface SessionStorage {
    fun load(): UserSession?
    fun save(session: UserSession)
    fun clear()
}

class InMemorySessionStorage : SessionStorage {
    private var stored: UserSession? = null

    override fun load(): UserSession? = stored?.takeIf { it.token.isNotBlank() }

    override fun save(session: UserSession) {
        if (session.token.isBlank()) {
            stored = null
            return
        }
        stored = session
    }

    override fun clear() {
        stored = null
    }
}

/**
 * Persiste la sesión cifrada con AES-256-GCM usando una clave almacenada en AndroidKeyStore.
 * Nunca guarda contraseñas ni tokens en texto plano en SharedPreferences.
 */
class KeystoreSessionStorage(
    context: Context,
    private val prefsName: String = SECURE_PREFS_NAME,
    private val keyAlias: String = KEYSTORE_ALIAS
) : SessionStorage {

    private val prefs = context.applicationContext.getSharedPreferences(prefsName, Context.MODE_PRIVATE)

    override fun load(): UserSession? {
        val ivBase64 = prefs.getString(KEY_SESSION_IV, null) ?: return null
        val payloadBase64 = prefs.getString(KEY_SESSION_PAYLOAD, null) ?: return null

        return try {
            val iv = Base64.decode(ivBase64, Base64.NO_WRAP)
            val encrypted = Base64.decode(payloadBase64, Base64.NO_WRAP)
            val secretKey = getOrCreateSecretKey()

            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, secretKey, GCMParameterSpec(GCM_TAG_LENGTH_BITS, iv))
            val plainBytes = cipher.doFinal(encrypted)
            val json = JSONObject(String(plainBytes, StandardCharsets.UTF_8))

            val token = json.optString("token", "")
            val usuarioId = json.optInt("usuarioId", 0)
            if (token.isBlank() || usuarioId <= 0) {
                clear()
                null
            } else {
                UserSession(
                    usuarioId = usuarioId,
                    nombre = json.optString("nombre", ""),
                    rolId = if (json.isNull("rolId")) null else json.getInt("rolId"),
                    rol = json.optString("rol", ""),
                    token = token
                )
            }
        } catch (_: Exception) {
            clear()
            null
        }
    }

    override fun save(session: UserSession) {
        if (session.token.isBlank()) {
            clear()
            return
        }

        val json = JSONObject().apply {
            put("usuarioId", session.usuarioId)
            put("nombre", session.nombre)
            if (session.rolId != null) {
                put("rolId", session.rolId)
            } else {
                put("rolId", JSONObject.NULL)
            }
            put("rol", session.rol)
            put("token", session.token)
        }

        val secretKey = getOrCreateSecretKey()
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, secretKey)
        val encrypted = cipher.doFinal(json.toString().toByteArray(StandardCharsets.UTF_8))

        prefs.edit()
            .putString(KEY_SESSION_IV, Base64.encodeToString(cipher.iv, Base64.NO_WRAP))
            .putString(KEY_SESSION_PAYLOAD, Base64.encodeToString(encrypted, Base64.NO_WRAP))
            .apply()
    }

    override fun clear() {
        prefs.edit().clear().apply()
    }

    private fun getOrCreateSecretKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        val existingKey = (keyStore.getEntry(keyAlias, null) as? KeyStore.SecretKeyEntry)?.secretKey
        if (existingKey != null) {
            return existingKey
        }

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
        return keyGenerator.generateKey()
    }

    companion object {
        const val SECURE_PREFS_NAME = "up_secure_session_prefs"
        private const val KEYSTORE_ALIAS = "up_android_session_aes_key"
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
        private const val GCM_TAG_LENGTH_BITS = 128
        private const val KEY_SESSION_IV = "session_iv"
        private const val KEY_SESSION_PAYLOAD = "session_payload"
    }
}

/**
 * Administra la sesión JWT en memoria y la respalda con almacenamiento seguro.
 */
class SessionManager(
    private val storage: SessionStorage = InMemorySessionStorage()
) {
    private val lock = Any()
    private val _session = MutableStateFlow(storage.load()?.takeIf { it.token.isNotBlank() })
    val session: StateFlow<UserSession?> = _session.asStateFlow()

    val currentSession: UserSession?
        get() = _session.value?.takeIf { it.token.isNotBlank() }

    val token: String?
        get() = currentSession?.token

    val usuarioId: Int?
        get() = currentSession?.usuarioId

    val nombre: String?
        get() = currentSession?.nombre

    val rol: String?
        get() = currentSession?.rol

    val isAuthenticated: Boolean
        get() = currentSession != null

    val isAdmin: Boolean
        get() = currentSession?.isAdmin == true

    fun saveSession(loginResponse: LoginResponse) {
        saveSession(loginResponse.toUserSession())
    }

    fun saveSession(newSession: UserSession) {
        synchronized(lock) {
            if (newSession.token.isBlank()) {
                _session.value = null
                storage.clear()
                return
            }
            storage.save(newSession)
            _session.value = newSession
        }
    }

    fun clearSession() {
        synchronized(lock) {
            _session.value = null
            storage.clear()
        }
    }
}
