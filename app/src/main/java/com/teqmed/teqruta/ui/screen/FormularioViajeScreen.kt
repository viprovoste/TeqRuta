package com.teqmed.teqruta.ui.screen

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.material.icons.automirrored.filled.Comment
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.navigation.NavController
import coil.compose.AsyncImage
import com.google.android.gms.location.LocationServices
import com.teqmed.teqruta.model.EstadoAuditoria
import com.teqmed.teqruta.model.ParametrosTarifa
import com.teqmed.teqruta.model.ValidadorTeqRuta
import com.teqmed.teqruta.model.Vehiculo
import com.teqmed.teqruta.ui.components.CampoValidado
import com.teqmed.teqruta.ui.theme.TeqNavyDark
import com.teqmed.teqruta.ui.theme.TeqNavyPrimary
import com.teqmed.teqruta.ui.theme.TeqSuccessGreen
import com.teqmed.teqruta.ui.theme.TeqWarningOrange
import com.teqmed.teqruta.viewmodel.TeqRutaViewModel
import java.io.File
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FormularioViajeScreen(
    navController: NavController,
    viewModel: TeqRutaViewModel
) {
    val context = LocalContext.current
    val fusedLocationClient = remember { LocationServices.getFusedLocationProviderClient(context) }

    val usuario by viewModel.usuarioActual.collectAsState()
    val viajeState by viewModel.viajeState.collectAsState()
    val destinos by viewModel.destinos.collectAsState()
    val vehiculos by viewModel.vehiculos.collectAsState()
    val traslados by viewModel.traslados.collectAsState()

    // Actualiza en tiempo real desde la API los ComboBox de destinos y vehiculos al abrir el formulario
    LaunchedEffect(Unit) {
        viewModel.refrescarCatalogosEnTiempoReal()
    }

    val correoActual = usuario?.correo.orEmpty()
    val viajeEnCurso = traslados.find {
        it.estadoAuditoria == EstadoAuditoria.EN_RUTA &&
            it.tecnicoCorreo.equals(correoActual, ignoreCase = true)
    }
    val esModoCierre = viajeEnCurso != null
    val vehiculosDisponibles = remember(vehiculos, traslados, usuario) {
        viewModel.obtenerVehiculosDisponiblesConductor()
    }

    var menuDestinoExpandido by remember { mutableStateOf(false) }
    var menuVehiculoExpandido by remember { mutableStateOf(false) }
    // rememberSaveable evita perder la foto si Android recrea la Activity al abrir la camara nativa
    var tempCameraUriString by rememberSaveable { mutableStateOf<String?>(null) }
    var mostrarDialogoPermisoCamara by remember { mutableStateOf(false) }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            val persistida = copiarImagenGaleriaAPersistente(context, uri)
            viewModel.onViajeFotoCapturada(persistida ?: uri.toString())
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val capturada = tempCameraUriString
        if (success && !capturada.isNullOrBlank()) {
            viewModel.onViajeFotoCapturada(capturada)
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            val uri = crearArchivoFotoPersistente(context)
            tempCameraUriString = uri.toString()
            cameraLauncher.launch(uri)
        } else {
            mostrarDialogoPermisoCamara = true
        }
    }

    fun abrirCamaraNativa() {
        try {
            val check = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA)
            if (check == PackageManager.PERMISSION_GRANTED) {
                val uri = crearArchivoFotoPersistente(context)
                tempCameraUriString = uri.toString()
                cameraLauncher.launch(uri)
            } else {
                cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
            }
        } catch (_: Exception) {
            viewModel.mostrarFeedbackAnimado("No se pudo abrir la cámara en este dispositivo.", esError = true)
        }
    }

    @SuppressLint("MissingPermission")
    fun refrescarGpsEnFormulario() {
        val checkFine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION)
        val checkCoarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION)
        if (checkFine == PackageManager.PERMISSION_GRANTED || checkCoarse == PackageManager.PERMISSION_GRANTED) {
            fusedLocationClient.lastLocation.addOnSuccessListener { loc ->
                if (loc != null) {
                    val lat = String.format(Locale.US, "%.4f", loc.latitude)
                    val lon = String.format(Locale.US, "%.4f", loc.longitude)
                    viewModel.onUbicacionGpsActualizada("Lat: $lat, Lon: $lon (GPS Terreno)")
                }
            }
        }
    }

    val destinoSeleccionado = destinos.find { it.id == viajeState.destinoId }
    val vehiculoSeleccionado = vehiculos.find { it.patente.equals(viajeState.vehiculoPatente, ignoreCase = true) }
    val ultimoOdoVehiculo = remember(vehiculoSeleccionado, traslados) {
        vehiculoSeleccionado?.let { viewModel.obtenerUltimoOdometroVehiculo(it.patente) } ?: 0
    }

    // Previsualización en tiempo real en modo cierre
    val odoIniVal = viajeEnCurso?.odometroInicial ?: (viajeState.odometroInicial.toIntOrNull() ?: 0)
    val odoFinVal = viajeState.odometroFinal.toLongOrNull() ?: 0L
    val kmCalculados = if (esModoCierre && odoFinVal > odoIniVal && (odoFinVal - odoIniVal) <= ValidadorTeqRuta.MAX_KM_UN_VIAJE) {
        (odoFinVal - odoIniVal).toInt()
    } else 0
    val distOficial = viajeEnCurso?.distanciaOficialKm ?: (destinoSeleccionado?.distanciaOficialKm ?: 1.0)
    val desvPorcentaje = ValidadorTeqRuta.calcularPorcentajeDesviacion(kmCalculados, distOficial)
    val hayDesvio = desvPorcentaje > ValidadorTeqRuta.UMBRAL_DESVIACION_PCT
    val peajesActuales = viajeState.peajesClp.toIntOrNull()?.coerceIn(0, ValidadorTeqRuta.MAX_PEAJES_CLP) ?: 0

    val costoEstimadoVista = remember(kmCalculados, peajesActuales, viajeEnCurso) {
        if (viajeEnCurso == null || kmCalculados <= 0) 0
        else {
            val calc = Vehiculo(
                id = "",
                patente = viajeEnCurso.vehiculoPatente,
                marcaModelo = viajeEnCurso.vehiculoMarca,
                tipo = viajeEnCurso.vehiculoTipo,
                rendimientoKmL = viajeEnCurso.rendimientoAplicado,
                trabajadorAsignado = viajeEnCurso.tecnicoNombre
            ).crearCalculadora(
                ParametrosTarifa(
                    precioCombustibleLitro = viajeEnCurso.tarifaCombustibleAplicada,
                    reembolsoParticularKm = viajeEnCurso.reembolsoKmAplicado
                )
            )
            calc.calcularCostoTotal(kmCalculados, peajesActuales)
        }
    }

    val colorTarjetaCalculo by animateColorAsState(
        targetValue = if (hayDesvio) Color(0xFFFDEDEC) else Color(0xFFE8F8F5),
        animationSpec = tween(durationMillis = 350),
        label = "color_alerta_desvio"
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (esModoCierre) "Finalizar Visita en Terreno" else "Iniciar Nuevo Viaje",
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Volver al Mapa",
                            tint = Color.White
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = TeqNavyDark)
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (!esModoCierre) {
                Text(
                    text = "1. Seleccione Destino, Vehículo y Odómetro Inicial",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = TeqNavyDark
                )

                // Selector de Destino
                ExposedDropdownMenuBox(
                    expanded = menuDestinoExpandido,
                    onExpandedChange = { menuDestinoExpandido = !menuDestinoExpandido }
                ) {
                    OutlinedTextField(
                        value = destinoSeleccionado?.let {
                            "${it.nombre} (${it.ciudad} • ${it.distanciaOficialKm} km)"
                        } ?: "Seleccione una clínica u hospital...",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Destino Activo (Clínica / Hospital)") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = menuDestinoExpandido) },
                        isError = viajeState.errores.destinoId != null,
                        supportingText = viajeState.errores.destinoId?.let { err ->
                            { Text(text = err, color = MaterialTheme.colorScheme.error) }
                        },
                        modifier = Modifier
                            .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                            .fillMaxWidth()
                    )
                    ExposedDropdownMenu(
                        expanded = menuDestinoExpandido,
                        onDismissRequest = { menuDestinoExpandido = false }
                    ) {
                        destinos.forEach { d ->
                            DropdownMenuItem(
                                text = {
                                    Text("${d.nombre} - ${d.ciudad} (Oficial: ${d.distanciaOficialKm} km)")
                                },
                                onClick = {
                                    viewModel.onViajeDestinoChange(d.id)
                                    menuDestinoExpandido = false
                                }
                            )
                        }
                    }
                }

                // Selector de Vehículo disponible
                ExposedDropdownMenuBox(
                    expanded = menuVehiculoExpandido,
                    onExpandedChange = { menuVehiculoExpandido = !menuVehiculoExpandido }
                ) {
                    OutlinedTextField(
                        value = vehiculoSeleccionado?.let {
                            "${it.patente} • ${it.marcaModelo} (${it.tipo} - ${it.rendimientoKmL} km/L)"
                        } ?: "Seleccione vehículo disponible...",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Vehículo Utilizado") },
                        leadingIcon = {
                            Icon(imageVector = Icons.Default.DirectionsCar, contentDescription = null)
                        },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = menuVehiculoExpandido) },
                        isError = viajeState.errores.vehiculoPatente != null,
                        supportingText = {
                            val err = viajeState.errores.vehiculoPatente
                            if (err != null) {
                                Text(text = err, color = MaterialTheme.colorScheme.error)
                            } else if (vehiculoSeleccionado != null && ultimoOdoVehiculo > 0) {
                                Text(
                                    text = "Último odómetro registrado en ${vehiculoSeleccionado.patente}: $ultimoOdoVehiculo km",
                                    color = Color.DarkGray
                                )
                            }
                        },
                        modifier = Modifier
                            .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                            .fillMaxWidth()
                    )
                    ExposedDropdownMenu(
                        expanded = menuVehiculoExpandido,
                        onDismissRequest = { menuVehiculoExpandido = false }
                    ) {
                        vehiculosDisponibles.forEach { v ->
                            DropdownMenuItem(
                                text = {
                                    Text("${v.patente} - ${v.marcaModelo} (${v.tipo} • ${v.rendimientoKmL} km/L)")
                                },
                                onClick = {
                                    viewModel.onViajeVehiculoChange(v.patente)
                                    menuVehiculoExpandido = false
                                }
                            )
                        }
                    }
                }

                CampoValidado(
                    valor = viajeState.odometroInicial,
                    onValorChange = viewModel::onViajeOdometroInicialChange,
                    etiqueta = "Odómetro Inicial en Tablero (km)",
                    icono = Icons.Default.Speed,
                    error = viajeState.errores.odometroInicial,
                    tipoTeclado = KeyboardType.Number
                )
            } else {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = "Viaje en Curso: ${viajeEnCurso?.destinoNombre}",
                            fontWeight = FontWeight.Bold,
                            color = TeqNavyDark
                        )
                        Text(
                            text = "• Vehículo: ${viajeEnCurso?.vehiculoPatente} (${viajeEnCurso?.vehiculoTipo})\n" +
                                "• Odómetro Inicial: ${viajeEnCurso?.odometroInicial} km\n" +
                                "• Distancia Oficial del Tramo: ${viajeEnCurso?.distanciaOficialKm} km",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }

                CampoValidado(
                    valor = viajeState.odometroFinal,
                    onValorChange = viewModel::onViajeOdometroFinalChange,
                    etiqueta = "Odómetro Final al Llegar (mayor a ${viajeEnCurso?.odometroInicial ?: 0} km)",
                    icono = Icons.Default.Speed,
                    error = viajeState.errores.odometroFinal,
                    tipoTeclado = KeyboardType.Number
                )

                CampoValidado(
                    valor = viajeState.peajesClp,
                    onValorChange = viewModel::onViajePeajesChange,
                    etiqueta = "Total Peajes Pagados ($ CLP)",
                    icono = Icons.Default.AttachMoney,
                    error = viajeState.errores.peajesClp,
                    tipoTeclado = KeyboardType.Number
                )

                AnimatedVisibility(visible = kmCalculados > 0) {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = colorTarjetaCalculo),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = if (hayDesvio) Icons.Default.Warning else Icons.Default.CheckCircle,
                                    contentDescription = null,
                                    tint = if (hayDesvio) TeqWarningOrange else TeqSuccessGreen
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (hayDesvio) {
                                        "DESVIACIÓN DETECTADA (+$desvPorcentaje%)"
                                    } else {
                                        "Tramo Dentro del Rango Oficial ($desvPorcentaje%)"
                                    },
                                    fontWeight = FontWeight.Bold,
                                    color = if (hayDesvio) TeqWarningOrange else TeqSuccessGreen
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "• Km Declarados: $kmCalculados km (Oficial: $distOficial km)\n" +
                                    "• Costo Total Estimado: $$costoEstimadoVista CLP",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }

                CampoValidado(
                    valor = viajeState.justificacion,
                    onValorChange = viewModel::onViajeJustificacionChange,
                    etiqueta = if (hayDesvio) {
                        "Justificación Obligatoria por Desvío (>15%)"
                    } else {
                        "Observación de la Visita (Opcional)"
                    },
                    icono = Icons.AutoMirrored.Filled.Comment,
                    error = viajeState.errores.justificacion,
                    singleLine = false
                )
            }

            // Recursos Nativos: Cámara y GPS
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = if (esModoCierre) {
                            "Fotografía Obligatoria de Respaldo (Odómetro / Peaje)"
                        } else {
                            "Fotografía de Inicio de Ruta (Opcional al salir)"
                        },
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = TeqNavyDark
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(175.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFFECF0F1)),
                        contentAlignment = Alignment.Center
                    ) {
                        if (viajeState.fotoUri.isNotBlank()) {
                            if (viajeState.fotoUri.startsWith("content://") || viajeState.fotoUri.startsWith("file://")) {
                                AsyncImage(
                                    model = Uri.parse(viajeState.fotoUri),
                                    contentDescription = "Foto de respaldo capturada",
                                    modifier = Modifier.fillMaxSize(),
                                    contentScale = ContentScale.Crop
                                )
                            } else {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Icon(
                                        imageVector = Icons.Default.CheckCircle,
                                        contentDescription = null,
                                        tint = TeqSuccessGreen,
                                        modifier = Modifier.size(40.dp)
                                    )
                                    Text(
                                        text = "Evidencia adjunta: ${viajeState.fotoUri}",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        } else {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(
                                    imageVector = Icons.Default.CameraAlt,
                                    contentDescription = null,
                                    tint = Color.Gray,
                                    modifier = Modifier.size(36.dp)
                                )
                                Text(
                                    text = "Sin fotografía capturada aún",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.Gray
                                )
                            }
                        }
                    }

                    AnimatedVisibility(visible = viajeState.errores.fotoRespaldo != null) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(top = 6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Error,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = viajeState.errores.fotoRespaldo ?: "",
                                color = MaterialTheme.colorScheme.error,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { abrirCamaraNativa() },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(imageVector = Icons.Default.CameraAlt, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Cámara")
                        }
                        OutlinedButton(
                            onClick = {
                                galleryLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(imageVector = Icons.Default.PhotoLibrary, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Galería")
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            imageVector = Icons.Default.LocationOn,
                            contentDescription = null,
                            tint = TeqNavyPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = viajeState.gpsActual,
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = { refrescarGpsEnFormulario() }) {
                            Text("Refrescar GPS")
                        }
                    }
                }
            }

            AnimatedVisibility(visible = viajeState.errores.general != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFFFDEDEC), RoundedCornerShape(8.dp))
                        .padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Error,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = viajeState.errores.general ?: "",
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }

            Button(
                onClick = {
                    if (esModoCierre) {
                        viewModel.confirmarFinalizacionViaje {
                            navController.popBackStack()
                        }
                    } else {
                        viewModel.confirmarInicioViaje {
                            navController.popBackStack()
                        }
                    }
                },
                enabled = !viajeState.guardando,
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (esModoCierre) TeqSuccessGreen else TeqNavyPrimary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
            ) {
                if (viajeState.guardando) {
                    CircularProgressIndicator(
                        color = Color.White,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("GUARDANDO TRASLADO...", fontWeight = FontWeight.Bold)
                } else {
                    Text(
                        text = if (esModoCierre) "CERRAR VISITA Y CALCULAR COSTO" else "CONFIRMAR INICIO DE VIAJE",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }

    if (mostrarDialogoPermisoCamara) {
        AlertDialog(
            onDismissRequest = { mostrarDialogoPermisoCamara = false },
            title = { Text("Permiso de Cámara Requerido") },
            text = {
                Text("Para capturar fotografías de respaldo del odómetro o peajes es necesario otorgar el permiso de Cámara.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        mostrarDialogoPermisoCamara = false
                        cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                    }
                ) {
                    Text("Solicitar Permiso")
                }
            },
            dismissButton = {
                TextButton(onClick = { mostrarDialogoPermisoCamara = false }) {
                    Text("Cancelar")
                }
            }
        )
    }
}

private fun crearArchivoFotoPersistente(context: Context): Uri {
    val carpeta = File(context.filesDir, "evidencias").apply { mkdirs() }
    val archivo = File(carpeta, "respaldo_camara_${System.currentTimeMillis()}.jpg")
    archivo.createNewFile()
    return FileProvider.getUriForFile(
        context,
        "${context.packageName}.fileprovider",
        archivo
    )
}

private fun copiarImagenGaleriaAPersistente(context: Context, origen: Uri): String? {
    return try {
        val carpeta = File(context.filesDir, "evidencias").apply { mkdirs() }
        val destino = File(carpeta, "respaldo_galeria_${System.currentTimeMillis()}.jpg")
        context.contentResolver.openInputStream(origen)?.use { input ->
            destino.outputStream().use { output ->
                input.copyTo(output)
            }
        }
        FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            destino
        ).toString()
    } catch (_: Exception) {
        null
    }
}
