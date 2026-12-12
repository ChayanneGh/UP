package com.up.android.ui.viewmodel

import com.up.android.data.model.EstacionamientoDto
import com.up.android.data.model.ReservacioneDto
import com.up.android.data.model.UserSession
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ParkingUiStateTest {

    @Test
    fun `estacionamientosDisponibles filtra solo estado true y nivel seleccionado`() {
        val state = ParkingUiState(
            estacionamientos = listOf(
                EstacionamientoDto(1, 1, true),
                EstacionamientoDto(2, 1, false),
                EstacionamientoDto(3, 2, true),
                EstacionamientoDto(4, 2, null)
            ),
            selectedNivelId = 2
        )

        val disponibles = state.estacionamientosDisponibles

        assertEquals(listOf(EstacionamientoDto(3, 2, true)), disponibles)
    }

    @Test
    fun `reservasVisibles muestra todas las reservas cuando el filtro esta vacio`() {
        val r1 = ReservacioneDto(10, 1, 3)
        val r2 = ReservacioneDto(11, 2, 7)
        val state = ParkingUiState(
            reservas = listOf(r1, r2),
            filtroUsuarioQuery = ""
        )

        assertEquals(listOf(r1, r2), state.reservasVisibles)
    }

    @Test
    fun `reservasVisibles filtra por cualquier usuario ingresado en el filtro`() {
        val r1 = ReservacioneDto(10, 1, 3)
        val r2 = ReservacioneDto(11, 2, 7)
        val r3 = ReservacioneDto(12, 4, 17)
        val state = ParkingUiState(
            reservas = listOf(r1, r2, r3),
            filtroUsuarioQuery = "7"
        )

        assertEquals(listOf(r2), state.reservasVisibles)
    }

    @Test
    fun `reservasVisibles devuelve vacio si el filtro no coincide con ningun usuario`() {
        val r1 = ReservacioneDto(10, 1, 3)
        val state = ParkingUiState(
            reservas = listOf(r1),
            filtroUsuarioQuery = "999"
        )

        assertEquals(emptyList<ReservacioneDto>(), state.reservasVisibles)
    }

    @Test
    fun `usuario normal solo ve sus propias reservas aunque exista filtro`() {
        val r1 = ReservacioneDto(10, 1, 3)
        val r2 = ReservacioneDto(11, 2, 7)
        val state = ParkingUiState(
            session = UserSession(3, "Usuario", 2, "Usuario", "jwt.valido"),
            reservas = listOf(r1, r2),
            filtroUsuarioQuery = "7"
        )

        assertFalse(state.isAdmin)
        assertEquals(listOf(r1), state.reservasVisibles)
    }

    @Test
    fun `isAdmin compara el rol Administrador sin distinguir mayusculas`() {
        val adminState = ParkingUiState(
            session = UserSession(1, "Admin", 1, "administrador", "jwt.admin")
        )
        val userState = ParkingUiState(
            session = UserSession(2, "Cliente", 1, "Cliente", "jwt.user")
        )

        assertTrue(adminState.isAdmin)
        assertFalse(userState.isAdmin)
    }
}
