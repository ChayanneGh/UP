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
    fun `reservasVisibles filtra por usuario cuando soloMisReservas esta activo`() {
        val r1 = ReservacioneDto(10, 1, 3)
        val r2 = ReservacioneDto(11, 2, 7)
        val state = ParkingUiState(
            reservas = listOf(r1, r2),
            selectedUsuarioId = 3,
            soloMisReservas = true
        )

        assertEquals(listOf(r1), state.reservasVisibles)
    }
}
