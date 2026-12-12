package com.up.android.data.repository

import android.util.Log
import com.up.android.data.model.EstacionamientoDto
import com.up.android.data.model.LoginRequest
import com.up.android.data.model.LoginResponse
import com.up.android.data.model.NiveleDto
import com.up.android.data.model.ReservacioneDto
import com.up.android.data.model.VehiculoDto
import com.up.android.data.remote.ApiErrorType
import com.up.android.data.remote.ApiResult
import com.up.android.data.remote.ParkingApi
import com.up.android.data.remote.RetrofitClient
import com.up.android.data.session.SessionManager
import kotlinx.coroutines.CancellationException
import retrofit2.Response
import java.io.IOException
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

class ParkingRepository(
    private val api: ParkingApi = RetrofitClient.api,
    private val sessionManager: SessionManager = RetrofitClient.sessionManager,
    private val serverErrorLogger: (Int) -> Unit = ::defaultServerErrorLogger
) {

    suspend fun iniciarSesion(
        identifier: String,
        contrasena: String
    ): ApiResult<LoginResponse> {
        val trimmedIdentifier = identifier.trim()
        if (trimmedIdentifier.isEmpty() || contrasena.isEmpty()) {
            return ApiResult.Error(
                message = "Ingresa tu usuario/correo y contraseña.",
                errorType = ApiErrorType.Validation
            )
        }

        val result = executeCall(
            notFoundMessage = "Usuario o contraseña incorrectos.",
            unauthorizedMessage = "Usuario o contraseña incorrectos.",
            call = { api.iniciarSesion(LoginRequest(trimmedIdentifier, contrasena)) },
            transform = { response ->
                val body = response.body()
                if (body != null && body.token.isNotBlank()) body else null
            },
            emptyBodyMessage = "La respuesta de inicio de sesión no incluyó un token válido."
        )

        if (result is ApiResult.Success) {
            sessionManager.saveSession(result.data)
        }
        return result
    }

    fun cerrarSesion() {
        sessionManager.clearSession()
    }

    suspend fun obtenerEstacionamientos(): ApiResult<List<EstacionamientoDto>> =
        safeApiCall("No se encontraron estacionamientos") { api.obtenerEstacionamientos() }

    suspend fun obtenerEstacionamiento(id: Int): ApiResult<EstacionamientoDto> =
        safeApiCall("Estacionamiento #$id no encontrado") { api.obtenerEstacionamiento(id) }

    suspend fun obtenerNiveles(): ApiResult<List<NiveleDto>> =
        safeApiCall("No se encontraron niveles") { api.obtenerNiveles() }

    suspend fun obtenerNivel(id: Int): ApiResult<NiveleDto> =
        safeApiCall("Nivel #$id no encontrado") { api.obtenerNivel(id) }

    suspend fun obtenerVehiculos(): ApiResult<List<VehiculoDto>> =
        safeApiCall("No se encontraron vehículos") { api.obtenerVehiculos() }

    suspend fun obtenerVehiculo(id: Int): ApiResult<VehiculoDto> =
        safeApiCall("Vehículo #$id no encontrado") { api.obtenerVehiculo(id) }

    suspend fun obtenerReservas(): ApiResult<List<ReservacioneDto>> =
        safeApiCall("No se encontraron reservas") { api.obtenerReservas() }

    suspend fun obtenerReserva(id: Int): ApiResult<ReservacioneDto> =
        safeApiCall("La reserva #$id no existe") { api.obtenerReserva(id) }

    suspend fun crearReserva(reserva: ReservacioneDto): ApiResult<ReservacioneDto> =
        safeApiCall(
            notFoundMessage = "No se pudo crear la reserva: estacionamiento o usuario no disponible",
            conflictMessage = "Conflicto al crear la reserva: el espacio ya no está disponible o ya existe una reserva activa."
        ) {
            api.crearReserva(reserva)
        }

    suspend fun actualizarReserva(id: Int, reserva: ReservacioneDto): ApiResult<Unit> =
        safeUnitApiCall(
            notFoundMessage = "No se pudo actualizar: la reserva #$id no existe",
            conflictMessage = "Conflicto al actualizar la reserva: el espacio seleccionado ya fue ocupado."
        ) {
            api.actualizarReserva(id, reserva)
        }

    suspend fun cancelarReserva(id: Int): ApiResult<Unit> =
        safeUnitApiCall(
            notFoundMessage = "No se pudo cancelar: la reserva #$id ya no existe",
            conflictMessage = "Conflicto al cancelar la reserva: su estado ya cambió."
        ) {
            api.cancelarReserva(id)
        }

    private suspend fun <T> safeApiCall(
        notFoundMessage: String,
        conflictMessage: String = DEFAULT_CONFLICT_MESSAGE,
        call: suspend () -> Response<T>
    ): ApiResult<T> = executeCall(
        notFoundMessage = notFoundMessage,
        conflictMessage = conflictMessage,
        call = call
    ) { response ->
        response.body()
    }

    private suspend fun safeUnitApiCall(
        notFoundMessage: String,
        conflictMessage: String = DEFAULT_CONFLICT_MESSAGE,
        call: suspend () -> Response<Unit>
    ): ApiResult<Unit> = executeCall(
        notFoundMessage = notFoundMessage,
        conflictMessage = conflictMessage,
        call = call
    ) { Unit }

    private suspend fun <T, R> executeCall(
        notFoundMessage: String,
        unauthorizedMessage: String = DEFAULT_UNAUTHORIZED_MESSAGE,
        conflictMessage: String = DEFAULT_CONFLICT_MESSAGE,
        emptyBodyMessage: String = "Respuesta vacía del servidor",
        call: suspend () -> Response<T>,
        transform: (Response<T>) -> R?
    ): ApiResult<R> {
        return try {
            val response = call()
            if (response.isSuccessful) {
                val mapped = transform(response)
                if (mapped != null) {
                    ApiResult.Success(mapped)
                } else {
                    ApiResult.Error(
                        message = emptyBodyMessage,
                        code = response.code(),
                        errorType = ApiErrorType.Server
                    )
                }
            } else {
                mapHttpError(
                    code = response.code(),
                    notFoundMessage = notFoundMessage,
                    unauthorizedMessage = unauthorizedMessage,
                    conflictMessage = conflictMessage
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: SocketTimeoutException) {
            ApiResult.Error(
                message = "Tiempo de espera agotado al conectar con el servidor",
                errorType = ApiErrorType.Network
            )
        } catch (_: UnknownHostException) {
            ApiResult.Error(
                message = "Sin conexión o servidor no alcanzable",
                errorType = ApiErrorType.Network
            )
        } catch (_: ConnectException) {
            ApiResult.Error(
                message = "No se pudo establecer conexión con el servidor",
                errorType = ApiErrorType.Network
            )
        } catch (e: IOException) {
            ApiResult.Error(
                message = "Error de red: ${e.localizedMessage ?: "conexión interrumpida"}",
                errorType = ApiErrorType.Network
            )
        } catch (_: Exception) {
            ApiResult.Error(
                message = "Error inesperado al comunicarse con el servidor",
                errorType = ApiErrorType.Unknown
            )
        }
    }

    private fun mapHttpError(
        code: Int,
        notFoundMessage: String,
        unauthorizedMessage: String,
        conflictMessage: String
    ): ApiResult.Error {
        return when (code) {
            400 -> ApiResult.Error(
                message = "Solicitud inválida. Verifica los datos e intenta nuevamente.",
                code = code,
                errorType = ApiErrorType.Validation
            )
            401 -> {
                sessionManager.clearSession()
                ApiResult.Error(
                    message = unauthorizedMessage,
                    code = code,
                    errorType = ApiErrorType.Unauthorized
                )
            }
            403 -> ApiResult.Error(
                message = "No tiene permisos para realizar esta operación.",
                code = code,
                errorType = ApiErrorType.Forbidden
            )
            404 -> ApiResult.Error(
                message = notFoundMessage,
                code = code,
                errorType = ApiErrorType.NotFound
            )
            409 -> ApiResult.Error(
                message = conflictMessage,
                code = code,
                errorType = ApiErrorType.Conflict
            )
            in 500..599 -> {
                serverErrorLogger(code)
                ApiResult.Error(
                    message = "Error interno del servidor. Intenta más tarde.",
                    code = code,
                    errorType = ApiErrorType.Server
                )
            }
            else -> ApiResult.Error(
                message = "Error del servidor (HTTP $code)",
                code = code,
                errorType = ApiErrorType.Unknown
            )
        }
    }

    companion object {
        private const val DEFAULT_UNAUTHORIZED_MESSAGE =
            "Tu sesión expiró o no es válida. Inicia sesión nuevamente."
        private const val DEFAULT_CONFLICT_MESSAGE =
            "Conflicto de negocio. Actualiza los datos e intenta nuevamente."

        private fun defaultServerErrorLogger(code: Int) {
            try {
                Log.e("ParkingRepository", "Error del servidor HTTP $code")
            } catch (_: Throwable) {
                // Ignorado en pruebas unitarias JVM donde android.util.Log no está mockeado.
            }
        }
    }
}
