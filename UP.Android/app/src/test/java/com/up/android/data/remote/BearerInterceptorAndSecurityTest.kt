package com.up.android.data.remote

import com.google.gson.Gson
import com.up.android.BuildConfig
import com.up.android.data.model.EstacionamientoDto
import com.up.android.data.model.LoginRequest
import com.up.android.data.model.LoginResponse
import com.up.android.data.model.NiveleDto
import com.up.android.data.model.ReservacioneDto
import com.up.android.data.model.UserSession
import com.up.android.data.model.VehiculoDto
import com.up.android.data.session.InMemorySessionStorage
import com.up.android.data.session.SessionManager
import okhttp3.MediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.RequestBody
import okhttp3.Response
import okhttp3.ResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BearerInterceptorAndSecurityTest {

    @Test
    fun `interceptor agrega encabezado Bearer cuando hay token en sesion`() {
        val sessionManager = SessionManager(InMemorySessionStorage()).apply {
            saveSession(UserSession(1, "Admin", 1, "Administrador", "jwt.abc.123"))
        }
        var capturedAuthHeader: String? = null
        val client = buildTestClient(sessionManager) { request ->
            capturedAuthHeader = request.header("Authorization")
        }

        val response = client.newCall(
            Request.Builder()
                .url("https://example.com/api/Reservacione")
                .get()
                .build()
        ).execute()

        assertEquals(200, response.code())
        assertEquals("Bearer jwt.abc.123", capturedAuthHeader)
    }

    @Test
    fun `solicitud de login no falla cuando aun no hay token y no envia Authorization`() {
        val sessionManager = SessionManager(InMemorySessionStorage())
        var capturedAuthHeader: String? = "unexpected"
        val client = buildTestClient(sessionManager) { request ->
            capturedAuthHeader = request.header("Authorization")
        }

        val response = client.newCall(
            Request.Builder()
                .url("https://example.com/api/Usuario/login")
                .post(RequestBody.create(MediaType.parse("application/json"), "{}"))
                .build()
        ).execute()

        assertEquals(200, response.code())
        assertNull(capturedAuthHeader)
    }

    @Test
    fun `modelos de respuesta no contienen propiedad contrasena ni la serializan`() {
        val responseClasses = listOf(
            LoginResponse::class.java,
            UserSession::class.java,
            EstacionamientoDto::class.java,
            NiveleDto::class.java,
            ReservacioneDto::class.java,
            VehiculoDto::class.java
        )

        responseClasses.forEach { clazz ->
            val hasPasswordField = clazz.declaredFields.any {
                it.name.contains("contrasena", ignoreCase = true) ||
                    it.name.contains("password", ignoreCase = true)
            }
            assertFalse("El modelo ${clazz.simpleName} no debe contener contraseña", hasPasswordField)
        }

        val loginJson = Gson().toJson(LoginResponse(3, "Juan", 2, "Usuario", "tok.123"))
        assertFalse(loginJson.contains("contrasena", ignoreCase = true))
        assertFalse(loginJson.contains("password", ignoreCase = true))
    }

    @Test
    fun `toString de autenticacion y sesion redacta contrasena y token`() {
        val requestText = LoginRequest("user@up.edu", "SuperSecreta123").toString()
        val responseText = LoginResponse(3, "Juan", 2, "Usuario", "jwt.secreto.xyz").toString()
        val sessionText = UserSession(3, "Juan", 2, "Usuario", "jwt.secreto.xyz").toString()

        assertFalse(requestText.contains("SuperSecreta123"))
        assertFalse(responseText.contains("jwt.secreto.xyz"))
        assertFalse(sessionText.contains("jwt.secreto.xyz"))
    }

    @Test
    fun `url de produccion usa HTTPS y termina en diagonal`() {
        assertTrue(BuildConfig.PRODUCTION_BASE_URL.startsWith("https://"))
        assertTrue(BuildConfig.PRODUCTION_BASE_URL.endsWith("/"))
        assertTrue(BuildConfig.BASE_URL.startsWith("https://"))
        assertTrue(BuildConfig.BASE_URL.endsWith("/"))
    }

    private fun buildTestClient(
        sessionManager: SessionManager,
        onRequest: (Request) -> Unit
    ): OkHttpClient =
        OkHttpClient.Builder()
            .addInterceptor(BearerInterceptor(sessionManager))
            .addInterceptor { chain ->
                val req = chain.request()
                onRequest(req)
                Response.Builder()
                    .request(req)
                    .protocol(Protocol.HTTP_1_1)
                    .code(200)
                    .message("OK")
                    .body(ResponseBody.create(MediaType.parse("application/json"), "{}"))
                    .build()
            }
            .build()
}
