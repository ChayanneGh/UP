package com.up.android

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.up.android.data.model.EstacionamientoDto
import com.up.android.data.model.LoginRequest
import com.up.android.data.model.LoginResponse
import com.up.android.data.model.NiveleDto
import com.up.android.data.model.ReservacioneDto
import com.up.android.data.model.UserSession
import com.up.android.data.model.VehiculoDto
import com.up.android.data.remote.ParkingApi
import com.up.android.data.repository.ParkingRepository
import com.up.android.data.session.InMemorySessionStorage
import com.up.android.data.session.KeystoreSessionStorage
import com.up.android.data.session.SessionManager
import com.up.android.ui.MainScreen
import com.up.android.ui.theme.UPAndroidTheme
import com.up.android.ui.viewmodel.ParkingViewModel
import okhttp3.MediaType
import okhttp3.ResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import retrofit2.Response
import java.net.SocketTimeoutException
import java.net.UnknownHostException

@RunWith(AndroidJUnit4::class)
class AuthFlowInstrumentedTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun abrirAppSinSesionMuestraLogin() {
        val sessionManager = SessionManager(InMemorySessionStorage())
        val viewModel = ParkingViewModel(
            repository = ParkingRepository(InstrumentedFakeApi(), sessionManager),
            sessionManager = sessionManager,
            loadOnInit = false
        )

        composeRule.setContent {
            UPAndroidTheme(darkTheme = false) {
                MainScreen(viewModel = viewModel)
            }
        }

