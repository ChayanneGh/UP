package com.up.android.data.remote

import com.up.android.data.session.SessionManager
import okhttp3.Interceptor
import okhttp3.Request
import okhttp3.Response

/**
 * Adjunta el encabezado Authorization: Bearer <token> a las solicitudes protegidas.
 * Omite el encabezado cuando no hay token o cuando se llama al endpoint público de login.
 */
class BearerInterceptor(
    private val sessionManager: SessionManager
) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val originalRequest = chain.request()
        val token = sessionManager.token

        val requestBuilder = originalRequest.newBuilder()
        if (!token.isNullOrBlank() && !isLoginRequest(originalRequest)) {
            requestBuilder.header("Authorization", "Bearer $token")
        }

        return chain.proceed(requestBuilder.build())
    }

    private fun isLoginRequest(request: Request): Boolean =
        request.url().encodedPath().endsWith("/api/Usuario/login", ignoreCase = true)
}
