package com.up.android.data.repository

import com.up.android.data.model.EstacionamientoDto
import com.up.android.data.model.LoginRequest
import com.up.android.data.model.LoginResponse
import com.up.android.data.model.NiveleDto
import com.up.android.data.model.ReservacioneDto
import com.up.android.data.model.UserSession
import com.up.android.data.model.VehiculoDto
import com.up.android.data.remote.ApiErrorType
import com.up.android.data.remote.ApiResult
import com.up.android.data.remote.ParkingApi
import com.up.android.data.session.InMemorySessionStorage
import com.up.android.data.session.SessionManager
import kotlinx.coroutines.runBlocking
import okhttp3.MediaType
import okhttp3.ResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.Response
import java.io.IOException
import java.net.SocketTimeoutException

class ParkingRepositoryTest {

    @Test
    fun `iniciarSesion exitoso guarda el token y los datos de sesion`() = runBlocking {
        val sessionManager = SessionManager(InMemorySessionStorage())
        val expectedLogin = LoginResponse(
            usuarioId = 7,
            nombre = "Ana Gómez",
            rolId = 2,
            rol = "Usuario",
            token = "jwt.token.valido"
        )
        val fakeApi = FakeParkingApi(loginResponse = Response.success(expectedLogin))
        val repository = ParkingRepository(fakeApi, sessionManager)

        val result = repository.iniciarSesion("  ana@up.edu  ", "qwer1234")

        assertTrue(result is ApiResult.Success)
        assertEquals(expectedLogin, (result as ApiResult.Success).data)
        assertEquals("ana@up.edu", fakeApi.lastLoginRequest?.identifier)
        assertTrue(sessionManager.isAuthenticated)
        assertEquals("jwt.token.valido", sessionManager.token)
        assertEquals(7, sessionManager.usuarioId)
        assertEquals("Ana Gómez", sessionManager.nombre)
        assertEquals("Usuario", sessionManager.rol)
    }

    @Test
    fun `iniciarSesion con credenciales invalidas devuelve 401 y no guarda token`() = runBlocking {
        val sessionManager = SessionManager(InMemorySessionStorage())
        val repository = ParkingRepository(
            FakeParkingApi(loginResponse = errorResponse(401)),
            sessionManager
        )

        val result = repository.iniciarSesion("ana@up.edu", "incorrecta")

        assertTrue(result is ApiResult.Error)
        val error = result as ApiResult.Error
        assertEquals(401, error.code)
        assertEquals(ApiErrorType.Unauthorized, error.errorType)
        assertFalse(sessionManager.isAuthenticated)
        assertNull(sessionManager.token)
    }

    @Test
    fun `iniciarSesion con campos vacios falla localmente sin llamar la API`() = runBlocking {
        val sessionManager = SessionManager(InMemorySessionStorage())
        val fakeApi = FakeParkingApi()
        val repository = ParkingRepository(fakeApi, sessionManager)

        val result = repository.iniciarSesion("   ", "")

        assertTrue(result is ApiResult.Error)
        val error = result as ApiResult.Error
        assertEquals(ApiErrorType.Validation, error.errorType)
        assertNull(fakeApi.lastLoginRequest)
        assertFalse(sessionManager.isAuthenticated)
    }

    @Test
    fun `iniciarSesion con token vacio en respuesta no autentica la sesion`() = runBlocking {
        val sessionManager = SessionManager(InMemorySessionStorage())
        val repository = ParkingRepository(
            FakeParkingApi(
                loginResponse = Response.success(
                    LoginResponse(1, "Sin Token", 2, "Usuario", "   ")
                )
            ),
            sessionManager
        )

        val result = repository.iniciarSesion("user", "pass")

        assertTrue(result is ApiResult.Error)
        assertEquals(ApiErrorType.Server, (result as ApiResult.Error).errorType)
        assertFalse(sessionManager.isAuthenticated)
    }

