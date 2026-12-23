package com.nguevara.obdpulse.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ShowChart
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.nguevara.obdpulse.ConnState
import com.nguevara.obdpulse.MainViewModel
import com.nguevara.obdpulse.bt.LinkType
import com.nguevara.obdpulse.obd.Metrics
import com.nguevara.obdpulse.ui.components.Pill
import com.nguevara.obdpulse.ui.components.StatusDot
import com.nguevara.obdpulse.ui.components.VehicleIdentifyDialog
import com.nguevara.obdpulse.ui.screens.ChartsScreen
import com.nguevara.obdpulse.ui.screens.ConnectScreen
import com.nguevara.obdpulse.ui.screens.DashboardScreen
import com.nguevara.obdpulse.ui.screens.DiagnosticsScreen
import com.nguevara.obdpulse.ui.screens.ToolsScreen
import com.nguevara.obdpulse.ui.theme.Palette
import java.util.Locale

enum class Tab(val label: String, val icon: ImageVector) {
    CONNECT("Conexión", Icons.Rounded.Bluetooth),
    DASHBOARD("Tablero", Icons.Rounded.Speed),
    CHARTS("Gráficas", Icons.AutoMirrored.Rounded.ShowChart),
    DIAGNOSTICS("Diagnóstico", Icons.Rounded.Build),
    TOOLS("Más", Icons.Rounded.Tune),
}

@Composable
fun AppRoot(vm: MainViewModel = viewModel()) {
    val conn by vm.conn.collectAsStateWithLifecycle()
    val settings by vm.settings.collectAsStateWithLifecycle()
    val values by vm.values.collectAsStateWithLifecycle()
    val vehicles by vm.vehicles.collectAsStateWithLifecycle()
    val activeVehicleId by vm.activeVehicleId.collectAsStateWithLifecycle()
    val vehiclePrompt by vm.pendingVehiclePrompt.collectAsStateWithLifecycle()
    val activeVehicle = vehicles.firstOrNull { it.id == activeVehicleId }

    var tab by rememberSaveable { mutableStateOf(Tab.CONNECT) }
    var lastAutoSwitch by rememberSaveable { mutableStateOf<String?>(null) }

    // Al conectar, ir al tablero (una sola vez por conexión). Si la conexión falla, volver a Conexión.
    val connectedAddress = (conn as? ConnState.Connected)?.device?.address
    LaunchedEffect(connectedAddress) {
        if (connectedAddress != null && lastAutoSwitch != connectedAddress) {
            lastAutoSwitch = connectedAddress
            if (tab == Tab.CONNECT) tab = Tab.DASHBOARD
        }
        if (connectedAddress == null) lastAutoSwitch = null
    }
    LaunchedEffect(conn) {
        if (conn is ConnState.Failed) tab = Tab.CONNECT
    }

    // Mantener la pantalla encendida mientras se usa la app (ajustable).
    val view = LocalView.current
    DisposableEffect(settings.keepScreenOn) {
        view.keepScreenOn = settings.keepScreenOn
        onDispose { view.keepScreenOn = false }
    }

    BoxWithConstraints(
        Modifier
            .fillMaxSize()
            .background(Palette.Background),
    ) {
        val isWide = maxWidth >= 600.dp

        if (isWide) {
            // Diseño adaptado a radio Android / tablet / horizontal: barra lateral + header compacto
            Row(
                Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing),
            ) {
                NavigationRail(
                    containerColor = Palette.Surface,
                    modifier = Modifier.fillMaxHeight(),
                ) {
                    Spacer(Modifier.weight(1f))
                    Tab.entries.forEach { t ->
                        NavigationRailItem(
                            selected = tab == t,
                            onClick = { tab = t },
                            icon = { Icon(t.icon, contentDescription = t.label) },
                            label = { Text(t.label, fontSize = 11.sp, maxLines = 1) },
                            colors = NavigationRailItemDefaults.colors(
                                selectedIconColor = Palette.Cyan,
                                selectedTextColor = Palette.Cyan,
                                indicatorColor = Palette.Cyan.copy(alpha = 0.16f),
                                unselectedIconColor = Palette.TextMuted,
                                unselectedTextColor = Palette.TextMuted,
                            ),
                        )
                    }
                    Spacer(Modifier.weight(1f))
                }
                Column(Modifier.weight(1f).fillMaxHeight()) {
                    Header(conn, values[Metrics.VOLTAGE], activeVehicle?.displayName, compact = true)
                    Box(Modifier.weight(1f).fillMaxWidth()) {
                        TabContent(tab, vm, conn, settings, values) { tab = Tab.CONNECT }
                    }
                }
            }
        } else {
            // Diseño clásico de celular vertical: Header arriba + NavigationBar abajo
            Scaffold(
                containerColor = Palette.Background,
                topBar = { Header(conn, values[Metrics.VOLTAGE], activeVehicle?.displayName, compact = false) },
                bottomBar = {
                    NavigationBar(containerColor = Palette.Surface, tonalElevation = 0.dp) {
                        Tab.entries.forEach { t ->
                            NavigationBarItem(
                                selected = tab == t,
                                onClick = { tab = t },
                                icon = { Icon(t.icon, contentDescription = t.label) },
                                label = { Text(t.label, fontSize = 11.sp, maxLines = 1) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = Palette.Cyan,
                                    selectedTextColor = Palette.Cyan,
                                    indicatorColor = Palette.Cyan.copy(alpha = 0.16f),
                                    unselectedIconColor = Palette.TextMuted,
                                    unselectedTextColor = Palette.TextMuted,
                                ),
                            )
                        }
                    }
                },
            ) { padding ->
                Box(
                    Modifier
                        .padding(padding)
                        .fillMaxSize(),
                ) {
                    TabContent(tab, vm, conn, settings, values) { tab = Tab.CONNECT }
                }
            }
        }
    }

    vehiclePrompt?.let { prompt ->
        VehicleIdentifyDialog(
            prompt = prompt,
            existingVehicles = vehicles,
            onSelectExisting = { vm.selectVehicle(it) },
            onRegisterNew = { brand, model, year, disp, diesel, redline, proto ->
                vm.registerVehicle(brand, model, year, disp, diesel, redline, proto)
            },
            onDismiss = { vm.dismissVehiclePrompt() },
        )
    }
}

