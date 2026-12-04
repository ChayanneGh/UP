package com.up.android.data.repository

import com.up.android.data.model.EstacionamientoDto
import com.up.android.data.model.NiveleDto
import com.up.android.data.model.ReservacioneDto
import com.up.android.data.model.VehiculoDto
import com.up.android.data.remote.ApiResult
import com.up.android.data.remote.ParkingApi
import com.up.android.data.remote.RetrofitClient
import kotlinx.coroutines.CancellationException
import retrofit2.Response
import java.io.IOException
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

class ParkingRepository(
    private val api: ParkingApi = RetrofitClient.api
) {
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
            notFoundMessage = "No se pudo crear la reserva: estacionamiento o usuario no disponible"
        ) {
            api.crearReserva(reserva)
        }

    suspend fun actualizarReserva(id: Int, reserva: ReservacioneDto): ApiResult<Unit> =
        safeUnitApiCall(notFoundMessage = "No se pudo actualizar: la reserva #$id no existe") {
            api.actualizarReserva(id, reserva)
        }

    suspend fun cancelarReserva(id: Int): ApiResult<Unit> =
        safeUnitApiCall(notFoundMessage = "No se pudo cancelar: la reserva #$id ya no existe") {
            api.cancelarReserva(id)
        }

    private suspend fun <T> safeApiCall(
        notFoundMessage: String,
        call: suspend () -> Response<T>
    ): ApiResult<T> = executeCall(notFoundMessage, call) { response ->
        response.body()
    }

    private suspend fun safeUnitApiCall(
        notFoundMessage: String,
        call: suspend () -> Response<Unit>
    ): ApiResult<Unit> = executeCall(notFoundMessage, call) { Unit }

    private suspend fun <T, R> executeCall(
        notFoundMessage: String,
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
                    ApiResult.Error("Respuesta vacía del servidor", response.code())
                }
            } else {
                val message = when (response.code()) {
                    404 -> notFoundMessage
                    else -> "Error del servidor (HTTP ${response.code()})"
                }
                ApiResult.Error(message, response.code())
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: SocketTimeoutException) {
            ApiResult.Error("Tiempo de espera agotado al conectar con el servidor")
        } catch (_: UnknownHostException) {
            ApiResult.Error("Sin conexión o servidor no alcanzable")
        } catch (_: ConnectException) {
            ApiResult.Error("No se pudo establecer conexión con el servidor")
        } catch (e: IOException) {
            ApiResult.Error("Error de red: ${e.localizedMessage ?: "conexión interrumpida"}")
        } catch (e: Exception) {
            ApiResult.Error("Error inesperado: ${e.localizedMessage ?: "desconocido"}")
        }
    }
}
