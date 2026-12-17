package com.teqmed.teqruta.ui.screen

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.LocalGasStation
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.LocationCity
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Speed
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
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.teqmed.teqruta.model.DestinoClinica
import com.teqmed.teqruta.model.RolUsuario
import com.teqmed.teqruta.model.Vehiculo
import com.teqmed.teqruta.ui.components.CampoValidado
import com.teqmed.teqruta.ui.components.ModalConfiguracionTuerca
import com.teqmed.teqruta.ui.theme.TeqErrorRed
import com.teqmed.teqruta.ui.theme.TeqNavyDark
import com.teqmed.teqruta.ui.theme.TeqSuccessGreen
import com.teqmed.teqruta.viewmodel.TeqRutaViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminPanelScreen(
    navController: NavController,
    viewModel: TeqRutaViewModel
) {
    val usuario by viewModel.usuarioActual.collectAsState()
    val usuarios by viewModel.usuarios.collectAsState()
    val vehiculos by viewModel.vehiculos.collectAsState()
    val destinos by viewModel.destinos.collectAsState()
    val ciudadesCatalogo by viewModel.ciudadesCatalogo.collectAsState()
    val tarifas by viewModel.tarifas.collectAsState()
    val traslados by viewModel.traslados.collectAsState()
    val mensajeAnimado by viewModel.mensajeExitoAnimado.collectAsState()
    val esMensajeError by viewModel.esMensajeError.collectAsState()
    val sincronizando by viewModel.sincronizandoOffline.collectAsState()

    val vehiculoForm by viewModel.vehiculoFormState.collectAsState()
    val destinoForm by viewModel.destinoFormState.collectAsState()
    val tarifaForm by viewModel.tarifaFormState.collectAsState()

    var tabSeleccionada by remember { mutableIntStateOf(0) }
    var mostrarModalTuerca by remember { mutableStateOf(false) }
    var menuTecnicoExpandido by remember { mutableStateOf(false) }
    var menuCiudadExpandido by remember { mutableStateOf(false) }
    var vehiculoPorEliminar by remember { mutableStateOf<Vehiculo?>(null) }
    var destinoPorEliminar by remember { mutableStateOf<DestinoClinica?>(null) }

    LaunchedEffect(Unit) {
        viewModel.refrescarCatalogosEnTiempoReal()
    }

    val pendientesSync = traslados.count { !it.sincronizado }
    val tecnicosRegistrados = remember(usuarios) {
        usuarios.filter { it.rol == RolUsuario.TECNICO }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Panel Administrador",
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Catálogos CRUD y Tarifas Centralizadas (TEQMED SpA)",
                            color = Color.White.copy(alpha = 0.85f),
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                },
                actions = {
                    IconButton(onClick = { mostrarModalTuerca = true }) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = "Configuración y Cerrar Sesión",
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
        ) {
            TabRow(selectedTabIndex = tabSeleccionada) {
                Tab(
                    selected = tabSeleccionada == 0,
                    onClick = { tabSeleccionada = 0 },
                    text = { Text("Vehículos", fontWeight = FontWeight.SemiBold) }
                )
                Tab(
                    selected = tabSeleccionada == 1,
                    onClick = { tabSeleccionada = 1 },
                    text = { Text("Destinos", fontWeight = FontWeight.SemiBold) }
                )
                Tab(
                    selected = tabSeleccionada == 2,
                    onClick = { tabSeleccionada = 2 },
                    text = { Text("Combustible", fontWeight = FontWeight.SemiBold) }
                )
            }

            AnimatedVisibility(visible = mensajeAnimado != null) {
                Surface(
                    color = if (esMensajeError) Color(0xFFFDEDEC) else Color(0xFFE8F8F5),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (esMensajeError) Icons.Default.Error else Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = if (esMensajeError) TeqErrorRed else TeqSuccessGreen
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = mensajeAnimado ?: "",
                            color = if (esMensajeError) TeqErrorRed else TeqSuccessGreen,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }

            Crossfade(
                targetState = tabSeleccionada,
                label = "transicion_tabs_admin",
                modifier = Modifier.fillMaxSize()
            ) { indice ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    when (indice) {
                        0 -> {
                            // TAB 0: FLOTA DE VEHÍCULOS (CREAR, EDITAR, ELIMINAR)
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(containerColor = Color.White),
                                elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = if (vehiculoForm.editandoId == null) {
                                            "Registrar Vehículo en Flota"
                                        } else {
                                            "Editando Vehículo (${vehiculoForm.patente})"
                                        },
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = TeqNavyDark
                                    )

                                    CampoValidado(
                                        valor = vehiculoForm.patente,
                                        onValorChange = viewModel::onVehiculoPatenteChange,
                                        etiqueta = "Patente Chilena (ej. KXYZ-89)",
                                        icono = Icons.Default.Badge,
                                        error = vehiculoForm.errores.patente
                                    )

                                    CampoValidado(
                                        valor = vehiculoForm.marcaModelo,
                                        onValorChange = viewModel::onVehiculoMarcaChange,
                                        etiqueta = "Marca y Modelo (ej. Mitsubishi L200)",
                                        icono = Icons.Default.DirectionsCar,
                                        error = vehiculoForm.errores.marcaModelo
                                    )

                                    Text(
                                        text = "Modalidad del Vehículo:",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        FilterChip(
                                            selected = vehiculoForm.tipo == "Empresa",
                                            onClick = { viewModel.onVehiculoTipoChange("Empresa") },
                                            label = { Text("Flota Empresa") }
                                        )
                                        FilterChip(
                                            selected = vehiculoForm.tipo == "Particular",
                                            onClick = { viewModel.onVehiculoTipoChange("Particular") },
                                            label = { Text("Particular (con reembolso)") }
                                        )
                                    }

                                    CampoValidado(
                                        valor = vehiculoForm.rendimientoKmL,
                                        onValorChange = viewModel::onVehiculoRendimientoChange,
                                        etiqueta = "Rendimiento Promedio (km por litro)",
                                        icono = Icons.Default.Speed,
                                        error = vehiculoForm.errores.rendimientoKmL,
                                        tipoTeclado = KeyboardType.Decimal
                                    )

                                    // ComboBox alimentado desde GET /api/usuarios (end-to-end API)
                                    ExposedDropdownMenuBox(
                                        expanded = menuTecnicoExpandido,
                                        onExpandedChange = { menuTecnicoExpandido = !menuTecnicoExpandido }
                                    ) {
                                        OutlinedTextField(
                                            value = vehiculoForm.trabajadorAsignado,
                                            onValueChange = viewModel::onVehiculoTrabajadorChange,
                                            label = { Text("Técnico Responsable Asignado") },
                                            leadingIcon = {
                                                Icon(imageVector = Icons.Default.Person, contentDescription = null)
                                            },
                                            trailingIcon = {
                                                ExposedDropdownMenuDefaults.TrailingIcon(expanded = menuTecnicoExpandido)
                                            },
                                            isError = vehiculoForm.errores.trabajadorAsignado != null,
                                            supportingText = vehiculoForm.errores.trabajadorAsignado?.let { err ->
                                                { Text(text = err, color = MaterialTheme.colorScheme.error) }
                                            },
                                            singleLine = true,
                                            modifier = Modifier
                                                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryEditable)
                                                .fillMaxWidth()
                                        )
                                        ExposedDropdownMenu(
                                            expanded = menuTecnicoExpandido,
                                            onDismissRequest = { menuTecnicoExpandido = false }
                                        ) {
                                            tecnicosRegistrados.forEach { tec ->
                                                DropdownMenuItem(
                                                    text = { Text("${tec.nombre} (${tec.correo})") },
                                                    onClick = {
                                                        viewModel.onVehiculoTrabajadorChange(tec.nombre)
                                                        menuTecnicoExpandido = false
                                                    }
                                                )
                                            }
                                        }
                                    }

                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Button(
                                            onClick = { viewModel.validarYGuardarVehiculo() },
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(48.dp)
                                        ) {
                                            Text(
                                                text = if (vehiculoForm.editandoId == null) "GUARDAR VEHÍCULO" else "ACTUALIZAR",
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                        if (vehiculoForm.editandoId != null) {
                                            OutlinedButton(
                                                onClick = { viewModel.cancelarEdicionVehiculo() },
                                                modifier = Modifier.height(48.dp)
                                            ) {
                                                Text("Cancelar")
                                            }
                                        }
                                    }
                                }
                            }

                            Text(
                                text = "Flota Activa (${vehiculos.size}):",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = TeqNavyDark
                            )
                            vehiculos.forEach { v ->
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = CardDefaults.cardColors(containerColor = Color.White)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "${v.patente} • ${v.marcaModelo} (${v.tipo})",
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = "Rendimiento: ${v.rendimientoKmL} km/L • Asignado: ${v.trabajadorAsignado}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = Color.DarkGray
                                            )
                                        }
                                        IconButton(onClick = { viewModel.cargarVehiculoParaEditar(v) }) {
                                            Icon(imageVector = Icons.Default.Edit, contentDescription = "Editar vehículo", tint = TeqNavyDark)
                                        }
                                        IconButton(onClick = { vehiculoPorEliminar = v }) {
                                            Icon(imageVector = Icons.Default.Delete, contentDescription = "Eliminar vehículo", tint = TeqErrorRed)
                                        }
                                    }
                                }
                            }
                        }

                        1 -> {
                            // TAB 1: CATASTRO DE DESTINOS / CLÍNICAS (CREAR, EDITAR, ELIMINAR)
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(containerColor = Color.White),
                                elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = if (destinoForm.editandoId == null) {
                                            "Agregar Clínica u Hospital al Catastro"
                                        } else {
                                            "Editando Destino (${destinoForm.nombre})"
                                        },
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = TeqNavyDark
                                    )

                                    CampoValidado(
                                        valor = destinoForm.nombre,
                                        onValorChange = viewModel::onDestinoNombreChange,
                                        etiqueta = "Nombre de Clínica, Hospital o Centro Diálisis",
                                        icono = Icons.Default.LocalHospital,
                                        error = destinoForm.errores.nombre
                                    )

                                    // ComboBox de ciudades alimentado desde GET /api/destinos/ciudades
                                    ExposedDropdownMenuBox(
                                        expanded = menuCiudadExpandido,
                                        onExpandedChange = { menuCiudadExpandido = !menuCiudadExpandido }
                                    ) {
                                        OutlinedTextField(
                                            value = destinoForm.ciudad,
                                            onValueChange = viewModel::onDestinoCiudadChange,
                                            label = { Text("Ciudad del Destino (Catálogo API)") },
                                            leadingIcon = {
                                                Icon(imageVector = Icons.Default.LocationCity, contentDescription = null)
                                            },
                                            trailingIcon = {
                                                ExposedDropdownMenuDefaults.TrailingIcon(expanded = menuCiudadExpandido)
                                            },
                                            isError = destinoForm.errores.ciudad != null,
                                            supportingText = destinoForm.errores.ciudad?.let { err ->
                                                { Text(text = err, color = MaterialTheme.colorScheme.error) }
                                            },
                                            singleLine = true,
                                            modifier = Modifier
                                                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryEditable)
                                                .fillMaxWidth()
                                        )
                                        ExposedDropdownMenu(
                                            expanded = menuCiudadExpandido,
                                            onDismissRequest = { menuCiudadExpandido = false }
                                        ) {
                                            ciudadesCatalogo.forEach { ciudadItem ->
                                                DropdownMenuItem(
                                                    text = { Text(ciudadItem) },
                                                    onClick = {
                                                        viewModel.onDestinoCiudadChange(ciudadItem)
                                                        menuCiudadExpandido = false
                                                    }
                                                )
                                            }
                                        }
                                    }

                                    CampoValidado(
                                        valor = destinoForm.direccion,
                                        onValorChange = viewModel::onDestinoDireccionChange,
                                        etiqueta = "Dirección del Cliente",
                                        icono = Icons.Default.Map,
                                        error = destinoForm.errores.direccion
                                    )

                                    CampoValidado(
                                        valor = destinoForm.distanciaOficialKm,
                                        onValorChange = viewModel::onDestinoDistanciaChange,
                                        etiqueta = "Distancia Oficial desde Sede Concepción (km)",
                                        icono = Icons.Default.Speed,
                                        error = destinoForm.errores.distanciaOficialKm,
                                        tipoTeclado = KeyboardType.Decimal
                                    )

                                    CampoValidado(
                                        valor = destinoForm.peajeBaseClp,
                                        onValorChange = viewModel::onDestinoPeajeChange,
                                        etiqueta = "Peaje Referencial del Tramo ($ CLP)",
                                        icono = Icons.Default.AttachMoney,
                                        error = destinoForm.errores.peajeBaseClp,
                                        tipoTeclado = KeyboardType.Number
                                    )

                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Button(
                                            onClick = { viewModel.validarYGuardarDestino() },
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(48.dp)
                                        ) {
                                            Text(
                                                text = if (destinoForm.editandoId == null) "GUARDAR DESTINO" else "ACTUALIZAR",
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                        if (destinoForm.editandoId != null) {
                                            OutlinedButton(
                                                onClick = { viewModel.cancelarEdicionDestino() },
                                                modifier = Modifier.height(48.dp)
                                            ) {
                                                Text("Cancelar")
                                            }
                                        }
                                    }
                                }
                            }

                            Text(
                                text = "Catastro Oficial de Destinos (${destinos.size}):",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = TeqNavyDark
                            )
                            destinos.forEach { d ->
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = CardDefaults.cardColors(containerColor = Color.White)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "${d.nombre} (${d.ciudad})",
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = "${d.direccion}\nDist. Oficial: ${d.distanciaOficialKm} km • Peaje Base: $${d.peajeBaseClp} CLP",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = Color.DarkGray
                                            )
                                        }
                                        IconButton(onClick = { viewModel.cargarDestinoParaEditar(d) }) {
                                            Icon(imageVector = Icons.Default.Edit, contentDescription = "Editar destino", tint = TeqNavyDark)
                                        }
                                        IconButton(onClick = { destinoPorEliminar = d }) {
                                            Icon(imageVector = Icons.Default.Delete, contentDescription = "Eliminar destino", tint = TeqErrorRed)
                                        }
                                    }
                                }
                            }
                        }

                        2 -> {
                            // TAB 2: TARIFA CENTRALIZADA + API EXTERNA PÚBLICA (MINDICADOR.CL)
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = "Fuente Pública de Referencia (API Externa)",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = TeqNavyDark
                                    )
                                    Text(
                                        text = "Consulta en tiempo real vía Retrofit el Dólar Observado y la UF en mindicador.cl para estimar la referencia vigente del litro en Biobío.",
                                        style = MaterialTheme.typography.bodySmall
                                    )

                                    OutlinedButton(
                                        onClick = { viewModel.consultarReferenciaCombustibleExterna() },
                                        enabled = !tarifaForm.consultandoApiExterna,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        if (tarifaForm.consultandoApiExterna) {
                                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text("Consultando API mindicador.cl...")
                                        } else {
                                            Icon(imageVector = Icons.Default.CloudDownload, contentDescription = null)
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text("Consultar Referencia Pública en Línea")
                                        }
                                    }

                                    tarifaForm.referenciaExterna?.let { ref ->
                                        Card(
                                            colors = CardDefaults.cardColors(containerColor = Color.White),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(12.dp),
                                                verticalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Text(
                                                    text = "Referencia Calculada: $${ref.litro93ReferencialClp} CLP / Litro",
                                                    fontWeight = FontWeight.Bold,
                                                    color = TeqSuccessGreen
                                                )
                                                Text(
                                                    text = "Dólar Observado: $${ref.valorDolarClp} CLP • UF: $${ref.valorUfClp} CLP (${ref.fechaIndicador})",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = Color.DarkGray
                                                )
                                                TextButton(
                                                    onClick = { viewModel.aplicarValorSugeridoApiExterna() }
                                                ) {
                                                    Text("Copiar $${ref.litro93ReferencialClp} CLP al formulario de tarifa")
                                                }
                                            }
                                        }
                                    }

                                    tarifaForm.errorApiExterna?.let { errExt ->
                                        Text(
                                            text = errExt,
                                            color = TeqErrorRed,
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                    }
                                }
                            }

                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(containerColor = Color.White),
                                elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text(
                                        text = "Parámetros Oficiales de Tarifa TEQMED",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = TeqNavyDark
                                    )
                                    Text(
                                        text = "Valores auditables aplicados a los nuevos traslados. Ningún técnico puede alterar estos parámetros.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color.DarkGray
                                    )

                                    HorizontalDivider()

                                    CampoValidado(
                                        valor = tarifaForm.precioCombustibleLitro,
                                        onValorChange = viewModel::onTarifaCombustibleChange,
                                        etiqueta = "Precio por Litro de Combustible ($ CLP / L)",
                                        icono = Icons.Default.LocalGasStation,
                                        error = tarifaForm.errores.precioCombustibleLitro,
                                        tipoTeclado = KeyboardType.Number
                                    )

                                    CampoValidado(
                                        valor = tarifaForm.reembolsoParticularKm,
                                        onValorChange = viewModel::onTarifaReembolsoChange,
                                        etiqueta = "Reembolso Desgaste Vehículo Particular ($ CLP / km)",
                                        icono = Icons.Default.AttachMoney,
                                        error = tarifaForm.errores.reembolsoParticularKm,
                                        tipoTeclado = KeyboardType.Number
                                    )

                                    Button(
                                        onClick = { viewModel.validarYGuardarTarifas() },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(50.dp)
                                    ) {
                                        Text(
                                            text = "ACTUALIZAR TARIFAS CENTRALIZADAS",
                                            fontWeight = FontWeight.Bold
                                        )
                                    }

                                    Text(
                                        text = "Última actualización: ${tarifas.ultimaActualizacion}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TeqSuccessGreen,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    vehiculoPorEliminar?.let { veh ->
        AlertDialog(
            onDismissRequest = { vehiculoPorEliminar = null },
            title = { Text("Confirmar Baja de Vehículo") },
            text = { Text("¿Desea eliminar el vehículo ${veh.patente} (${veh.marcaModelo}) del catálogo activo?") },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.eliminarVehiculo(veh)
                        vehiculoPorEliminar = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = TeqErrorRed)
                ) {
                    Text("Eliminar")
                }
            },
            dismissButton = {
                TextButton(onClick = { vehiculoPorEliminar = null }) {
                    Text("Cancelar")
                }
            }
        )
    }

    destinoPorEliminar?.let { dest ->
        AlertDialog(
            onDismissRequest = { destinoPorEliminar = null },
            title = { Text("Confirmar Eliminación de Destino") },
            text = { Text("¿Desea eliminar '${dest.nombre}' (${dest.ciudad}) del catastro oficial?") },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.eliminarDestino(dest)
                        destinoPorEliminar = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = TeqErrorRed)
                ) {
                    Text("Eliminar")
                }
            },
            dismissButton = {
                TextButton(onClick = { destinoPorEliminar = null }) {
                    Text("Cancelar")
                }
            }
        )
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