    @Test
    fun `respuesta 401 en endpoint protegido limpia la sesion`() = runBlocking {
        val sessionManager = SessionManager(InMemorySessionStorage()).apply {
            saveSession(UserSession(3, "Carlos", 2, "Usuario", "token.expirado"))
        }
        val repository = ParkingRepository(
            FakeParkingApi(estacionamientosResponse = errorResponse(401)),
            sessionManager
        )

        val result = repository.obtenerEstacionamientos()

        assertTrue(result is ApiResult.Error)
        val error = result as ApiResult.Error
        assertEquals(401, error.code)
        assertEquals(ApiErrorType.Unauthorized, error.errorType)
        assertFalse(sessionManager.isAuthenticated)
        assertNull(sessionManager.token)
    }

    @Test
    fun `respuesta 403 produce error de permisos y no cierra sesion`() = runBlocking {
        val sessionManager = SessionManager(InMemorySessionStorage()).apply {
            saveSession(UserSession(3, "Carlos", 2, "Usuario", "token.valido"))
        }
        val repository = ParkingRepository(
            FakeParkingApi(cancelarReservaResponse = errorResponse(403)),
            sessionManager
        )

        val result = repository.cancelarReserva(15)

        assertTrue(result is ApiResult.Error)
        val error = result as ApiResult.Error
        assertEquals(403, error.code)
        assertEquals(ApiErrorType.Forbidden, error.errorType)
        assertEquals("No tiene permisos para realizar esta operación.", error.message)
        assertTrue(sessionManager.isAuthenticated)
        assertEquals("token.valido", sessionManager.token)
    }

    @Test
    fun `respuesta 409 se mapea como conflicto de negocio`() = runBlocking {
        val sessionManager = SessionManager(InMemorySessionStorage()).apply {
            saveSession(UserSession(3, "Carlos", 2, "Usuario", "token.valido"))
        }
        val repository = ParkingRepository(
            FakeParkingApi(crearReservaResponse = errorResponse(409)),
            sessionManager
        )

        val result = repository.crearReserva(ReservacioneDto(0, 1, 3))

        assertTrue(result is ApiResult.Error)
        val error = result as ApiResult.Error
        assertEquals(409, error.code)
        assertEquals(ApiErrorType.Conflict, error.errorType)
        assertTrue(error.message.contains("Conflicto"))
    }

    @Test
    fun `respuesta 500 devuelve mensaje generico y registra codigo localmente sin cuerpo`() = runBlocking {
        val loggedCodes = mutableListOf<Int>()
        val repository = ParkingRepository(
            api = FakeParkingApi(estacionamientosResponse = errorResponse(500, "StackTrace secreto")),
            sessionManager = SessionManager(InMemorySessionStorage()),
            serverErrorLogger = { code -> loggedCodes.add(code) }
        )

        val result = repository.obtenerEstacionamientos()

        assertTrue(result is ApiResult.Error)
        val error = result as ApiResult.Error
        assertEquals(500, error.code)
        assertEquals(ApiErrorType.Server, error.errorType)
        assertFalse(error.message.contains("StackTrace"))
        assertEquals(listOf(500), loggedCodes)
    }

    @Test
    fun `cerrarSesion elimina el token de SessionManager`() {
        val sessionManager = SessionManager(InMemorySessionStorage()).apply {
            saveSession(UserSession(5, "Luis", 1, "Administrador", "token.secreto"))
        }
        val repository = ParkingRepository(FakeParkingApi(), sessionManager)

        repository.cerrarSesion()

        assertFalse(sessionManager.isAuthenticated)
        assertNull(sessionManager.token)
        assertNull(sessionManager.currentSession)
    }

    @Test
    fun `obtenerEstacionamientos devuelve Success cuando la API responde 200`() = runBlocking {
        val expected = listOf(
            EstacionamientoDto(estacionamientoId = 1, nivelId = 2, estado = true),
            EstacionamientoDto(estacionamientoId = 2, nivelId = 2, estado = false)
        )
        val repository = ParkingRepository(
            FakeParkingApi(estacionamientosResponse = Response.success(expected)),
            SessionManager(InMemorySessionStorage())
        )

        val result = repository.obtenerEstacionamientos()

        assertTrue(result is ApiResult.Success)
        assertEquals(expected, (result as ApiResult.Success).data)
    }