@Composable
private fun TabContent(
    tab: Tab,
    vm: MainViewModel,
    conn: ConnState,
    settings: com.nguevara.obdpulse.data.AppSettings,
    values: Map<String, Double>,
    goConnect: () -> Unit,
) {
    when (tab) {
        Tab.CONNECT -> ConnectScreen(vm, conn, settings)
        Tab.DASHBOARD -> DashboardScreen(vm, conn, settings, values, goConnect)
        Tab.CHARTS -> ChartsScreen(vm, conn, settings, values, goConnect)
        Tab.DIAGNOSTICS -> DiagnosticsScreen(vm, conn, goConnect)
        Tab.TOOLS -> ToolsScreen(vm, conn, settings, values)
    }
}

@Composable
private fun Header(
    conn: ConnState,
    voltage: Double?,
    vehicleLabel: String?,
    compact: Boolean,
) {
    val (dotColor, status) = when (conn) {
        is ConnState.Idle -> Palette.TextMuted to "Sin conexión"
        is ConnState.Connecting -> Palette.Amber to "Conectando a ${conn.device.name}…"
        is ConnState.Connected -> {
            val label = if (conn.device.type == LinkType.DEMO) "Modo demo" else conn.device.name
            (if (conn.info.ecuOk) Palette.Green else Palette.Amber) to label
        }

        is ConnState.Failed -> Palette.Red to "Error de conexión"
    }
    val modifier = if (compact) {
        Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 4.dp)
    } else {
        Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(start = 20.dp, end = 16.dp, top = 10.dp, bottom = 8.dp)
    }
    Row(
        modifier,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (compact) {
            Text("OBD Pulse", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Palette.TextPrimary)
            Spacer(Modifier.width(12.dp))
            StatusDot(dotColor)
            Spacer(Modifier.width(6.dp))
            Text(status, fontSize = 12.sp, color = Palette.TextSecondary, maxLines = 1, modifier = Modifier.weight(1f))
        } else {
            Column(Modifier.weight(1f)) {
                Text("OBD Pulse", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Palette.TextPrimary)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    StatusDot(dotColor)
                    Spacer(Modifier.width(6.dp))
                    Text(status, fontSize = 12.sp, color = Palette.TextSecondary, maxLines = 1)
                }
            }
        }
        if (!vehicleLabel.isNullOrBlank()) {
            Pill(vehicleLabel, Palette.Cyan)
            Spacer(Modifier.width(8.dp))
        }
        if (voltage != null && conn is ConnState.Connected) {
            val color = when {
                voltage < 11.8 -> Palette.Red
                voltage < 12.3 -> Palette.Amber
                else -> Palette.Green
            }
            Pill(String.format(Locale.getDefault(), "%.1f V", voltage), color)
        }
    }
}
