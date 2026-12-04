package com.up.android.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.up.android.data.model.EstacionamientoDto
import com.up.android.data.model.NiveleDto
import com.up.android.data.model.ReservacioneDto
import com.up.android.data.model.VehiculoDto
import com.up.android.data.remote.ApiResult
import com.up.android.data.repository.ParkingRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ParkingUiState(
    val estacionamientos: List<EstacionamientoDto> = emptyList(),
    val niveles: List<NiveleDto> = emptyList(),
    val vehiculos: List<VehiculoDto> = emptyList(),
    val reservas: List<ReservacioneDto> = emptyList(),
    val selectedNivelId: Int? = null,
    val selectedUsuarioId: Int? = null,
    val filtroUsuarioQuery: String = "",
    val isLoading: Boolean = false,
    val isSubmitting: Boolean = false,
    val ultimaReservaConsultada: ReservacioneDto? = null,
    val errorMessage: String? = null,
    val successMessage: String? = null
) {
    val estacionamientosDisponibles: List<EstacionamientoDto>
        get() = estacionamientos.filter { spot ->
            spot.estado == true && (selectedNivelId == null || spot.nivelId == selectedNivelId)
        }

    val reservasVisibles: List<ReservacioneDto>
        get() {
            val query = filtroUsuarioQuery.trim()
            if (query.isEmpty()) return reservas
            val usuarioId = query.toIntOrNull() ?: return emptyList()
            return reservas.filter { it.usuarioId == usuarioId }
        }
}

