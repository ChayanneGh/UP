package com.up.android.data.repository

import com.up.android.data.model.EstacionamientoDto
import com.up.android.data.model.NiveleDto
import com.up.android.data.model.ReservacioneDto
import com.up.android.data.model.VehiculoDto
import com.up.android.data.remote.ApiResult
import com.up.android.data.remote.ParkingApi
import kotlinx.coroutines.runBlocking
import okhttp3.MediaType
import okhttp3.ResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.Response
import java.io.IOException
import java.net.SocketTimeoutException

class ParkingRepositoryTest {

    @Test
    fun `obtenerEstacionamientos devuelve Success cuando la API responde 200`() = runBlocking {
        val expected = listOf(
            EstacionamientoDto(estacionamientoId = 1, nivelId = 2, estado = true),
            EstacionamientoDto(estacionamientoId = 2, nivelId = 2, estado = false)
        )
        val repository = ParkingRepository(FakeParkingApi(estacionamientosResponse = Response.success(expected)))

        val result = repository.obtenerEstacionamientos()

        assertTrue(result is ApiResult.Success)
        assertEquals(expected, (result as ApiResult.Success).data)
    }

    @Test
    fun `crearReserva devuelve Error con codigo 404 cuando el API no puede crearla`() = runBlocking {
        val repository = ParkingRepository(
            FakeParkingApi(crearReservaResponse = errorResponse(404))
        )

        val result = repository.crearReserva(ReservacioneDto(0, 1, 3))

        assertTrue(result is ApiResult.Error)
        val error = result as ApiResult.Error
        assertEquals(404, error.code)
        assertTrue(error.message.contains("No se pudo crear la reserva"))
    }

    @Test
    fun `cancelarReserva devuelve Success cuando la API responde 200 con Unit`() = runBlocking {
        val repository = ParkingRepository(
            FakeParkingApi(cancelarReservaResponse = Response.success(Unit))
        )

        val result = repository.cancelarReserva(10)

        assertTrue(result is ApiResult.Success)
    }

    @Test
    fun `actualizarReserva devuelve Error 404 cuando la reserva no existe`() = runBlocking {
        val repository = ParkingRepository(
            FakeParkingApi(actualizarReservaResponse = errorResponse(404))
        )

        val result = repository.actualizarReserva(99, ReservacioneDto(99, 2, 3))

        assertTrue(result is ApiResult.Error)
        assertEquals(404, (result as ApiResult.Error).code)
    }

    @Test
    fun `obtenerReservas captura timeout sin lanzar excepcion`() = runBlocking {
        val repository = ParkingRepository(
            FakeParkingApi(throwOnReservas = SocketTimeoutException("timeout"))
        )

        val result = repository.obtenerReservas()

        assertTrue(result is ApiResult.Error)
        assertTrue((result as ApiResult.Error).message.contains("Tiempo de espera"))
    }

    @Test
    fun `obtenerNiveles captura IOException sin lanzar excepcion`() = runBlocking {
        val repository = ParkingRepository(
            FakeParkingApi(throwOnNiveles = IOException("network down"))
        )

        val result = repository.obtenerNiveles()

        assertTrue(result is ApiResult.Error)
        assertTrue((result as ApiResult.Error).message.contains("Error de red"))
    }

    private fun <T> errorResponse(code: Int): Response<T> =
        Response.error(code, ResponseBody.create(MediaType.parse("application/json"), ""))

    private class FakeParkingApi(
        private val estacionamientosResponse: Response<List<EstacionamientoDto>> = Response.success(emptyList()),
        private val crearReservaResponse: Response<ReservacioneDto> = Response.success(ReservacioneDto(1, 1, 3)),
        private val actualizarReservaResponse: Response<Unit> = Response.success(Unit),
        private val cancelarReservaResponse: Response<Unit> = Response.success(Unit),
        private val throwOnReservas: Throwable? = null,
        private val throwOnNiveles: Throwable? = null
    ) : ParkingApi {
        override suspend fun obtenerEstacionamientos() = estacionamientosResponse
        override suspend fun obtenerEstacionamiento(id: Int) = Response.success(EstacionamientoDto(id, 1, true))
        override suspend fun obtenerNiveles(): Response<List<NiveleDto>> {
            throwOnNiveles?.let { throw it }
            return Response.success(emptyList())
        }
        override suspend fun obtenerNivel(id: Int) = Response.success(NiveleDto(id, 10, "Nivel $id"))
        override suspend fun obtenerVehiculos() = Response.success(emptyList<VehiculoDto>())
        override suspend fun obtenerVehiculo(id: Int) = Response.success(VehiculoDto(id, 3, "ABC123", 1))
        override suspend fun crearReserva(reserva: ReservacioneDto) = crearReservaResponse
        override suspend fun obtenerReservas(): Response<List<ReservacioneDto>> {
            throwOnReservas?.let { throw it }
            return Response.success(emptyList())
        }
        override suspend fun obtenerReserva(id: Int) = Response.success(ReservacioneDto(id, 1, 3))
        override suspend fun actualizarReserva(id: Int, reserva: ReservacioneDto) = actualizarReservaResponse
        override suspend fun cancelarReserva(id: Int) = cancelarReservaResponse
    }
}
