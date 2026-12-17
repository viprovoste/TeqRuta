package com.teqmed.teqruta.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.unit.dp
import com.teqmed.teqruta.model.ParametrosTarifa
import com.teqmed.teqruta.model.Usuario
import com.teqmed.teqruta.ui.theme.TeqErrorRed
import com.teqmed.teqruta.ui.theme.TeqSuccessGreen
import com.teqmed.teqruta.ui.theme.TeqWarningOrange
import com.teqmed.teqruta.viewmodel.TeqRutaViewModel

@Composable
fun ModalConfiguracionTuerca(
    usuario: Usuario?,
    tarifas: ParametrosTarifa,
    pendientesSync: Int,
    sincronizando: Boolean,
    viewModel: TeqRutaViewModel,
    onSincronizarClick: () -> Unit,
    onCerrarSesionClick: () -> Unit,
    onDismiss: () -> Unit
) {
    val conexionState by viewModel.conexionState.collectAsState()
    val perfilState by viewModel.perfilState.collectAsState()
    var mostrarEdicionPerfil by rememberSaveable { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Default.Settings,
                contentDescription = "Configuración",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(30.dp)
            )
        },
        title = {
            Text(
                text = "Sesión, Perfil y Servidor API",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // 1. Datos del usuario activo y edición de perfil
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Person,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = usuario?.nombre ?: "Usuario Activo",
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Text(
                                    text = "${usuario?.correo ?: ""}\nRol: ${usuario?.rol?.etiqueta ?: ""}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                            TextButton(
                                onClick = {
                                    if (!mostrarEdicionPerfil) viewModel.prepararEdicionPerfil()
                                    mostrarEdicionPerfil = !mostrarEdicionPerfil
                                }
                            ) {
                                Icon(imageVector = Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(if (mostrarEdicionPerfil) "Ocultar" else "Editar")
                            }
                        }

                        AnimatedVisibility(visible = mostrarEdicionPerfil) {
                            Column(
                                modifier = Modifier.padding(top = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                HorizontalDivider()
                                CampoValidado(
                                    valor = perfilState.nombre,
                                    onValorChange = viewModel::onPerfilNombreChange,
                                    etiqueta = "Nombre Completo",
                                    icono = Icons.Default.Badge,
                                    error = perfilState.errorNombre
                                )
                                CampoValidado(
                                    valor = perfilState.claveActual,
                                    onValorChange = viewModel::onPerfilClaveActualChange,
                                    etiqueta = "Contraseña Actual (solo si cambia clave)",
                                    icono = Icons.Default.Lock,
                                    esPassword = true,
                                    mostrarCheckValido = false,
                                    error = perfilState.errorClaveActual
                                )
                                CampoValidado(
                                    valor = perfilState.nuevaClave,
                                    onValorChange = viewModel::onPerfilNuevaClaveChange,
                                    etiqueta = "Nueva Contraseña (opcional)",
                                    icono = Icons.Default.Lock,
                                    esPassword = true,
                                    error = perfilState.errorNuevaClave
                                )
                                Button(
                                    onClick = {
                                        viewModel.guardarCambiosPerfil {
                                            mostrarEdicionPerfil = false
                                        }
                                    },
                                    enabled = !perfilState.guardando,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(if (perfilState.guardando) "Guardando..." else "Guardar Cambios de Perfil")
                                }
                            }
                        }
                    }
                }

                HorizontalDivider()

                // 2. Conexión API REST (Spring Boot / túnel ngrok)
                Text(
                    text = "Conexión API REST (Emulador o Ngrok):",
                    fontWeight = FontWeight.SemiBold,
                    style = MaterialTheme.typography.bodyMedium
                )
                Text(
                    text = conexionState.estadoMensaje,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (conexionState.conectadoOnline) TeqSuccessGreen else TeqWarningOrange,
                    fontWeight = FontWeight.SemiBold
                )
                CampoValidado(
                    valor = conexionState.urlServidor,
                    onValorChange = viewModel::onUrlServidorChange,
                    etiqueta = "URL Backend (ej. https://xxxx.ngrok-free.app)",
                    icono = Icons.Default.Link,
                    error = conexionState.errorUrl,
                    tipoTeclado = KeyboardType.Uri
                )
                OutlinedButton(
                    onClick = { viewModel.guardarYProbarUrlServidor() },
                    enabled = !conexionState.probandoConexion,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (conexionState.probandoConexion) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Verificando servidor...")
                    } else {
                        Text("Guardar URL y Probar Conexión")
                    }
                }

                // Sincronización bidireccional
                OutlinedButton(
                    onClick = onSincronizarClick,
                    enabled = !sincronizando,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (sincronizando) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Sincronizando con servidor...")
                    } else {
                        Icon(
                            imageVector = if (pendientesSync > 0) Icons.Default.CloudSync else Icons.Default.CloudDone,
                            contentDescription = null,
                            tint = if (pendientesSync > 0) MaterialTheme.colorScheme.primary else TeqSuccessGreen
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            if (pendientesSync > 0) "Sincronizar Ahora ($pendientesSync pendientes)"
                            else "Actualizar Datos desde Servidor"
                        )
                    }
                }

                HorizontalDivider()

                Text(
                    text = "Tarifa Combustible: $${tarifas.precioCombustibleLitro}/L • Particular: $${tarifas.reembolsoParticularKm}/km",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.DarkGray
                )

                Spacer(modifier = Modifier.height(2.dp))

                Button(
                    onClick = onCerrarSesionClick,
                    colors = ButtonDefaults.buttonColors(containerColor = TeqErrorRed),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(imageVector = Icons.AutoMirrored.Filled.ExitToApp, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Cerrar Sesión", color = Color.White, fontWeight = FontWeight.Bold)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Cerrar")
            }
        }
    )
}