class ParkingViewModel(
    private val repository: ParkingRepository = ParkingRepository(),
    loadOnInit: Boolean = true
) : ViewModel() {

    constructor() : this(ParkingRepository(), loadOnInit = true)

    private val _uiState = MutableStateFlow(ParkingUiState())
    val uiState: StateFlow<ParkingUiState> = _uiState.asStateFlow()

    private var refreshJob: Job? = null

    init {
        if (loadOnInit) {
            cargarDatos()
        }
    }

    fun cargarDatos() {
        refreshJob?.cancel()
        refreshJob = viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            try {
                refreshData(preserveMessages = false)
            } finally {
                _uiState.update { it.copy(isLoading = false) }
            }
        }
    }

    private suspend fun refreshData(preserveMessages: Boolean) = coroutineScope {
        val estDeferred = async { repository.obtenerEstacionamientos() }
        val nivDeferred = async { repository.obtenerNiveles() }
        val vehDeferred = async { repository.obtenerVehiculos() }
        val resDeferred = async { repository.obtenerReservas() }

        val estResult = estDeferred.await()
        val nivResult = nivDeferred.await()
        val vehResult = vehDeferred.await()
        val resResult = resDeferred.await()

        val errors = mutableListOf<String>()
        if (estResult is ApiResult.Error) errors.add("Estacionamientos: ${estResult.message}")
        if (nivResult is ApiResult.Error) errors.add("Niveles: ${nivResult.message}")
        if (vehResult is ApiResult.Error) errors.add("Vehículos: ${vehResult.message}")
        if (resResult is ApiResult.Error) errors.add("Reservas: ${resResult.message}")

        _uiState.update { current ->
            val updatedVehiculos = (vehResult as? ApiResult.Success)?.data ?: current.vehiculos
            val resolvedUsuarioId = current.selectedUsuarioId
                ?: updatedVehiculos.firstOrNull()?.propietarioId

            current.copy(
                estacionamientos = (estResult as? ApiResult.Success)?.data ?: current.estacionamientos,
                niveles = (nivResult as? ApiResult.Success)?.data ?: current.niveles,
                vehiculos = updatedVehiculos,
                reservas = (resResult as? ApiResult.Success)?.data ?: current.reservas,
                selectedUsuarioId = resolvedUsuarioId,
                errorMessage = when {
                    errors.isNotEmpty() -> errors.joinToString("\n")
                    preserveMessages -> current.errorMessage
                    else -> null
                }
            )
        }
    }

    fun crearReserva(estacionamientoId: Int, usuarioId: Int) {
        if (_uiState.value.isSubmitting) return
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isSubmitting = true,
                    errorMessage = null,
                    successMessage = null
                )
            }
            try {
                val nuevaReserva = ReservacioneDto(
                    reservacionId = 0,
                    estacionamientoId = estacionamientoId,
                    usuarioId = usuarioId
                )
                when (val createResult = repository.crearReserva(nuevaReserva)) {
                    is ApiResult.Success -> {
                        val creada = createResult.data
                        val consultada = if (creada.reservacionId > 0) {
                            when (val queryResult = repository.obtenerReserva(creada.reservacionId)) {
                                is ApiResult.Success -> queryResult.data
                                is ApiResult.Error -> creada
                            }
                        } else {
                            creada
                        }
                        _uiState.update {
                            it.copy(
                                selectedUsuarioId = usuarioId,
                                ultimaReservaConsultada = consultada,
                                successMessage = "¡Reserva #${consultada.reservacionId} creada con éxito!"
                            )
                        }
                        refreshData(preserveMessages = true)
                    }
                    is ApiResult.Error -> {
                        _uiState.update { it.copy(errorMessage = createResult.message) }
                    }
                }
            } finally {
                _uiState.update { it.copy(isSubmitting = false) }
            }
        }
    }

    fun consultarReserva(reservacionId: Int) {
        if (_uiState.value.isSubmitting) return
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true, errorMessage = null) }
            try {
                when (val result = repository.obtenerReserva(reservacionId)) {
                    is ApiResult.Success -> {
                        _uiState.update { it.copy(ultimaReservaConsultada = result.data) }
                    }
                    is ApiResult.Error -> {
                        _uiState.update { it.copy(errorMessage = result.message) }
                    }
                }
            } finally {
                _uiState.update { it.copy(isSubmitting = false) }
            }
        }
    }

    fun actualizarReserva(reservacionId: Int, nuevoEstacionamientoId: Int, usuarioId: Int) {
        if (_uiState.value.isSubmitting) return
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isSubmitting = true,
                    errorMessage = null,
                    successMessage = null
                )
            }
            try {
                val body = ReservacioneDto(
                    reservacionId = reservacionId,
                    estacionamientoId = nuevoEstacionamientoId,
                    usuarioId = usuarioId
                )
                when (val result = repository.actualizarReserva(reservacionId, body)) {
                    is ApiResult.Success -> {
                        _uiState.update {
                            it.copy(
                                successMessage = "Reserva #$reservacionId actualizada al estacionamiento #$nuevoEstacionamientoId"
                            )
                        }
                        refreshData(preserveMessages = true)
                    }
                    is ApiResult.Error -> {
                        _uiState.update { it.copy(errorMessage = result.message) }
                    }
                }
            } finally {
                _uiState.update { it.copy(isSubmitting = false) }
            }
        }
    }

    fun cancelarReserva(reservacionId: Int) {
        if (_uiState.value.isSubmitting) return
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isSubmitting = true,
                    errorMessage = null,
                    successMessage = null
                )
            }
            try {
                when (val result = repository.cancelarReserva(reservacionId)) {
                    is ApiResult.Success -> {
                        _uiState.update {
                            it.copy(
                                ultimaReservaConsultada = it.ultimaReservaConsultada
                                    ?.takeUnless { r -> r.reservacionId == reservacionId },
                                successMessage = "Reserva #$reservacionId cancelada con éxito"
                            )
                        }
                        refreshData(preserveMessages = true)
                    }
                    is ApiResult.Error -> {
                        _uiState.update { it.copy(errorMessage = result.message) }
                    }
                }
            } finally {
                _uiState.update { it.copy(isSubmitting = false) }
            }
        }
    }

    fun seleccionarNivel(nivelId: Int?) {
        _uiState.update { it.copy(selectedNivelId = nivelId) }
    }

    fun actualizarFiltroUsuario(query: String) {
        val sanitized = query.filter { it.isDigit() }
        _uiState.update { it.copy(filtroUsuarioQuery = sanitized) }
    }

    fun limpiarReservaConsultada() {
        _uiState.update { it.copy(ultimaReservaConsultada = null) }
    }

    fun limpiarMensajes() {
        _uiState.update { it.copy(errorMessage = null, successMessage = null) }
    }
}
