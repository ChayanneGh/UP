package com.up.android.ui

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.up.android.R
import com.up.android.data.model.EstacionamientoDto
import com.up.android.data.model.NiveleDto
import com.up.android.data.model.ReservacioneDto
import com.up.android.data.model.UserSession
import com.up.android.data.model.VehiculoDto
import com.up.android.ui.theme.UPAndroidTheme
import com.up.android.ui.theme.UpElectricBlue
import com.up.android.ui.theme.UpPureWhite
import com.up.android.ui.theme.UpTechnicalCodeStyle
import com.up.android.ui.theme.UpTechnicalLabelStyle
import com.up.android.ui.theme.UpTheme
import com.up.android.ui.viewmodel.ParkingUiState
import com.up.android.ui.viewmodel.ParkingViewModel

private const val PREFS_NAME = "up_brand_prefs"
private const val KEY_THEME_MODE = "theme_mode"
private const val THEME_SYSTEM = 0
private const val THEME_LIGHT = 1
private const val THEME_DARK = 2

class MainActivity : ComponentActivity() {
    private val viewModel: ParkingViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val savedThemeMode = prefs.getInt(KEY_THEME_MODE, THEME_SYSTEM)

        setContent {
            var themeMode by rememberSaveable { mutableIntStateOf(savedThemeMode) }
            val systemDark = isSystemInDarkTheme()
            val isDarkTheme = when (themeMode) {
                THEME_LIGHT -> false
                THEME_DARK -> true
                else -> systemDark
            }

            UPAndroidTheme(darkTheme = isDarkTheme) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    MainScreen(
                        viewModel = viewModel,
                        isDarkTheme = isDarkTheme,
                        onToggleTheme = {
                            val nextMode = if (isDarkTheme) THEME_LIGHT else THEME_DARK
                            themeMode = nextMode
                            prefs.edit().putInt(KEY_THEME_MODE, nextMode).apply()
                        }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
    viewModel: ParkingViewModel,
    isDarkTheme: Boolean = false,
    onToggleTheme: () -> Unit = {}
) {
    val uiState by viewModel.uiState.collectAsState()
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }

    LaunchedEffect(uiState.isAuthenticated) {
        if (!uiState.isAuthenticated) {
            selectedTab = 0
        }
    }

    val activeSession = uiState.session
    if (!uiState.isAuthenticated || activeSession == null) {
        LoginScreen(
            isLoggingIn = uiState.isLoggingIn,
            errorMessage = uiState.loginErrorMessage,
            isDarkTheme = isDarkTheme,
            onToggleTheme = onToggleTheme,
            onDismissError = viewModel::limpiarMensajes,
            onLogin = viewModel::iniciarSesion
        )
        return
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Column {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = UpTheme.colors.topBarContainer,
                        titleContentColor = UpTheme.colors.onTopBarContainer,
                        actionIconContentColor = UpTheme.colors.onTopBarContainer
                    ),
                    title = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Image(
                                painter = painterResource(R.drawable.ic_up_isotipo),
                                contentDescription = "Logo Ultimate Parking",
                                modifier = Modifier.size(34.dp)
                            )
                            Column {
                                Text(
                                    text = "Ultimate Parking",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = UpTheme.colors.onTopBarContainer,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${activeSession.nombre} · ${activeSession.rol}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = UpTheme.colors.onTopBarContainer.copy(alpha = 0.78f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    },
                    actions = {
                        IconButton(onClick = onToggleTheme) {
                            Icon(
                                painter = painterResource(
                                    if (isDarkTheme) R.drawable.ic_sun else R.drawable.ic_moon
                                ),
                                contentDescription = if (isDarkTheme) {
                                    "Cambiar a modo claro"
                                } else {
                                    "Cambiar a modo oscuro"
                                },
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        IconButton(
                            onClick = { viewModel.cargarDatos() },
                            enabled = !uiState.isLoading && !uiState.isSubmitting
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_refresh),
                                contentDescription = "Actualizar",
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        TextButton(
                            onClick = { viewModel.cerrarSesion() },
                            colors = ButtonDefaults.textButtonColors(
                                contentColor = UpTheme.colors.onTopBarContainer
                            ),
                            modifier = Modifier.testTag("logout_button")
                        ) {
                            Text("Salir", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                )
                if (isDarkTheme) {
                    HorizontalDivider(
                        thickness = 1.dp,
                        color = UpTheme.colors.cardBorder
                    )
                }
            }
        },
        bottomBar = {
            Column {
                HorizontalDivider(
                    thickness = 1.dp,
                    color = UpTheme.colors.cardBorder
                )
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface,
                    tonalElevation = 0.dp
                ) {
                    val navItemColors = NavigationBarItemDefaults.colors(
                        selectedIconColor = UpTheme.colors.accentText,
                        selectedTextColor = UpTheme.colors.accentText,
                        indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    NavigationBarItem(
                        icon = {
                            Icon(
                                painter = painterResource(R.drawable.ic_nav_parking),
                                contentDescription = "Disponibilidad",
                                modifier = Modifier.size(22.dp)
                            )
                        },
                        label = {
                            Text(
                                text = "Disponibilidad",
                                style = MaterialTheme.typography.labelMedium
                            )
                        },
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        colors = navItemColors
                    )
                    NavigationBarItem(
                        icon = {
                            Icon(
                                painter = painterResource(R.drawable.ic_nav_ticket),
                                contentDescription = "Reservas",
                                modifier = Modifier.size(22.dp)
                            )
                        },
                        label = {
                            Text(
                                text = "Reservas",
                                style = MaterialTheme.typography.labelMedium
                            )
                        },
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        colors = navItemColors
                    )
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (uiState.isSubmitting) {
                LinearProgressIndicator(
                    modifier = Modifier.fillMaxWidth(),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                )
            }

            uiState.errorMessage?.let { error ->
                StatusBanner(
                    message = error,
                    iconRes = R.drawable.ic_alert_circle,
                    containerColor = UpTheme.colors.dangerContainer,
                    contentColor = UpTheme.colors.onDangerContainer,
                    borderColor = UpTheme.colors.danger.copy(alpha = 0.45f),
                    modifier = Modifier.testTag("status_error_banner"),
                    onDismiss = { viewModel.limpiarMensajes() }
                )
            }

            uiState.successMessage?.let { success ->
                StatusBanner(
                    message = success,
                    iconRes = R.drawable.ic_check_circle,
                    containerColor = UpTheme.colors.successContainer,
                    contentColor = UpTheme.colors.onSuccessContainer,
                    borderColor = UpTheme.colors.success.copy(alpha = 0.45f),
                    modifier = Modifier.testTag("status_success_banner"),
                    onDismiss = { viewModel.limpiarMensajes() }
                )
            }

            if (uiState.isLoading && uiState.estacionamientos.isEmpty() && uiState.reservas.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                        Text(
                            text = "Cargando espacios...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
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
    @DrawableRes iconRes: Int,
    containerColor: Color,
    contentColor: Color,
    borderColor: Color,
    modifier: Modifier = Modifier,
    onDismiss: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        border = BorderStroke(1.dp, borderColor),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = message,
                color = contentColor,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.weight(1f)
            )
            TextButton(
                onClick = onDismiss,
                colors = ButtonDefaults.textButtonColors(contentColor = contentColor)
            ) {
                Text("Cerrar", style = MaterialTheme.typography.labelLarge)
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
        AvailabilitySummaryBar(availableCount = disponibles.size)

        if (uiState.niveles.isNotEmpty()) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item(key = "all") {
                    LevelFilterChip(
                        selected = uiState.selectedNivelId == null,
                        label = "Todos los niveles",
                        onClick = { onSelectNivel(null) }
                    )
                }
                items(uiState.niveles, key = { it.nivelId }) { nivel ->
                    LevelFilterChip(
                        selected = uiState.selectedNivelId == nivel.nivelId,
                        label = nivel.nombre ?: "Nivel ${nivel.nivelId}",
                        onClick = { onSelectNivel(nivel.nivelId) }
                    )
                }
            }
        }

        if (disponibles.isEmpty()) {
            EmptyStateView(
                iconRes = R.drawable.ic_nav_parking,
                title = "No hay espacios disponibles",
                subtitle = "Intenta seleccionar otro nivel o actualiza la lista."
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(disponibles, key = { it.estacionamientoId }) { estacionamiento ->
                    val nivel = uiState.niveles.find { it.nivelId == estacionamiento.nivelId }
                    ParkingSpotCard(
                        estacionamiento = estacionamiento,
                        nivel = nivel,
                        isSubmitting = uiState.isSubmitting,
                        onReserveClick = { selectedEstacionamiento = estacionamiento }
                    )
                }
            }
        }
    }

    selectedEstacionamiento?.let { est ->
        val currentSession = uiState.session
        ReservarDialog(
            estacionamiento = est,
            session = currentSession,
            isAdmin = uiState.isAdmin,
            vehiculos = uiState.vehiculosVisibles,
            defaultUsuarioId = currentSession?.usuarioId ?: uiState.selectedUsuarioId ?: 0,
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
private fun AvailabilitySummaryBar(availableCount: Int) {
    val (accentColor, containerColor, textColor, label) = when {
        availableCount == 0 -> Quadruple(
            UpTheme.colors.danger,
            UpTheme.colors.dangerContainer,
            UpTheme.colors.onDangerContainer,
            "Sin espacios disponibles"
        )
        availableCount <= 3 -> Quadruple(
            UpTheme.colors.warning,
            UpTheme.colors.warningContainer,
            UpTheme.colors.onWarningContainer,
            "Últimos $availableCount espacios disponibles"
        )
        else -> Quadruple(
            UpTheme.colors.success,
            UpTheme.colors.successContainer,
            UpTheme.colors.onSuccessContainer,
            "$availableCount espacios disponibles"
        )
    }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = containerColor,
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.35f)),
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 6.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(accentColor)
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.titleSmall,
                    color = textColor
                )
            }
            UpBrandBadge()
        }
    }
}

private data class Quadruple<A, B, C, D>(
    val first: A,
    val second: B,
    val third: C,
    val fourth: D
)

@Composable
private fun UpBrandBadge() {
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = UpElectricBlue
    ) {
        Text(
            text = "UP",
            style = UpTechnicalLabelStyle,
            fontWeight = FontWeight.Bold,
            color = UpPureWhite,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}

@Composable
private fun LevelFilterChip(
    selected: Boolean,
    label: String,
    onClick: () -> Unit
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        shape = RoundedCornerShape(8.dp),
        leadingIcon = {
            Icon(
                painter = painterResource(R.drawable.ic_layers),
                contentDescription = null,
                modifier = Modifier.size(16.dp)
            )
        },
        label = {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge
            )
        },
        colors = FilterChipDefaults.filterChipColors(
            containerColor = MaterialTheme.colorScheme.surface,
            labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
            iconColor = MaterialTheme.colorScheme.onSurfaceVariant,
            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
            selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimaryContainer
        ),
        border = FilterChipDefaults.filterChipBorder(
            enabled = true,
            selected = selected,
            borderColor = UpTheme.colors.cardBorder,
            selectedBorderColor = MaterialTheme.colorScheme.primary
        )
    )
}

@Composable
private fun ParkingSpotCard(
    estacionamiento: EstacionamientoDto,
    nivel: NiveleDto?,
    isSubmitting: Boolean,
    onReserveClick: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, UpTheme.colors.cardBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.size(40.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                painter = painterResource(R.drawable.ic_nav_parking),
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "PLAZA #${estacionamiento.estacionamientoId}",
                            style = UpTechnicalCodeStyle,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_layers),
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "${nivel?.nombre ?: "Nivel ${estacionamiento.nivelId}"} · Cap. ${nivel?.capacidad ?: "N/D"}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                StatusPill(
                    text = "Disponible",
                    iconRes = R.drawable.ic_check_circle,
                    containerColor = UpTheme.colors.successContainer,
                    contentColor = UpTheme.colors.onSuccessContainer
                )
            }

            Spacer(modifier = Modifier.height(14.dp))
            HorizontalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                Button(
                    onClick = onReserveClick,
                    enabled = !isSubmitting,
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                ) {
                    Text(
                        text = "Reservar espacio",
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}

@Composable
private fun StatusPill(
    text: String,
    @DrawableRes iconRes: Int,
    containerColor: Color,
    contentColor: Color
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = containerColor
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = text,
                style = MaterialTheme.typography.labelMedium,
                color = contentColor
            )
        }
    }
}

@Composable
fun ReservarDialog(
    estacionamiento: EstacionamientoDto,
    session: UserSession?,
    isAdmin: Boolean,
    vehiculos: List<VehiculoDto>,
    defaultUsuarioId: Int,
    isSubmitting: Boolean,
    onConfirm: (usuarioId: Int) -> Unit,
    onDismiss: () -> Unit
) {
    var selectedUsuarioId by remember(vehiculos, defaultUsuarioId, isAdmin, session) {
        mutableIntStateOf(
            if (isAdmin) {
                vehiculos.firstOrNull { it.propietarioId == defaultUsuarioId }?.propietarioId
                    ?: vehiculos.firstOrNull()?.propietarioId
                    ?: defaultUsuarioId
            } else {
                session?.usuarioId ?: defaultUsuarioId
            }
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(16.dp),
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                UpBrandBadge()
                Text(
                    text = "Confirmar reserva",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Vas a reservar el espacio #${estacionamiento.estacionamientoId}.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (isAdmin && vehiculos.isNotEmpty()) {
                    Text(
                        text = "Selecciona vehículo / usuario:",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    vehiculos.take(5).forEach { vehiculo ->
                        val isSelected = selectedUsuarioId == vehiculo.propietarioId
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                            } else {
                                MaterialTheme.colorScheme.background
                            },
                            border = BorderStroke(
                                1.dp,
                                if (isSelected) MaterialTheme.colorScheme.primary else UpTheme.colors.cardBorder
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { selectedUsuarioId = vehiculo.propietarioId }
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                            ) {
                                RadioButton(
                                    selected = isSelected,
                                    onClick = { selectedUsuarioId = vehiculo.propietarioId }
                                )
                                Icon(
                                    painter = painterResource(R.drawable.ic_car),
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column {
                                    Text(
                                        text = vehiculo.placa,
                                        style = UpTechnicalCodeStyle,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "Usuario #${vehiculo.propietarioId}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                } else {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_user),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = if (session != null) {
                                "${session.nombre} (#${session.usuarioId})"
                            } else {
                                "Usuario #$selectedUsuarioId"
                            },
                            style = UpTechnicalCodeStyle,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    if (vehiculos.isNotEmpty()) {
                        Text(
                            text = "Vehículo: ${vehiculos.first().placa}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val targetId = if (isAdmin) selectedUsuarioId else (session?.usuarioId ?: selectedUsuarioId)
                    onConfirm(targetId)
                },
                enabled = !isSubmitting,
                shape = RoundedCornerShape(8.dp)
            ) {
                Text("Confirmar", style = MaterialTheme.typography.labelLarge)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                colors = ButtonDefaults.textButtonColors(contentColor = UpTheme.colors.accentText)
            ) {
                Text("Cancelar", style = MaterialTheme.typography.labelLarge)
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
        if (uiState.isAdmin) {
            OutlinedTextField(
                value = uiState.filtroUsuarioQuery,
                onValueChange = onFiltroUsuarioChange,
                label = { Text("Filtrar por ID de usuario") },
                placeholder = { Text("Ej: 3 (vacío = todos)") },
                singleLine = true,
                shape = RoundedCornerShape(8.dp),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                leadingIcon = {
                    Icon(
                        painter = painterResource(R.drawable.ic_search),
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                },
                trailingIcon = {
                    if (uiState.filtroUsuarioQuery.isNotEmpty()) {
                        IconButton(onClick = { onFiltroUsuarioChange("") }) {
                            Icon(
                                painter = painterResource(R.drawable.ic_close),
                                contentDescription = "Limpiar filtro",
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = UpTheme.colors.cardBorder
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp)
                    .testTag("admin_user_filter")
            )
        }

        if (reservas.isEmpty()) {
            val emptyText = if (uiState.filtroUsuarioQuery.isNotBlank()) {
                "No hay reservas para el usuario #${uiState.filtroUsuarioQuery}"
            } else {
                "No hay reservas registradas"
            }
            EmptyStateView(
                iconRes = R.drawable.ic_nav_ticket,
                title = emptyText,
                subtitle = "Cuando reserves un espacio, tu ticket aparecerá aquí."
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(reservas, key = { it.reservacionId }) { reserva ->
                    val estacionamiento = uiState.estacionamientos.find {
                        it.estacionamientoId == reserva.estacionamientoId
                    }
                    val nivel = estacionamiento?.let { est ->
                        uiState.niveles.find { it.nivelId == est.nivelId }
                    }

                    ReservationTicketCard(
                        reserva = reserva,
                        nivel = nivel,
                        canChangeSpot = uiState.estacionamientosDisponibles.isNotEmpty(),
                        isSubmitting = uiState.isSubmitting,
                        onConsultar = { onConsultarReserva(reserva.reservacionId) },
                        onCambiar = { reservaAActualizar = reserva },
                        onCancelar = { reservaACancelar = reserva }
                    )
                }
            }
        }
    }

    reservaACancelar?.let { reserva ->
        AlertDialog(
            onDismissRequest = { reservaACancelar = null },
            shape = RoundedCornerShape(16.dp),
            containerColor = MaterialTheme.colorScheme.surface,
            title = {
                Text(
                    text = "Cancelar reserva",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
            },
            text = {
                Text(
                    text = "¿Seguro que deseas cancelar el ticket #${reserva.reservacionId} del espacio #${reserva.estacionamientoId}?",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onCancelarReserva(reserva.reservacionId)
                        reservaACancelar = null
                    },
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = UpTheme.colors.danger,
                        contentColor = UpPureWhite
                    )
                ) {
                    Text("Sí, cancelar", style = MaterialTheme.typography.labelLarge)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { reservaACancelar = null },
                    colors = ButtonDefaults.textButtonColors(contentColor = UpTheme.colors.accentText)
                ) {
                    Text("Volver", style = MaterialTheme.typography.labelLarge)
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
                val targetUsuarioId = if (uiState.isAdmin) {
                    reserva.usuarioId
                } else {
                    uiState.session?.usuarioId ?: reserva.usuarioId
                }
                onActualizarReserva(reserva.reservacionId, nuevoEstacionamientoId, targetUsuarioId)
                reservaAActualizar = null
            },
            onDismiss = { reservaAActualizar = null }
        )
    }
}

@Composable
private fun ReservationTicketCard(
    reserva: ReservacioneDto,
    nivel: NiveleDto?,
    canChangeSpot: Boolean,
    isSubmitting: Boolean,
    onConsultar: () -> Unit,
    onCambiar: () -> Unit,
    onCancelar: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, UpTheme.colors.cardBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    UpBrandBadge()
                    Text(
                        text = "TICKET #${reserva.reservacionId}",
                        style = UpTechnicalCodeStyle,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                StatusPill(
                    text = "Ticket activo",
                    iconRes = R.drawable.ic_check_circle,
                    containerColor = UpTheme.colors.successContainer,
                    contentColor = UpTheme.colors.onSuccessContainer
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_nav_parking),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = buildString {
                        append("Espacio #${reserva.estacionamientoId}")
                        if (nivel != null) {
                            append(" · ${nivel.nombre ?: "Nivel ${nivel.nivelId}"}")
                        }
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_user),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "Usuario #${reserva.usuarioId}",
                    style = UpTechnicalLabelStyle,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(14.dp))
            HorizontalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(modifier = Modifier.height(10.dp))

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onConsultar,
                    enabled = !isSubmitting,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, UpTheme.colors.cardBorder),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = UpTheme.colors.accentText
                    ),
                    contentPadding = PaddingValues(vertical = 10.dp)
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_eye),
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Consultar", style = MaterialTheme.typography.labelLarge)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (canChangeSpot) {
                        OutlinedButton(
                            onClick = onCambiar,
                            enabled = !isSubmitting,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, UpTheme.colors.cardBorder),
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = MaterialTheme.colorScheme.onSurface
                            ),
                            contentPadding = PaddingValues(vertical = 10.dp)
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_swap),
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Cambiar", style = MaterialTheme.typography.labelLarge)
                        }
                    }

                    Button(
                        onClick = onCancelar,
                        enabled = !isSubmitting,
                        modifier = if (canChangeSpot) Modifier.weight(1f) else Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = UpTheme.colors.danger,
                            contentColor = UpPureWhite
                        ),
                        contentPadding = PaddingValues(vertical = 10.dp)
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_cancel),
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Cancelar", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyStateView(
    @DrawableRes iconRes: Int,
    title: String,
    subtitle: String
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.size(56.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        painter = painterResource(iconRes),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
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
        shape = RoundedCornerShape(16.dp),
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Text(
                text = "Cambiar espacio · #${reserva.reservacionId}",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                disponibles.take(6).forEach { est ->
                    val nivelNombre = niveles.find { it.nivelId == est.nivelId }?.nombre
                        ?: "Nivel ${est.nivelId}"
                    val isSelected = selectedEstId == est.estacionamientoId
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                        } else {
                            MaterialTheme.colorScheme.background
                        },
                        border = BorderStroke(
                            1.dp,
                            if (isSelected) MaterialTheme.colorScheme.primary else UpTheme.colors.cardBorder
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { selectedEstId = est.estacionamientoId }
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            RadioButton(
                                selected = isSelected,
                                onClick = { selectedEstId = est.estacionamientoId }
                            )
                            Text(
                                text = "PLAZA #${est.estacionamientoId}",
                                style = UpTechnicalCodeStyle,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = nivelNombre,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(selectedEstId) },
                shape = RoundedCornerShape(8.dp)
            ) {
                Text("Actualizar", style = MaterialTheme.typography.labelLarge)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                colors = ButtonDefaults.textButtonColors(contentColor = UpTheme.colors.accentText)
            ) {
                Text("Cancelar", style = MaterialTheme.typography.labelLarge)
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
        shape = RoundedCornerShape(16.dp),
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                UpBrandBadge()
                Text(
                    text = "Ticket #${reserva.reservacionId}",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        },
        text = {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.background,
                border = BorderStroke(1.dp, UpTheme.colors.cardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    DetailRow(label = "Reserva", value = "#${reserva.reservacionId}", monospace = true)
                    DetailRow(label = "Espacio", value = "#${reserva.estacionamientoId}", monospace = true)
                    if (nivel != null) {
                        DetailRow(
                            label = "Nivel",
                            value = nivel.nombre ?: "Nivel ${nivel.nivelId}",
                            monospace = false
                        )
                    }
                    DetailRow(label = "Usuario", value = "#${reserva.usuarioId}", monospace = true)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                shape = RoundedCornerShape(8.dp)
            ) {
                Text("Aceptar", style = MaterialTheme.typography.labelLarge)
            }
        }
    )
}

@Composable
private fun DetailRow(
    label: String,
    value: String,
    monospace: Boolean
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = if (monospace) UpTechnicalCodeStyle else MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
