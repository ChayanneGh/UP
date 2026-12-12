package com.up.android.data.model

import com.google.gson.annotations.SerializedName

/**
 * Credenciales enviadas a POST /api/Usuario/login.
 */
data class LoginRequest(
    @SerializedName("identifier")
    val identifier: String,
    @SerializedName("contrasena")
    val contrasena: String
) {
    override fun toString(): String =
        "LoginRequest(identifier='$identifier', contrasena='[REDACTED]')"
}

/**
 * Respuesta de autenticación emitida por POST /api/Usuario/login.
 */
data class LoginResponse(
    @SerializedName("usuarioId")
    val usuarioId: Int,
    @SerializedName("nombre")
    val nombre: String,
    @SerializedName("rolId")
    val rolId: Int?,
    @SerializedName("rol")
    val rol: String,
    @SerializedName("token")
    val token: String
) {
    fun toUserSession(): UserSession = UserSession(
        usuarioId = usuarioId,
        nombre = nombre,
        rolId = rolId,
        rol = rol,
        token = token
    )

    override fun toString(): String =
        "LoginResponse(usuarioId=$usuarioId, nombre='$nombre', rolId=$rolId, rol='$rol', token='[REDACTED]')"
}

/**
 * Sesión activa del usuario autenticado en memoria.
 */
data class UserSession(
    val usuarioId: Int,
    val nombre: String,
    val rolId: Int?,
    val rol: String,
    val token: String
) {
    val isAdmin: Boolean
        get() = rol.equals(ADMIN_ROLE, ignoreCase = true)

    override fun toString(): String =
        "UserSession(usuarioId=$usuarioId, nombre='$nombre', rolId=$rolId, rol='$rol', token='[REDACTED]')"

    companion object {
        const val ADMIN_ROLE = "Administrador"
    }
}
