package com.teqmed.teqruta.ui.screen

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import coil.compose.AsyncImage
import com.teqmed.teqruta.model.EstadoAuditoria
import com.teqmed.teqruta.ui.theme.TeqErrorRed
import com.teqmed.teqruta.ui.theme.TeqInfoBlue
import com.teqmed.teqruta.ui.theme.TeqNavyDark
import com.teqmed.teqruta.ui.theme.TeqSuccessGreen
import com.teqmed.teqruta.ui.theme.TeqWarningOrange
import com.teqmed.teqruta.viewmodel.TeqRutaViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FichaDetalleTrasladoScreen(
    trasladoId: String,
    navController: NavController,
    viewModel: TeqRutaViewModel
) {
    val traslados by viewModel.traslados.collectAsState()
    val tr = traslados.find { it.id == trasladoId }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Ficha Auditable (${trasladoId})",
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Volver",
                            tint = Color.White
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = TeqNavyDark)
            )
        }
    ) { innerPadding ->
        if (tr == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                Text("No se encontró la información del traslado.")
            }
        } else {
            val enRuta = tr.estadoAuditoria == EstadoAuditoria.EN_RUTA
            val colorEstado = when (tr.estadoAuditoria) {
                EstadoAuditoria.EN_RUTA -> TeqInfoBlue
                EstadoAuditoria.CON_DESVIACION -> TeqWarningOrange
                EstadoAuditoria.RECHAZADO -> TeqErrorRed
                EstadoAuditoria.VALIDADO, EstadoAuditoria.APROBADO -> TeqSuccessGreen
            }
            val fondoEstado = when (tr.estadoAuditoria) {
                EstadoAuditoria.EN_RUTA -> Color(0xFFD6EAF8)
                EstadoAuditoria.CON_DESVIACION -> Color(0xFFFFF3E0)
                EstadoAuditoria.RECHAZADO -> Color(0xFFFDEDEC)
                EstadoAuditoria.VALIDADO, EstadoAuditoria.APROBADO -> Color(0xFFE8F8F5)
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${tr.destinoNombre} (${tr.destinoCiudad})",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = TeqNavyDark,
                                modifier = Modifier.weight(1f)
                            )
                            Surface(
                                color = fondoEstado,
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text(
                                    text = tr.estadoAuditoria.etiqueta,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = colorEstado,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }

                        Text(
                            text = "Técnico: ${tr.tecnicoNombre} (${tr.tecnicoCorreo})",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Vehículo: ${tr.vehiculoPatente} • ${tr.vehiculoMarca} (${tr.vehiculoTipo} - ${tr.rendimientoAplicado} km/L)",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.DarkGray
                        )
                        Text(
                            text = if (enRuta) {
                                "Salida: ${tr.fechaHoraInicio} • Llegada: En curso"
                            } else {
                                "Salida: ${tr.fechaHoraInicio} • Llegada: ${tr.fechaHoraFin}"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.DarkGray
                        )
                    }
                }

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(170.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0xFFECF0F1)),
                            contentAlignment = Alignment.Center
                        ) {
                            if (tr.fotoUri.startsWith("content://") || tr.fotoUri.startsWith("file://")) {
                                AsyncImage(
                                    model = Uri.parse(tr.fotoUri),
                                    contentDescription = "Foto del traslado",
                                    modifier = Modifier.fillMaxSize(),
                                    contentScale = ContentScale.Crop
                                )
                            } else {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Icon(
                                        imageVector = Icons.Default.PhotoCamera,
                                        contentDescription = null,
                                        tint = TeqNavyDark,
                                        modifier = Modifier.size(38.dp)
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = if (tr.fotoUri.isBlank()) {
                                            "Fotografía pendiente de captura al cierre"
                                        } else {
                                            "Evidencia Registrada (${tr.fotoUri})"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.LocationOn,
                                contentDescription = null,
                                tint = TeqNavyDark,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = "GPS Inicio: ${tr.gpsInicio}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.DarkGray
                                )
                                if (tr.gpsFin.isNotBlank()) {
                                    Text(
                                        text = "GPS Cierre: ${tr.gpsFin}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.DarkGray
                                    )
                                }
                            }
                        }
                    }
                }

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Desglose Auditable del Cálculo",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = TeqNavyDark
                        )

                        HorizontalDivider()

                        if (enRuta) {
                            FilaReciboSimple(
                                concepto = "Odómetro Inicial Declarado",
                                valor = "${tr.odometroInicial} km"
                            )
                            FilaReciboSimple(
                                concepto = "Distancia Oficial del Tramo",
                                valor = "${tr.distanciaOficialKm} km"
                            )
                            Text(
                                text = "El desglose final de kilómetros, combustible y peajes se calculará al cerrar la visita.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TeqInfoBlue
                            )
                        } else {
                            FilaReciboSimple(
                                concepto = "1. Recorrido (${tr.odometroInicial} → ${tr.odometroFinal} km)",
                                valor = "${tr.kmDeclarados} km"
                            )
                            FilaReciboSimple(
                                concepto = "2. Distancia Oficial (${if (tr.porcentajeDesviacion >= 0) "+" else ""}${tr.porcentajeDesviacion}%)",
                                valor = "${tr.distanciaOficialKm} km"
                            )
                            FilaReciboSimple(
                                concepto = "3. Combustible ($${tr.tarifaCombustibleAplicada}/L)",
                                valor = "$${tr.costoCombustibleClp} CLP"
                            )
                            if (tr.costoDesgasteParticularClp > 0) {
                                FilaReciboSimple(
                                    concepto = "   Reembolso Particular ($${tr.reembolsoKmAplicado}/km)",
                                    valor = "$${tr.costoDesgasteParticularClp} CLP"
                                )
                            }
                            FilaReciboSimple(
                                concepto = "4. Peajes Pagados",
                                valor = "$${tr.peajesClp} CLP"
                            )

                            HorizontalDivider()

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "COSTO TOTAL",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = TeqNavyDark
                                )
                                Text(
                                    text = "$${tr.costoTotalClp} CLP",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = if (tr.estadoAuditoria == EstadoAuditoria.RECHAZADO) TeqErrorRed else TeqSuccessGreen
                                )
                            }

                            HorizontalDivider()

                            Text(
                                text = "Justificación Técnico: ${tr.justificacionTecnico.ifBlank { "Sin observación" }}",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.DarkGray
                            )
                            if (tr.comentarioAuditoria.isNotBlank()) {
                                val autor = if (tr.auditadoPor.isNotBlank()) " (${tr.auditadoPor})" else ""
                                Text(
                                    text = "Dictamen Auditoría$autor: ${tr.comentarioAuditoria}",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colorEstado
                                )
                            }
                        }
                    }
                }

                Button(
                    onClick = { navController.popBackStack() },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                ) {
                    Text("Volver", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun FilaReciboSimple(
    concepto: String,
    valor: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = concepto,
            style = MaterialTheme.typography.bodyMedium,
            color = Color.DarkGray,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = valor,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            color = TeqNavyDark
        )
    }
}