    @Test
    fun `crearReserva devuelve Error con codigo 404 cuando el API no puede crearla`() = runBlocking {
        val repository = ParkingRepository(
            FakeParkingApi(crearReservaResponse = errorResponse(404)),
            SessionManager(InMemorySessionStorage())
        )

        val result = repository.crearReserva(ReservacioneDto(0, 1, 3))

        assertTrue(result is ApiResult.Error)
        val error = result as ApiResult.Error
        assertEquals(404, error.code)
        assertEquals(ApiErrorType.NotFound, error.errorType)
        assertTrue(error.message.contains("No se pudo crear la reserva"))
    }

    @Test
    fun `cancelarReserva devuelve Success cuando la API responde 200 con Unit`() = runBlocking {
        val repository = ParkingRepository(
            FakeParkingApi(cancelarReservaResponse = Response.success(Unit)),
            SessionManager(InMemorySessionStorage())
        )

        val result = repository.cancelarReserva(10)

        assertTrue(result is ApiResult.Success)
    }

    @Test
    fun `actualizarReserva devuelve Error 404 cuando la reserva no existe`() = runBlocking {
        val repository = ParkingRepository(
            FakeParkingApi(actualizarReservaResponse = errorResponse(404)),
            SessionManager(InMemorySessionStorage())
        )

        val result = repository.actualizarReserva(99, ReservacioneDto(99, 2, 3))

        assertTrue(result is ApiResult.Error)
        assertEquals(404, (result as ApiResult.Error).code)
    }

    @Test
    fun `obtenerReservas captura timeout sin lanzar excepcion`() = runBlocking {
        val repository = ParkingRepository(
            FakeParkingApi(throwOnReservas = SocketTimeoutException("timeout")),
            SessionManager(InMemorySessionStorage())
        )

        val result = repository.obtenerReservas()

        assertTrue(result is ApiResult.Error)
        val error = result as ApiResult.Error
        assertEquals(ApiErrorType.Network, error.errorType)
        assertTrue(error.message.contains("Tiempo de espera"))
    }

    @Test
    fun `obtenerNiveles captura IOException sin lanzar excepcion`() = runBlocking {
        val repository = ParkingRepository(
            FakeParkingApi(throwOnNiveles = IOException("network down")),
            SessionManager(InMemorySessionStorage())
        )

        val result = repository.obtenerNiveles()

        assertTrue(result is ApiResult.Error)
        val error = result as ApiResult.Error
        assertEquals(ApiErrorType.Network, error.errorType)
        assertTrue(error.message.contains("Error de red"))
    }

    private fun <T> errorResponse(code: Int, body: String = ""): Response<T> =
        Response.error(code, ResponseBody.create(MediaType.parse("application/json"), body))

    private class FakeParkingApi(
        private val loginResponse: Response<LoginResponse> = Response.success(
            LoginResponse(1, "Demo", 2, "Usuario", "demo.jwt")
        ),
        private val estacionamientosResponse: Response<List<EstacionamientoDto>> = Response.success(emptyList()),
        private val crearReservaResponse: Response<ReservacioneDto> = Response.success(ReservacioneDto(1, 1, 3)),
        private val actualizarReservaResponse: Response<Unit> = Response.success(Unit),
        private val cancelarReservaResponse: Response<Unit> = Response.success(Unit),
        private val throwOnReservas: Throwable? = null,
        private val throwOnNiveles: Throwable? = null
    ) : ParkingApi {
        var lastLoginRequest: LoginRequest? = null

        override suspend fun iniciarSesion(request: LoginRequest): Response<LoginResponse> {
            lastLoginRequest = request
            return loginResponse
        }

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
