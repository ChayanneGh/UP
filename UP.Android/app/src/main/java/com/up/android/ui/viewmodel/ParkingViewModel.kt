package com.up.android.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.up.android.data.model.EstacionamientoDto
import com.up.android.data.model.NiveleDto
import com.up.android.data.model.ReservacioneDto
import com.up.android.data.model.UserSession
import com.up.android.data.model.VehiculoDto
import com.up.android.data.remote.ApiErrorType
import com.up.android.data.remote.ApiResult
import com.up.android.data.remote.RetrofitClient
import com.up.android.data.repository.ParkingRepository
import com.up.android.data.session.SessionManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ParkingUiState(
    val session: UserSession? = null,
    val estacionamientos: List<EstacionamientoDto> = emptyList(),
    val niveles: List<NiveleDto> = emptyList(),
    val vehiculos: List<VehiculoDto> = emptyList(),
    val reservas: List<ReservacioneDto> = emptyList(),
    val selectedNivelId: Int? = null,
    val selectedUsuarioId: Int? = null,
    val filtroUsuarioQuery: String = "",
    val isLoading: Boolean = false,
    val isSubmitting: Boolean = false,
    val isLoggingIn: Boolean = false,
    val ultimaReservaConsultada: ReservacioneDto? = null,
    val loginErrorMessage: String? = null,
    val errorMessage: String? = null,
    val successMessage: String? = null
) {
    val isAuthenticated: Boolean
        get() = session != null && session.token.isNotBlank()

    val isAdmin: Boolean
        get() = session?.rol.equals(UserSession.ADMIN_ROLE, ignoreCase = true)

    val estacionamientosDisponibles: List<EstacionamientoDto>
        get() = estacionamientos.filter { spot ->
            spot.estado == true && (selectedNivelId == null || spot.nivelId == selectedNivelId)
        }

    val vehiculosVisibles: List<VehiculoDto>
        get() {
            val activeSession = session ?: return vehiculos
            return if (isAdmin) {
                vehiculos
            } else {
                vehiculos.filter { it.propietarioId == activeSession.usuarioId }
            }
        }

    val reservasVisibles: List<ReservacioneDto>
        get() {
            val activeSession = session
            if (activeSession != null && !isAdmin) {
                return reservas.filter { it.usuarioId == activeSession.usuarioId }
            }
            val query = filtroUsuarioQuery.trim()
            if (query.isEmpty()) return reservas
            val usuarioId = query.toIntOrNull() ?: return emptyList()
            return reservas.filter { it.usuarioId == usuarioId }
        }
}