        composeRule.onNodeWithTag("login_identifier").assertIsDisplayed()
        composeRule.onNodeWithTag("login_password").assertIsDisplayed()
        composeRule.onNodeWithTag("login_submit").assertIsDisplayed()
    }

    @Test
    fun iniciarSesionUsuarioNormalOcultaFiltroAdminYPermiteFlujoReserva() {
        val fakeApi = InstrumentedFakeApi()
        val sessionManager = SessionManager(InMemorySessionStorage())
        val viewModel = ParkingViewModel(
            repository = ParkingRepository(fakeApi, sessionManager),
            sessionManager = sessionManager,
            loadOnInit = false
        )

        composeRule.setContent {
            UPAndroidTheme(darkTheme = false) {
                MainScreen(viewModel = viewModel)
            }
        }

        composeRule.onNodeWithTag("login_identifier").performTextInput("usuario@up.edu")
        composeRule.onNodeWithTag("login_password").performTextInput("qwer1234")
        composeRule.onNodeWithTag("login_submit").performClick()

        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("PLAZA #101").fetchSemanticsNodes().isNotEmpty()
        }

        // Crear reserva
        composeRule.onNodeWithText("Reservar espacio").performClick()
        composeRule.onNodeWithText("Confirmar").performClick()

        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("Ticket #55").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Aceptar").performClick()

        // Ir a Reservas: verificar que el filtro admin esté oculto y consultar/cancelar
        composeRule.onNodeWithText("Reservas").performClick()
        composeRule.onNodeWithTag("admin_user_filter").assertDoesNotExist()
        composeRule.onNodeWithText("TICKET #55").assertIsDisplayed()

        composeRule.onNodeWithText("Consultar").performClick()
        composeRule.onNodeWithText("Ticket #55").assertIsDisplayed()
        composeRule.onNodeWithText("Aceptar").performClick()

        composeRule.onNodeWithText("Cancelar").performClick()
        composeRule.onNodeWithText("Sí, cancelar").performClick()

        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("TICKET #55").fetchSemanticsNodes().isEmpty()
        }
    }

    @Test
    fun operacionProhibida403MuestraErrorYMantieneSesion() {
        val fakeApi = InstrumentedFakeApi(
            initialReservas = mutableListOf(ReservacioneDto(88, 101, 4)),
            cancelResponseOverride = errorResponse(403)
        )
        val sessionManager = SessionManager(InMemorySessionStorage()).apply {
            saveSession(UserSession(4, "Usuario Normal", 2, "Usuario", "jwt.valido"))
        }
        val viewModel = ParkingViewModel(
            repository = ParkingRepository(fakeApi, sessionManager),
            sessionManager = sessionManager,
            loadOnInit = true
        )

        composeRule.setContent {
            UPAndroidTheme(darkTheme = false) {
                MainScreen(viewModel = viewModel)
            }
        }

        composeRule.onNodeWithText("Reservas").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("TICKET #88").fetchSemanticsNodes().isNotEmpty()
        }

        composeRule.onNodeWithText("Cancelar").performClick()
        composeRule.onNodeWithText("Sí, cancelar").performClick()

        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("No tiene permisos para realizar esta operación.")
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("logout_button").assertIsDisplayed()
    }

    @Test
    fun tokenInvalido401RegresaAlLogin() {
        val fakeApi = InstrumentedFakeApi(
            initialReservas = mutableListOf(ReservacioneDto(88, 101, 4)),
            cancelResponseOverride = errorResponse(401)
        )
        val sessionManager = SessionManager(InMemorySessionStorage()).apply {
            saveSession(UserSession(4, "Usuario Normal", 2, "Usuario", "jwt.expirado"))
        }
        val viewModel = ParkingViewModel(
            repository = ParkingRepository(fakeApi, sessionManager),
            sessionManager = sessionManager,
            loadOnInit = true
        )

        composeRule.setContent {
            UPAndroidTheme(darkTheme = false) {
                MainScreen(viewModel = viewModel)
            }
        }

        composeRule.onNodeWithText("Reservas").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("TICKET #88").fetchSemanticsNodes().isNotEmpty()
        }

        composeRule.onNodeWithText("Cancelar").performClick()
        composeRule.onNodeWithText("Sí, cancelar").performClick()

        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("Iniciar sesión").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("login_error_banner").assertIsDisplayed()
        assertFalse(sessionManager.isAuthenticated)
    }

    @Test
    fun sinRedYTimeoutMuestranMensajeControladoEnLogin() {
        val fakeApi = InstrumentedFakeApi(loginThrowables = ArrayDeque(listOf(
            UnknownHostException("offline"),
            SocketTimeoutException("timeout")
        )))
        val sessionManager = SessionManager(InMemorySessionStorage())
        val viewModel = ParkingViewModel(
            repository = ParkingRepository(fakeApi, sessionManager),
            sessionManager = sessionManager,
            loadOnInit = false
        )

        composeRule.setContent {
            UPAndroidTheme(darkTheme = false) {
                MainScreen(viewModel = viewModel)
            }
        }

        composeRule.onNodeWithTag("login_identifier").performTextInput("usuario@up.edu")
        composeRule.onNodeWithTag("login_password").performTextInput("qwer1234")
        composeRule.onNodeWithTag("login_submit").performClick()

        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("Sin conexión o servidor no alcanzable")
                .fetchSemanticsNodes().isNotEmpty()
        }

        composeRule.onNodeWithTag("login_password").performTextInput("qwer1234")
        composeRule.onNodeWithTag("login_submit").performClick()

        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("Tiempo de espera agotado al conectar con el servidor")
                .fetchSemanticsNodes().isNotEmpty()
        }
    }

    @Test
    fun keystoreSessionStorageCifraYPersisteSesionSinTextoPlano() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val storage = KeystoreSessionStorage(
            context = context,
            prefsName = "test_secure_session_prefs",
            keyAlias = "test_up_session_key"
        )
        storage.clear()

        val expected = UserSession(12, "María", 2, "Usuario", "jwt.super.secreto")
        storage.save(expected)

        val prefs = context.getSharedPreferences("test_secure_session_prefs", android.content.Context.MODE_PRIVATE)
        val rawPayload = prefs.getString("session_payload", "") ?: ""
        assertFalse(rawPayload.contains("jwt.super.secreto"))
        assertEquals(expected, storage.load())

        storage.clear()
        assertNull(storage.load())
    }

    private fun <T> errorResponse(code: Int): Response<T> =
        Response.error(code, ResponseBody.create(MediaType.parse("application/json"), ""))

    private class InstrumentedFakeApi(
        private val initialReservas: MutableList<ReservacioneDto> = mutableListOf(),
        private val cancelResponseOverride: Response<Unit>? = null,
        private val loginThrowables: ArrayDeque<Throwable> = ArrayDeque()
    ) : ParkingApi {
        private val spots = mutableListOf(EstacionamientoDto(101, 1, true))

        override suspend fun iniciarSesion(request: LoginRequest): Response<LoginResponse> {
            if (loginThrowables.isNotEmpty()) {
                throw loginThrowables.removeFirst()
            }
            return Response.success(LoginResponse(4, "Usuario Normal", 2, "Usuario", "jwt.valido"))
        }

        override suspend fun obtenerEstacionamientos() = Response.success(spots.toList())
        override suspend fun obtenerEstacionamiento(id: Int) = Response.success(spots.first())
        override suspend fun obtenerNiveles() = Response.success(listOf(NiveleDto(1, 20, "Nivel 1")))
        override suspend fun obtenerNivel(id: Int) = Response.success(NiveleDto(1, 20, "Nivel 1"))
        override suspend fun obtenerVehiculos() = Response.success(listOf(VehiculoDto(1, 4, "UP-004", 1)))
        override suspend fun obtenerVehiculo(id: Int) = Response.success(VehiculoDto(1, 4, "UP-004", 1))
        override suspend fun crearReserva(reserva: ReservacioneDto): Response<ReservacioneDto> {
            val created = reserva.copy(reservacionId = 55)
            initialReservas.add(created)
            spots[0] = spots[0].copy(estado = false)
            return Response.success(created)
        }
        override suspend fun obtenerReservas() = Response.success(initialReservas.toList())
        override suspend fun obtenerReserva(id: Int): Response<ReservacioneDto> {
            val found = initialReservas.firstOrNull { it.reservacionId == id }
                ?: return Response.error(404, ResponseBody.create(MediaType.parse("application/json"), ""))
            return Response.success(found)
        }
        override suspend fun actualizarReserva(id: Int, reserva: ReservacioneDto) = Response.success(Unit)
        override suspend fun cancelarReserva(id: Int): Response<Unit> {
            cancelResponseOverride?.let { return it }
            initialReservas.removeAll { it.reservacionId == id }
            spots[0] = spots[0].copy(estado = true)
            return Response.success(Unit)
        }
    }
}
