package com.up.android.ui

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.up.android.data.model.EstacionamientoDto
import com.up.android.data.model.NiveleDto
import com.up.android.data.model.ReservacioneDto
import com.up.android.data.model.VehiculoDto
import com.up.android.ui.theme.UPAndroidTheme
import com.up.android.ui.viewmodel.ParkingUiState
import com.up.android.ui.viewmodel.ParkingViewModel

class MainActivity : ComponentActivity() {
    private val viewModel: ParkingViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            UPAndroidTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = Color(0xFFF5F5F5)
                ) {
                    MainScreen(viewModel = viewModel)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(viewModel: ParkingViewModel) {
    val uiState by viewModel.uiState.collectAsState()
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(if (selectedTab == 0) "Estacionamientos Disponibles" else "Reservas")
                },
                actions = {
                    IconButton(
                        onClick = { viewModel.cargarDatos() },
                        enabled = !uiState.isLoading && !uiState.isSubmitting
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = "Actualizar")
                    }
                }
            )
        },
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    icon = { Icon(Icons.Default.CheckCircle, contentDescription = "Disponibilidad") },
                    label = { Text("Disponibilidad") },
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 }
                )
                NavigationBarItem(
                    icon = { Icon(Icons.AutoMirrored.Filled.List, contentDescription = "Reservas") },
                    label = { Text("Reservas") },
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 }
                )
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (uiState.isSubmitting) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }

            uiState.errorMessage?.let { error ->
                StatusBanner(
                    message = error,
                    containerColor = Color(0xFFFFCDD2),
                    contentColor = Color(0xFFB71C1C),
                    onDismiss = { viewModel.limpiarMensajes() }
                )
            }

            uiState.successMessage?.let { success ->
                StatusBanner(
                    message = success,
                    containerColor = Color(0xFFC8E6C9),
                    contentColor = Color(0xFF1B5E20),
                    onDismiss = { viewModel.limpiarMensajes() }
                )
            }

            if (uiState.isLoading && uiState.estacionamientos.isEmpty() && uiState.reservas.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            } else {
                when (selectedTab) {
                    0 -> DisponibilidadScreen(
                        uiState = uiState,
                        onSelectNivel = viewModel::seleccionarNivel,
                        onConfirmReserva = viewModel::crearReserva
                    )
                    1 -> ReservasScreen(
                        uiState = uiState,
                        onFiltroUsuarioChange = viewModel::actualizarFiltroUsuario,
                        onConsultarReserva = viewModel::consultarReserva,
                        onActualizarReserva = viewModel::actualizarReserva,
                        onCancelarReserva = viewModel::cancelarReserva
                    )
                }
            }
        }
    }

    uiState.ultimaReservaConsultada?.let { reserva ->
        ReservaDetalleDialog(
            reserva = reserva,
            estacionamientos = uiState.estacionamientos,
            niveles = uiState.niveles,
            onDismiss = { viewModel.limpiarReservaConsultada() }
        )
    }
}

@Composable
private fun StatusBanner(
    message: String,
    containerColor: Color,
    contentColor: Color,
    onDismiss: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = containerColor),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = message,
                color = contentColor,
                modifier = Modifier.weight(1f)
            )
            TextButton(onClick = onDismiss) {
                Text("Cerrar")
            }
        }
    }
}

@Composable
fun DisponibilidadScreen(
    uiState: ParkingUiState,
    onSelectNivel: (Int?) -> Unit,
    onConfirmReserva: (estacionamientoId: Int, usuarioId: Int) -> Unit
) {
    val disponibles = uiState.estacionamientosDisponibles
    var selectedEstacionamiento by remember { mutableStateOf<EstacionamientoDto?>(null) }

    Column(modifier = Modifier.fillMaxSize()) {
        if (uiState.niveles.isNotEmpty()) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item(key = "all") {
                    FilterChip(
                        selected = uiState.selectedNivelId == null,
                        onClick = { onSelectNivel(null) },
                        label = { Text("Todos los niveles") }
                    )
                }
                items(uiState.niveles, key = { it.nivelId }) { nivel ->
                    FilterChip(
                        selected = uiState.selectedNivelId == nivel.nivelId,
                        onClick = { onSelectNivel(nivel.nivelId) },
                        label = { Text(nivel.nombre ?: "Nivel ${nivel.nivelId}") }
                    )
                }
            }
        }

        if (disponibles.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "No hay estacionamientos disponibles",
                    fontSize = 16.sp,
                    color = Color.Gray
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(disponibles, key = { it.estacionamientoId }) { estacionamiento ->
                    val nivel = uiState.niveles.find { it.nivelId == estacionamiento.nivelId }
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = "Estacionamiento #${estacionamiento.estacionamientoId}",
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Nivel: ${nivel?.nombre ?: "Nivel ${estacionamiento.nivelId}"} (Capacidad: ${nivel?.capacidad ?: "N/D"})"
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Estado: Disponible",
                                color = Color(0xFF2E7D32),
                                fontWeight = FontWeight.SemiBold
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Button(
                                onClick = { selectedEstacionamiento = estacionamiento },
                                enabled = !uiState.isSubmitting,
                                modifier = Modifier.align(Alignment.End)
                            ) {
                                Text("Reservar")
                            }
                        }
                    }
                }
            }
        }
    }

    selectedEstacionamiento?.let { est ->
        ReservarDialog(
            estacionamiento = est,
            vehiculos = uiState.vehiculos,
            defaultUsuarioId = uiState.selectedUsuarioId ?: 3,
            isSubmitting = uiState.isSubmitting,
            onConfirm = { usuarioId ->
                onConfirmReserva(est.estacionamientoId, usuarioId)
                selectedEstacionamiento = null
            },
            onDismiss = { selectedEstacionamiento = null }
        )
    }
}