class ParkingViewModel(
    private val repository: ParkingRepository = ParkingRepository(),
    private val sessionManager: SessionManager = RetrofitClient.sessionManager,
    loadOnInit: Boolean = true,
    private val customScope: CoroutineScope? = null
) : ViewModel() {

    constructor() : this(
        repository = ParkingRepository(),
        sessionManager = RetrofitClient.sessionManager,
        loadOnInit = true,
        customScope = null
    )

    private val activeScope: CoroutineScope
        get() = customScope ?: viewModelScope

    private val _uiState = MutableStateFlow(
        ParkingUiState(
            session = sessionManager.currentSession,
            selectedUsuarioId = sessionManager.usuarioId
        )
    )
    val uiState: StateFlow<ParkingUiState> = _uiState.asStateFlow()

    private var refreshJob: Job? = null

    init {
        activeScope.launch {
            sessionManager.session.collect { currentSession ->
                if (currentSession == null) {
                    refreshJob?.cancel()
                    _uiState.update { state ->
                        if (state.session == null) {
                            state
                        } else {
                            state.copy(
                                session = null,
                                estacionamientos = emptyList(),
                                niveles = emptyList(),
                                vehiculos = emptyList(),
                                reservas = emptyList(),
                                selectedNivelId = null,
                                selectedUsuarioId = null,
                                filtroUsuarioQuery = "",
                                isLoading = false,
                                isSubmitting = false,
                                ultimaReservaConsultada = null,
                                errorMessage = null,
                                successMessage = null
                            )
                        }
                    }
                } else {
                    _uiState.update { state ->
                        state.copy(
                            session = currentSession,
                            selectedUsuarioId = state.selectedUsuarioId ?: currentSession.usuarioId
                        )
                    }
                }
            }
        }

        if (loadOnInit && sessionManager.isAuthenticated) {
            cargarDatos()
        }
    }

    fun iniciarSesion(identifier: String, contrasena: String) {
        if (_uiState.value.isLoggingIn) return
        activeScope.launch {
            _uiState.update {
                it.copy(
                    isLoggingIn = true,
                    loginErrorMessage = null,
                    errorMessage = null,
                    successMessage = null
                )
            }
            var loginSucceeded = false
            try {
                when (val result = repository.iniciarSesion(identifier, contrasena)) {
                    is ApiResult.Success -> {
                        loginSucceeded = true
                        val newSession = result.data.toUserSession()
                        _uiState.update {
                            it.copy(
                                session = newSession,
                                selectedUsuarioId = newSession.usuarioId,
                                loginErrorMessage = null,
                                errorMessage = null
                            )
                        }
                    }
                    is ApiResult.Error -> {
                        _uiState.update {
                            it.copy(
                                session = null,
                                loginErrorMessage = result.message
                            )
                        }
                    }
                }
            } finally {
                _uiState.update { it.copy(isLoggingIn = false) }
            }

            if (loginSucceeded) {
                cargarDatos()
            }
        }
    }

    fun cerrarSesion() {
        refreshJob?.cancel()
        repository.cerrarSesion()
        _uiState.value = ParkingUiState()
    }

    fun cargarDatos() {
        if (!sessionManager.isAuthenticated) return
        refreshJob?.cancel()
        refreshJob = activeScope.launch {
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

        val unauthorized = listOf(estResult, nivResult, vehResult, resResult)
            .filterIsInstance<ApiResult.Error>()
            .firstOrNull { it.errorType == ApiErrorType.Unauthorized }

        if (unauthorized != null) {
            handleUnauthorized(unauthorized.message)
            return@coroutineScope
        }

        val errors = mutableListOf<String>()
        if (estResult is ApiResult.Error) errors.add("Estacionamientos: ${estResult.message}")
        if (nivResult is ApiResult.Error) errors.add("Niveles: ${nivResult.message}")
        if (vehResult is ApiResult.Error) errors.add("Vehículos: ${vehResult.message}")
        if (resResult is ApiResult.Error) errors.add("Reservas: ${resResult.message}")

        _uiState.update { current ->
            val updatedVehiculos = (vehResult as? ApiResult.Success)?.data ?: current.vehiculos
            val resolvedUsuarioId = current.selectedUsuarioId
                ?: current.session?.usuarioId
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
        val activeSession = sessionManager.currentSession ?: return
        if (_uiState.value.isSubmitting) return
        val effectiveUsuarioId = if (activeSession.isAdmin) usuarioId else activeSession.usuarioId

        activeScope.launch {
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
                    usuarioId = effectiveUsuarioId
                )
                when (val createResult = repository.crearReserva(nuevaReserva)) {
                    is ApiResult.Success -> {
                        val creada = createResult.data
                        val consultada = if (creada.reservacionId > 0) {
                            when (val queryResult = repository.obtenerReserva(creada.reservacionId)) {
                                is ApiResult.Success -> queryResult.data
                                is ApiResult.Error -> {
                                    if (queryResult.errorType == ApiErrorType.Unauthorized) {
                                        handleUnauthorized(queryResult.message)
                                        return@launch
                                    }
                                    creada
                                }
                            }
                        } else {
                            creada
                        }
                        _uiState.update {
                            it.copy(
                                selectedUsuarioId = effectiveUsuarioId,
                                ultimaReservaConsultada = consultada,
                                successMessage = "¡Reserva #${consultada.reservacionId} creada con éxito!"
                            )
                        }
                        refreshData(preserveMessages = true)
                    }
                    is ApiResult.Error -> handleMutationError(createResult)
                }
            } finally {
                _uiState.update { it.copy(isSubmitting = false) }
            }
        }
    }

    fun consultarReserva(reservacionId: Int) {
        if (!sessionManager.isAuthenticated || _uiState.value.isSubmitting) return
        activeScope.launch {
            _uiState.update { it.copy(isSubmitting = true, errorMessage = null) }
            try {
                when (val result = repository.obtenerReserva(reservacionId)) {
                    is ApiResult.Success -> {
                        _uiState.update { it.copy(ultimaReservaConsultada = result.data) }
                    }
                    is ApiResult.Error -> handleMutationError(result)
                }
            } finally {
                _uiState.update { it.copy(isSubmitting = false) }
            }
        }
    }

    fun actualizarReserva(reservacionId: Int, nuevoEstacionamientoId: Int, usuarioId: Int) {
        val activeSession = sessionManager.currentSession ?: return
        if (_uiState.value.isSubmitting) return
        val effectiveUsuarioId = if (activeSession.isAdmin) usuarioId else activeSession.usuarioId

        activeScope.launch {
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
                    usuarioId = effectiveUsuarioId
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
                    is ApiResult.Error -> handleMutationError(result)
                }
            } finally {
                _uiState.update { it.copy(isSubmitting = false) }
            }
        }
    }

    fun cancelarReserva(reservacionId: Int) {
        if (!sessionManager.isAuthenticated || _uiState.value.isSubmitting) return
        activeScope.launch {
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
                    is ApiResult.Error -> handleMutationError(result)
                }
            } finally {
                _uiState.update { it.copy(isSubmitting = false) }
            }
        }
    }

    private suspend fun handleMutationError(error: ApiResult.Error) {
        when (error.errorType) {
            ApiErrorType.Unauthorized -> handleUnauthorized(error.message)
            ApiErrorType.Conflict -> {
                _uiState.update { it.copy(errorMessage = error.message) }
                refreshData(preserveMessages = true)
            }
            else -> {
                _uiState.update { it.copy(errorMessage = error.message) }
            }
        }
    }

    private fun handleUnauthorized(message: String) {
        refreshJob?.cancel()
        sessionManager.clearSession()
        _uiState.value = ParkingUiState(
            session = null,
            loginErrorMessage = message
        )
    }

    fun seleccionarNivel(nivelId: Int?) {
        _uiState.update { it.copy(selectedNivelId = nivelId) }
    }

    fun actualizarFiltroUsuario(query: String) {
        if (!_uiState.value.isAdmin) return
        val sanitized = query.filter { it.isDigit() }
        _uiState.update { it.copy(filtroUsuarioQuery = sanitized) }
    }

    fun limpiarReservaConsultada() {
        _uiState.update { it.copy(ultimaReservaConsultada = null) }
    }

    fun limpiarMensajes() {
        _uiState.update {
            it.copy(
                loginErrorMessage = null,
                errorMessage = null,
                successMessage = null
            )
        }
    }
}
