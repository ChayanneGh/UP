package com.up.android.ui.viewmodel

import com.up.android.data.model.EstacionamientoDto
import com.up.android.data.model.LoginRequest
import com.up.android.data.model.LoginResponse
import com.up.android.data.model.NiveleDto
import com.up.android.data.model.ReservacioneDto
import com.up.android.data.model.VehiculoDto
import com.up.android.data.remote.ParkingApi
import com.up.android.data.repository.ParkingRepository
import com.up.android.data.session.InMemorySessionStorage
import com.up.android.data.session.SessionManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.yield
import okhttp3.MediaType
import okhttp3.ResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.Response

class ParkingViewModelTest {

    @Test
    fun `iniciarSesion autentica, carga datos y cerrarSesion limpia sesion y estado`() = runBlocking {
        val scope = CoroutineScope(coroutineContext + SupervisorJob())
        try {
            val sessionManager = SessionManager(InMemorySessionStorage())
            val fakeApi = ViewModelFakeApi(
                estacionamientos = listOf(EstacionamientoDto(10, 1, true)),
                reservas = listOf(ReservacioneDto(50, 10, 4))
            )
            val repository = ParkingRepository(fakeApi, sessionManager)
            val viewModel = ParkingViewModel(repository, sessionManager, loadOnInit = false, customScope = scope)

            viewModel.iniciarSesion("usuario@up.edu", "qwer1234")
            drainCoroutines()

            val loggedInState = viewModel.uiState.value
            assertTrue(loggedInState.isAuthenticated)
            assertEquals("jwt.user.token", sessionManager.token)
            assertEquals(1, loggedInState.estacionamientos.size)
            assertEquals(1, loggedInState.reservas.size)

            viewModel.cerrarSesion()
            drainCoroutines()

            val loggedOutState = viewModel.uiState.value
            assertFalse(loggedOutState.isAuthenticated)
            assertNull(sessionManager.token)
            assertTrue(loggedOutState.estacionamientos.isEmpty())
            assertTrue(loggedOutState.reservas.isEmpty())
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun `401 en operacion protegida limpia sesion y regresa a estado no autenticado`() = runBlocking {
        val scope = CoroutineScope(coroutineContext + SupervisorJob())
        try {
            val sessionManager = SessionManager(InMemorySessionStorage())
            val fakeApi = ViewModelFakeApi()
            val repository = ParkingRepository(fakeApi, sessionManager)
            val viewModel = ParkingViewModel(repository, sessionManager, loadOnInit = false, customScope = scope)

            viewModel.iniciarSesion("usuario@up.edu", "qwer1234")
            drainCoroutines()
            assertTrue(viewModel.uiState.value.isAuthenticated)

            fakeApi.nextCancelResponse = errorResponse(401)
            viewModel.cancelarReserva(50)
            drainCoroutines()

            val state = viewModel.uiState.value
            assertFalse(state.isAuthenticated)
            assertNull(sessionManager.token)
            assertNotNull(state.loginErrorMessage)
            assertTrue(state.reservas.isEmpty())
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun `403 muestra error de permisos y mantiene la sesion activa`() = runBlocking {
        val scope = CoroutineScope(coroutineContext + SupervisorJob())
        try {
            val sessionManager = SessionManager(InMemorySessionStorage())
            val fakeApi = ViewModelFakeApi()
            val repository = ParkingRepository(fakeApi, sessionManager)
            val viewModel = ParkingViewModel(repository, sessionManager, loadOnInit = false, customScope = scope)

            viewModel.iniciarSesion("usuario@up.edu", "qwer1234")
            drainCoroutines()

            fakeApi.nextCancelResponse = errorResponse(403)
            viewModel.cancelarReserva(99)
            drainCoroutines()

            val state = viewModel.uiState.value
            assertTrue(state.isAuthenticated)
            assertEquals("jwt.user.token", sessionManager.token)
            assertEquals("No tiene permisos para realizar esta operación.", state.errorMessage)
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun `409 en crearReserva muestra conflicto y refresca disponibilidad`() = runBlocking {
        val scope = CoroutineScope(coroutineContext + SupervisorJob())
        try {
            val sessionManager = SessionManager(InMemorySessionStorage())
            val fakeApi = ViewModelFakeApi(
                estacionamientos = listOf(EstacionamientoDto(1, 1, true))
            )
            val repository = ParkingRepository(fakeApi, sessionManager)
            val viewModel = ParkingViewModel(repository, sessionManager, loadOnInit = false, customScope = scope)

            viewModel.iniciarSesion("usuario@up.edu", "qwer1234")
            drainCoroutines()

            fakeApi.estacionamientos = listOf(EstacionamientoDto(1, 1, false))
            fakeApi.nextCreateResponse = errorResponse(409)
            viewModel.crearReserva(estacionamientoId = 1, usuarioId = 999)
            drainCoroutines()

            val state = viewModel.uiState.value
            assertEquals(4, fakeApi.lastCreatedReserva?.usuarioId)
            assertTrue(state.errorMessage?.contains("Conflicto") == true)
            assertEquals(false, state.estacionamientos.first().estado)
        } finally {
            scope.cancel()
        }
    }

    private suspend fun drainCoroutines() {
        repeat(6) { yield() }
    }

    private fun <T> errorResponse(code: Int): Response<T> =
        Response.error(code, ResponseBody.create(MediaType.parse("application/json"), ""))

    private class ViewModelFakeApi(
        var estacionamientos: List<EstacionamientoDto> = listOf(EstacionamientoDto(10, 1, true)),
        var reservas: List<ReservacioneDto> = listOf(ReservacioneDto(50, 10, 4))
    ) : ParkingApi {
        var nextCreateResponse: Response<ReservacioneDto>? = null
        var nextCancelResponse: Response<Unit>? = null
        var lastCreatedReserva: ReservacioneDto? = null

        override suspend fun iniciarSesion(request: LoginRequest): Response<LoginResponse> =
            Response.success(LoginResponse(4, "Usuario Prueba", 2, "Usuario", "jwt.user.token"))

        override suspend fun obtenerEstacionamientos() = Response.success(estacionamientos)
        override suspend fun obtenerEstacionamiento(id: Int) = Response.success(estacionamientos.first())
        override suspend fun obtenerNiveles() = Response.success(listOf(NiveleDto(1, 20, "Nivel 1")))
        override suspend fun obtenerNivel(id: Int) = Response.success(NiveleDto(1, 20, "Nivel 1"))
        override suspend fun obtenerVehiculos() = Response.success(listOf(VehiculoDto(1, 4, "UP123", 1)))
        override suspend fun obtenerVehiculo(id: Int) = Response.success(VehiculoDto(1, 4, "UP123", 1))
        override suspend fun crearReserva(reserva: ReservacioneDto): Response<ReservacioneDto> {
            lastCreatedReserva = reserva
            return nextCreateResponse ?: Response.success(reserva.copy(reservacionId = 77))
        }
        override suspend fun obtenerReservas() = Response.success(reservas)
        override suspend fun obtenerReserva(id: Int) = Response.success(ReservacioneDto(id, 10, 4))
        override suspend fun actualizarReserva(id: Int, reserva: ReservacioneDto) = Response.success(Unit)
        override suspend fun cancelarReserva(id: Int) = nextCancelResponse ?: Response.success(Unit)
    }
}
