package com.teqmed.teqruta.ui.screen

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
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.SettingsEthernet
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.teqmed.teqruta.model.RolUsuario
import com.teqmed.teqruta.ui.components.CampoValidado
import com.teqmed.teqruta.ui.theme.TeqNavyDark
import com.teqmed.teqruta.ui.theme.TeqNavyPrimary
import com.teqmed.teqruta.ui.theme.TeqSuccessGreen
import com.teqmed.teqruta.ui.theme.TeqTealSecondary
import com.teqmed.teqruta.ui.theme.TeqWarningOrange
import com.teqmed.teqruta.viewmodel.TeqRutaViewModel

@Composable
fun LoginRegistroScreen(
    navController: NavController,
    viewModel: TeqRutaViewModel
) {
    val estado by viewModel.loginState.collectAsState()
    val conexion by viewModel.conexionState.collectAsState()
    var mostrarPanelServidor by rememberSaveable { mutableStateOf(false) }

    val colorBoton by animateColorAsState(
        targetValue = if (estado.esModoRegistro) TeqTealSecondary else TeqNavyPrimary,
        animationSpec = tween(durationMillis = 350),
        label = "color_boton_login"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Surface(
            color = TeqNavyDark,
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier.size(68.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Default.LocalShipping,
                    contentDescription = "Logo TeqRuta",
                    tint = Color.White,
                    modifier = Modifier.size(38.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Text(
            text = "TeqRuta – TEQMED SpA",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = TeqNavyDark
        )
        Text(
            text = "Control y Auditoría de Traslados en Terreno (Región del Biobío)",
            style = MaterialTheme.typography.bodySmall,
            color = Color.DarkGray,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(8.dp))

        // Configuración rápida de URL para conectar celular por ngrok antes de hacer login
        Surface(
            color = if (conexion.conectadoOnline) Color(0xFFE8F8F5) else Color(0xFFFFF3E0),
            shape = RoundedCornerShape(20.dp)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.SettingsEthernet,
                    contentDescription = null,
                    tint = if (conexion.conectadoOnline) TeqSuccessGreen else TeqWarningOrange,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (conexion.conectadoOnline) "API REST Conectada" else "Modo Local / Configurar Ngrok",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (conexion.conectadoOnline) TeqSuccessGreen else TeqWarningOrange
                )
                TextButton(onClick = { mostrarPanelServidor = !mostrarPanelServidor }) {
                    Text(
                        text = if (mostrarPanelServidor) "Ocultar" else "Cambiar URL",
                        style = MaterialTheme.typography.labelSmall
                    )
                }
            }
        }

        AnimatedVisibility(visible = mostrarPanelServidor) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "URL de Servidor Spring Boot / Ngrok",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = TeqNavyDark
                    )
                    Text(
                        text = "En emulador usa http://10.0.2.2:8080/ • En celular físico pega tu enlace https://xxxx.ngrok-free.app",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.DarkGray
                    )
                    CampoValidado(
                        valor = conexion.urlServidor,
                        onValorChange = viewModel::onUrlServidorChange,
                        etiqueta = "Dirección del Servidor",
                        icono = Icons.Default.Link,
                        error = conexion.errorUrl,
                        tipoTeclado = KeyboardType.Uri
                    )
                    OutlinedButton(
                        onClick = { viewModel.guardarYProbarUrlServidor() },
                        enabled = !conexion.probandoConexion,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(if (conexion.probandoConexion) "Probando conexión..." else "Guardar y Verificar Conexión")
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                TabRow(selectedTabIndex = if (estado.esModoRegistro) 1 else 0) {
                    Tab(
                        selected = !estado.esModoRegistro,
                        onClick = { viewModel.onModoRegistroChange(false) },
                        text = { Text("Iniciar Sesión", fontWeight = FontWeight.SemiBold) }
                    )
                    Tab(
                        selected = estado.esModoRegistro,
                        onClick = { viewModel.onModoRegistroChange(true) },
                        text = { Text("Registrar Usuario", fontWeight = FontWeight.SemiBold) }
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                AnimatedVisibility(visible = estado.esModoRegistro) {
                    Column {
                        CampoValidado(
                            valor = estado.nombre,
                            onValorChange = viewModel::onLoginNombreChange,
                            etiqueta = "Nombre Completo del Trabajador",
                            icono = Icons.Default.Badge,
                            error = estado.errores.nombre
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                    }
                }

                CampoValidado(
                    valor = estado.correo,
                    onValorChange = viewModel::onLoginCorreoChange,
                    etiqueta = "Usuario / Correo (@teqmed.cl)",
                    icono = Icons.Default.Email,
                    error = estado.errores.correo,
                    tipoTeclado = KeyboardType.Email
                )

                Spacer(modifier = Modifier.height(8.dp))

                CampoValidado(
                    valor = estado.clave,
                    onValorChange = viewModel::onLoginClaveChange,
                    etiqueta = "Contraseña (mín. 6 caracteres)",
                    icono = Icons.Default.Lock,
                    error = estado.errores.clave,
                    esPassword = true,
                    tipoTeclado = KeyboardType.Password
                )

                AnimatedVisibility(visible = estado.esModoRegistro) {
                    Column(modifier = Modifier.padding(top = 8.dp)) {
                        CampoValidado(
                            valor = estado.confirmarClave,
                            onValorChange = viewModel::onLoginConfirmarClaveChange,
                            etiqueta = "Confirmar Contraseña",
                            icono = Icons.Default.Lock,
                            error = estado.errores.confirmarClave,
                            esPassword = true,
                            tipoTeclado = KeyboardType.Password
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Seleccione el Perfil del Usuario:",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            RolUsuario.entries.forEach { rol ->
                                FilterChip(
                                    selected = estado.rolSeleccionado == rol,
                                    onClick = { viewModel.onLoginRolChange(rol) },
                                    label = { Text(rol.etiqueta) },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Default.Person,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                }

                AnimatedVisibility(visible = estado.errores.general != null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp)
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
                            text = estado.errores.general ?: "",
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Button(
                    onClick = {
                        viewModel.autenticarORegistrar { usuarioAutenticado ->
                            val rutaDestino = when (usuarioAutenticado.rol) {
                                RolUsuario.TECNICO -> "mapa_conductor"
                                RolUsuario.JEFE_SERVICIO -> "jefe_servicio"
                                RolUsuario.ADMIN -> "panel_admin"
                            }
                            navController.navigate(rutaDestino) {
                                popUpTo("login") { inclusive = true }
                                launchSingleTop = true
                            }
                        }
                    },
                    enabled = !estado.procesando,
                    colors = ButtonDefaults.buttonColors(containerColor = colorBoton),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                ) {
                    if (estado.procesando) {
                        CircularProgressIndicator(
                            color = Color.White,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("VALIDANDO...", fontWeight = FontWeight.Bold)
                    } else {
                        Text(
                            text = if (estado.esModoRegistro) "REGISTRAR E INGRESAR" else "INGRESAR A TEQRUTA",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Cuentas Pre-cargadas (Toque para autocompletar):",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = TeqNavyDark
                )
                HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    AssistChip(
                        onClick = { viewModel.rellenarCredencialesDemo(RolUsuario.TECNICO) },
                        label = { Text("Técnico") }
                    )
                    AssistChip(
                        onClick = { viewModel.rellenarCredencialesDemo(RolUsuario.JEFE_SERVICIO) },
                        label = { Text("Jefe Serv.") }
                    )
                    AssistChip(
                        onClick = { viewModel.rellenarCredencialesDemo(RolUsuario.ADMIN) },
                        label = { Text("Admin") }
                    )
                }
            }
        }
    }
}