@Composable
fun ReservarDialog(
    estacionamiento: EstacionamientoDto,
    vehiculos: List<VehiculoDto>,
    defaultUsuarioId: Int,
    isSubmitting: Boolean,
    onConfirm: (usuarioId: Int) -> Unit,
    onDismiss: () -> Unit
) {
    var selectedUsuarioId by remember(vehiculos, defaultUsuarioId) {
        mutableIntStateOf(
            vehiculos.firstOrNull { it.propietarioId == defaultUsuarioId }?.propietarioId
                ?: vehiculos.firstOrNull()?.propietarioId
                ?: defaultUsuarioId
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Confirmar Reserva") },
        text = {
            Column {
                Text("¿Deseas reservar el estacionamiento #${estacionamiento.estacionamientoId}?")
                Spacer(modifier = Modifier.height(12.dp))
                if (vehiculos.isNotEmpty()) {
                    Text(
                        text = "Selecciona vehículo / usuario:",
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    vehiculos.take(5).forEach { vehiculo ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { selectedUsuarioId = vehiculo.propietarioId }
                                .padding(vertical = 2.dp)
                        ) {
                            RadioButton(
                                selected = selectedUsuarioId == vehiculo.propietarioId,
                                onClick = { selectedUsuarioId = vehiculo.propietarioId }
                            )
                            Text(
                                text = "Placa ${vehiculo.placa} (Usuario #${vehiculo.propietarioId})",
                                fontSize = 14.sp
                            )
                        }
                    }
                } else {
                    Text(
                        text = "Usuario ID: $selectedUsuarioId",
                        fontSize = 14.sp,
                        color = Color.DarkGray
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(selectedUsuarioId) },
                enabled = !isSubmitting
            ) {
                Text("Confirmar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar")
            }
        }
    )
}

@Composable
fun ReservasScreen(
    uiState: ParkingUiState,
    onFiltroUsuarioChange: (String) -> Unit,
    onConsultarReserva: (Int) -> Unit,
    onActualizarReserva: (reservacionId: Int, nuevoEstacionamientoId: Int, usuarioId: Int) -> Unit,
    onCancelarReserva: (Int) -> Unit
) {
    val reservas = uiState.reservasVisibles
    var reservaACancelar by remember { mutableStateOf<ReservacioneDto?>(null) }
    var reservaAActualizar by remember { mutableStateOf<ReservacioneDto?>(null) }

    Column(modifier = Modifier.fillMaxSize()) {
        OutlinedTextField(
            value = uiState.filtroUsuarioQuery,
            onValueChange = onFiltroUsuarioChange,
            label = { Text("Filtrar por ID de usuario") },
            placeholder = { Text("Ej: 3 (vacío = todos)") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            trailingIcon = {
                if (uiState.filtroUsuarioQuery.isNotEmpty()) {
                    IconButton(onClick = { onFiltroUsuarioChange("") }) {
                        Icon(Icons.Default.Clear, contentDescription = "Limpiar filtro")
                    }
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
        )

        if (reservas.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                val emptyText = if (uiState.filtroUsuarioQuery.isNotBlank()) {
                    "No hay reservas para el usuario #${uiState.filtroUsuarioQuery}"
                } else {
                    "No hay reservas registradas"
                }
                Text(
                    text = emptyText,
                    fontSize = 16.sp,
                    color = Color.Gray
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(reservas, key = { it.reservacionId }) { reserva ->
                    val estacionamiento = uiState.estacionamientos.find {
                        it.estacionamientoId == reserva.estacionamientoId
                    }
                    val nivel = estacionamiento?.let { est ->
                        uiState.niveles.find { it.nivelId == est.nivelId }
                    }

                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = "Reserva #${reserva.reservacionId}",
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(text = "Estacionamiento: #${reserva.estacionamientoId}")
                            if (nivel != null) {
                                Text(text = "Ubicación: ${nivel.nombre ?: "Nivel ${nivel.nivelId}"}")
                            }
                            Text(text = "Usuario ID: ${reserva.usuarioId}")
                            Spacer(modifier = Modifier.height(12.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End
                            ) {
                                TextButton(
                                    onClick = { onConsultarReserva(reserva.reservacionId) },
                                    enabled = !uiState.isSubmitting
                                ) {
                                    Text("Consultar")
                                }
                                if (uiState.estacionamientosDisponibles.isNotEmpty()) {
                                    Spacer(modifier = Modifier.width(4.dp))
                                    OutlinedButton(
                                        onClick = { reservaAActualizar = reserva },
                                        enabled = !uiState.isSubmitting
                                    ) {
                                        Text("Cambiar")
                                    }
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Button(
                                    onClick = { reservaACancelar = reserva },
                                    enabled = !uiState.isSubmitting,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Color(0xFFD32F2F)
                                    )
                                ) {
                                    Text("Cancelar", color = Color.White)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    reservaACancelar?.let { reserva ->
        AlertDialog(
            onDismissRequest = { reservaACancelar = null },
            title = { Text("Cancelar Reserva") },
            text = {
                Text("¿Seguro que deseas cancelar la reserva #${reserva.reservacionId} del estacionamiento #${reserva.estacionamientoId}?")
            },
            confirmButton = {
                Button(
                    onClick = {
                        onCancelarReserva(reserva.reservacionId)
                        reservaACancelar = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD32F2F))
                ) {
                    Text("Sí, cancelar", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { reservaACancelar = null }) {
                    Text("Volver")
                }
            }
        )
    }

    reservaAActualizar?.let { reserva ->
        CambiarEstacionamientoDialog(
            reserva = reserva,
            disponibles = uiState.estacionamientosDisponibles,
            niveles = uiState.niveles,
            onConfirm = { nuevoEstacionamientoId ->
                onActualizarReserva(reserva.reservacionId, nuevoEstacionamientoId, reserva.usuarioId)
                reservaAActualizar = null
            },
            onDismiss = { reservaAActualizar = null }
        )
    }
}

@Composable
private fun CambiarEstacionamientoDialog(
    reserva: ReservacioneDto,
    disponibles: List<EstacionamientoDto>,
    niveles: List<NiveleDto>,
    onConfirm: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    var selectedEstId by remember(disponibles) {
        mutableIntStateOf(disponibles.first().estacionamientoId)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Cambiar Estacionamiento (Reserva #${reserva.reservacionId})") },
        text = {
            Column {
                disponibles.take(6).forEach { est ->
                    val nivelNombre = niveles.find { it.nivelId == est.nivelId }?.nombre
                        ?: "Nivel ${est.nivelId}"
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { selectedEstId = est.estacionamientoId }
                            .padding(vertical = 2.dp)
                    ) {
                        RadioButton(
                            selected = selectedEstId == est.estacionamientoId,
                            onClick = { selectedEstId = est.estacionamientoId }
                        )
                        Text(text = "#${est.estacionamientoId} ($nivelNombre)")
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = { onConfirm(selectedEstId) }) {
                Text("Actualizar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar")
            }
        }
    )
}

@Composable
private fun ReservaDetalleDialog(
    reserva: ReservacioneDto,
    estacionamientos: List<EstacionamientoDto>,
    niveles: List<NiveleDto>,
    onDismiss: () -> Unit
) {
    val estacionamiento = estacionamientos.find { it.estacionamientoId == reserva.estacionamientoId }
    val nivel = estacionamiento?.let { est -> niveles.find { it.nivelId == est.nivelId } }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Detalle de Reserva #${reserva.reservacionId}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Reserva ID: ${reserva.reservacionId}")
                Text("Estacionamiento ID: ${reserva.estacionamientoId}")
                if (nivel != null) {
                    Text("Nivel: ${nivel.nombre ?: "Nivel ${nivel.nivelId}"}")
                }
                Text("Usuario ID: ${reserva.usuarioId}")
            }
        },
        confirmButton = {
            Button(onClick = onDismiss) {
                Text("Aceptar")
            }
        }
    )
}
