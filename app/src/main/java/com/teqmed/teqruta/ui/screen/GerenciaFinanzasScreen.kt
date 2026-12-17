package com.teqmed.teqruta.ui.screen

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.teqmed.teqruta.model.EstadoAuditoria
import com.teqmed.teqruta.ui.components.ModalConfiguracionTuerca
import com.teqmed.teqruta.ui.theme.TeqErrorRed
import com.teqmed.teqruta.ui.theme.TeqNavyDark
import com.teqmed.teqruta.ui.theme.TeqSuccessGreen
import com.teqmed.teqruta.ui.theme.TeqWarningOrange
import com.teqmed.teqruta.viewmodel.TeqRutaViewModel

/**
 * Pantalla exclusiva para el 4to perfil: Gerencia y Finanzas.
 * Permite consultar de forma consolidada y de solo lectura el costo real de traslado
 * por cliente (contrato), tecnico y vehiculo sin poder alterar catalogos ni auditorias.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GerenciaFinanzasScreen(
    navController: NavController,
    viewModel: TeqRutaViewModel
) {
    val usuario by viewModel.usuarioActual.collectAsState()
    val traslados by viewModel.traslados.collectAsState()
    val destinos by viewModel.destinos.collectAsState()
    val vehiculos by viewModel.vehiculos.collectAsState()
    val tarifas by viewModel.tarifas.collectAsState()
    val filtroCliente by viewModel.filtroCliente.collectAsState()
    val filtroVehiculo by viewModel.filtroVehiculo.collectAsState()
    val filtroTecnico by viewModel.filtroTecnico.collectAsState()
    val sincronizando by viewModel.sincronizandoOffline.collectAsState()

    var mostrarModalTuerca by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.refrescarCatalogosEnTiempoReal()
    }

    val nombresTecnicos = remember(traslados) {
        traslados.map { it.tecnicoNombre }.distinct().sorted()
    }

    val cerradosFiltrados = remember(traslados, filtroCliente, filtroVehiculo, filtroTecnico) {
        traslados.filter { tr ->
            tr.estadoAuditoria != EstadoAuditoria.EN_RUTA &&
                (filtroCliente == "Todos" || tr.destinoNombre == filtroCliente) &&
                (filtroVehiculo == "Todos" || tr.vehiculoPatente.equals(filtroVehiculo, ignoreCase = true)) &&
                (filtroTecnico == "Todos" || tr.tecnicoNombre.equals(filtroTecnico, ignoreCase = true))
        }
    }

    val imputablesContrato = cerradosFiltrados.filter { it.estadoAuditoria != EstadoAuditoria.RECHAZADO }
    val observadosRechazados = cerradosFiltrados.filter { it.estadoAuditoria == EstadoAuditoria.RECHAZADO }

    val gastoImputableClp = imputablesContrato.sumOf { it.costoTotalClp }
    val gastoRechazadoClp = observadosRechazados.sumOf { it.costoTotalClp }
    val kmTotales = imputablesContrato.sumOf { it.kmDeclarados }
    val pendientesSync = traslados.count { !it.sincronizado }

    val resumenPorCliente = remember(imputablesContrato) {
        imputablesContrato
            .groupBy { it.destinoNombre }
            .mapValues { (_, items) -> items.sumOf { it.costoTotalClp } to items.size }
            .entries
            .sortedByDescending { it.value.first }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Rentabilidad y Costos por Contrato",
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Gerencia y Finanzas: ${usuario?.nombre ?: ""}",
                            color = Color.White.copy(alpha = 0.85f),
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                },
                actions = {
                    IconButton(onClick = { mostrarModalTuerca = true }) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = "Configuración y Sesión",
                            tint = Color.White
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = TeqNavyDark)
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Card(
                        modifier = Modifier.weight(1f),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = "GASTO IMPUTABLE",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = TeqNavyDark
                            )
                            Text(
                                text = "$$gastoImputableClp CLP",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = TeqNavyDark
                            )
                            Text(
                                text = "${imputablesContrato.size} visitas ($kmTotales km)",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }

                    Card(
                        modifier = Modifier.weight(1f),
                        colors = CardDefaults.cardColors(
                            containerColor = if (gastoRechazadoClp > 0) Color(0xFFFDEDEC) else Color(0xFFE8F8F5)
                        )
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = "EXCLUIDO / RECHAZADO",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (gastoRechazadoClp > 0) TeqErrorRed else TeqSuccessGreen
                            )
                            Text(
                                text = "$$gastoRechazadoClp CLP",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = if (gastoRechazadoClp > 0) TeqErrorRed else TeqSuccessGreen
                            )
                            Text(
                                text = "${observadosRechazados.size} rechazados",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }
            }

            item {
                Text(
                    text = "Filtros por Contrato, Técnico y Vehículo:",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = TeqNavyDark
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    item {
                        FilterChip(
                            selected = filtroCliente == "Todos",
                            onClick = { viewModel.onFiltroClienteChange("Todos") },
                            label = { Text("Todos Clientes") }
                        )
                    }
                    items(destinos, key = { it.id }) { d ->
                        FilterChip(
                            selected = filtroCliente == d.nombre,
                            onClick = { viewModel.onFiltroClienteChange(d.nombre) },
                            label = { Text(d.nombre) }
                        )
                    }
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    item {
                        FilterChip(
                            selected = filtroTecnico == "Todos",
                            onClick = { viewModel.onFiltroTecnicoChange("Todos") },
                            label = { Text("Todos Técnicos") }
                        )
                    }
                    items(nombresTecnicos) { nombre ->
                        FilterChip(
                            selected = filtroTecnico == nombre,
                            onClick = { viewModel.onFiltroTecnicoChange(nombre) },
                            label = { Text(nombre) }
                        )
                    }
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    item {
                        FilterChip(
                            selected = filtroVehiculo == "Todos",
                            onClick = { viewModel.onFiltroVehiculoChange("Todos") },
                            label = { Text("Todos Vehículos") }
                        )
                    }
                    items(vehiculos, key = { it.id }) { v ->
                        FilterChip(
                            selected = filtroVehiculo == v.patente,
                            onClick = { viewModel.onFiltroVehiculoChange(v.patente) },
                            label = { Text("${v.patente} (${v.tipo})") }
                        )
                    }
                }
            }

            if (resumenPorCliente.isNotEmpty()) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Consolidado por Cliente / Contrato:",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = TeqNavyDark
                            )
                            HorizontalDivider()
                            resumenPorCliente.forEach { (cliente, datos) ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "$cliente (${datos.second} visitas)",
                                        style = MaterialTheme.typography.bodySmall,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = "$${datos.first} CLP",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Bold,
                                        color = TeqNavyDark
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "Detalle Auditable de Traslados (${cerradosFiltrados.size}) — Toque para abrir recibo:",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = TeqNavyDark
                )
            }

            items(cerradosFiltrados, key = { it.id }) { tr ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { navController.navigate("ficha_detalle/${tr.id}") },
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${tr.id} • ${tr.destinoNombre}",
                                fontWeight = FontWeight.Bold,
                                color = TeqNavyDark,
                                modifier = Modifier.weight(1f)
                            )
                            Surface(
                                color = when (tr.estadoAuditoria) {
                                    EstadoAuditoria.RECHAZADO -> Color(0xFFFDEDEC)
                                    EstadoAuditoria.CON_DESVIACION -> Color(0xFFFFF3E0)
                                    else -> Color(0xFFE8F8F5)
                                },
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text(
                                    text = tr.estadoAuditoria.etiqueta,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = when (tr.estadoAuditoria) {
                                        EstadoAuditoria.RECHAZADO -> TeqErrorRed
                                        EstadoAuditoria.CON_DESVIACION -> TeqWarningOrange
                                        else -> TeqSuccessGreen
                                    },
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                        Text(
                            text = "Técnico: ${tr.tecnicoNombre} • Vehículo: ${tr.vehiculoPatente} (${tr.vehiculoTipo})",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.DarkGray
                        )
                        Text(
                            text = "Fecha: ${tr.fechaHoraFin} • ${tr.kmDeclarados} km • Combustible: $${tr.costoCombustibleClp} + Peajes: $${tr.peajesClp} = $${tr.costoTotalClp} CLP",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = TeqNavyDark
                        )
                    }
                }
            }
        }
    }

    if (mostrarModalTuerca) {
        ModalConfiguracionTuerca(
            usuario = usuario,
            tarifas = tarifas,
            pendientesSync = pendientesSync,
            sincronizando = sincronizando,
            viewModel = viewModel,
            onSincronizarClick = { viewModel.sincronizarViajesOffline() },
            onCerrarSesionClick = {
                mostrarModalTuerca = false
                viewModel.cerrarSesion()
                navController.navigate("login") {
                    popUpTo(0) { inclusive = true }
                }
            },
            onDismiss = { mostrarModalTuerca = false }
        )
    }
}
