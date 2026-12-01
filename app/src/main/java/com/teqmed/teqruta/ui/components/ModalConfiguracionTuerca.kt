package com.teqmed.teqruta.ui.components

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
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.Link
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
                text = "Sesión y Servidor API REST",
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
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Person,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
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
                    }
                }

                HorizontalDivider()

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
                    text = "Combustible: $${tarifas.precioCombustibleLitro}/L • Particular: $${tarifas.reembolsoParticularKm}/km",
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
