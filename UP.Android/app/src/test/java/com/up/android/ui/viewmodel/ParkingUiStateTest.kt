package com.up.android.ui.viewmodel

import com.up.android.data.model.EstacionamientoDto
import com.up.android.data.model.ReservacioneDto
import org.junit.Assert.assertEquals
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
}
