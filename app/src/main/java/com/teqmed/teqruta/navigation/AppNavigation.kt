package com.teqmed.teqruta.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.teqmed.teqruta.model.RolUsuario
import com.teqmed.teqruta.ui.screen.AdminPanelScreen
import com.teqmed.teqruta.ui.screen.FichaDetalleTrasladoScreen
import com.teqmed.teqruta.ui.screen.FormularioViajeScreen
import com.teqmed.teqruta.ui.screen.GerenciaFinanzasScreen
import com.teqmed.teqruta.ui.screen.JefeServicioScreen
import com.teqmed.teqruta.ui.screen.LoginRegistroScreen
import com.teqmed.teqruta.ui.screen.MapaConductorScreen
import com.teqmed.teqruta.viewmodel.TeqRutaViewModel

@Composable
fun AppNavigation(
    modifier: Modifier = Modifier,
    teqRutaViewModel: TeqRutaViewModel = viewModel()
) {
    val navController = rememberNavController()
    val cargando by teqRutaViewModel.cargandoDatos.collectAsState()
    val usuarioActual by teqRutaViewModel.usuarioActual.collectAsState()

    if (cargando) {
        Box(
            modifier = modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator()
        }
    } else {
        // Fijar startDestination solo al montar el grafo para evitar recomposiciones anomalas de NavHost
        val destinoInicial = remember {
            rutaPorRol(usuarioActual?.rol)
        }

        NavHost(
            navController = navController,
            startDestination = destinoInicial,
            modifier = modifier
        ) {
            composable(route = "login") {
                LoginRegistroScreen(
                    navController = navController,
                    viewModel = teqRutaViewModel
                )
            }

            composable(route = "mapa_conductor") {
                GuardiaRol(
                    rolRequerido = RolUsuario.TECNICO,
                    rolActual = usuarioActual?.rol,
                    onRedirigir = { destino ->
                        navController.navigate(destino) { popUpTo(0) { inclusive = true } }
                    }
                ) {
                    MapaConductorScreen(
                        navController = navController,
                        viewModel = teqRutaViewModel
                    )
                }
            }

            composable(route = "formulario_viaje") {
                GuardiaRol(
                    rolRequerido = RolUsuario.TECNICO,
                    rolActual = usuarioActual?.rol,
                    onRedirigir = { destino ->
                        navController.navigate(destino) { popUpTo(0) { inclusive = true } }
                    }
                ) {
                    FormularioViajeScreen(
                        navController = navController,
                        viewModel = teqRutaViewModel
                    )
                }
            }

            composable(route = "panel_admin") {
                GuardiaRol(
                    rolRequerido = RolUsuario.ADMIN,
                    rolActual = usuarioActual?.rol,
                    onRedirigir = { destino ->
                        navController.navigate(destino) { popUpTo(0) { inclusive = true } }
                    }
                ) {
                    AdminPanelScreen(
                        navController = navController,
                        viewModel = teqRutaViewModel
                    )
                }
            }

            composable(route = "jefe_servicio") {
                GuardiaRol(
                    rolRequerido = RolUsuario.JEFE_SERVICIO,
                    rolActual = usuarioActual?.rol,
                    onRedirigir = { destino ->
                        navController.navigate(destino) { popUpTo(0) { inclusive = true } }
                    }
                ) {
                    JefeServicioScreen(
                        navController = navController,
                        viewModel = teqRutaViewModel
                    )
                }
            }

            composable(route = "finanzas") {
                GuardiaRol(
                    rolRequerido = RolUsuario.FINANZAS,
                    rolActual = usuarioActual?.rol,
                    onRedirigir = { destino ->
                        navController.navigate(destino) { popUpTo(0) { inclusive = true } }
                    }
                ) {
                    GerenciaFinanzasScreen(
                        navController = navController,
                        viewModel = teqRutaViewModel
                    )
                }
            }

            composable(
                route = "ficha_detalle/{trasladoId}",
                arguments = listOf(navArgument("trasladoId") { type = NavType.StringType })
            ) { backStackEntry ->
                if (usuarioActual == null) {
                    LaunchedEffect(Unit) {
                        navController.navigate("login") { popUpTo(0) { inclusive = true } }
                    }
                } else {
                    val trasladoId = backStackEntry.arguments?.getString("trasladoId") ?: ""
                    FichaDetalleTrasladoScreen(
                        trasladoId = trasladoId,
                        navController = navController,
                        viewModel = teqRutaViewModel
                    )
                }
            }
        }
    }
}

private fun rutaPorRol(rol: RolUsuario?): String {
    return when (rol) {
        RolUsuario.TECNICO -> "mapa_conductor"
        RolUsuario.JEFE_SERVICIO -> "jefe_servicio"
        RolUsuario.FINANZAS -> "finanzas"
        RolUsuario.ADMIN -> "panel_admin"
        null -> "login"
    }
}

@Composable
private fun GuardiaRol(
    rolRequerido: RolUsuario,
    rolActual: RolUsuario?,
    onRedirigir: (String) -> Unit,
    contenido: @Composable () -> Unit
) {
    if (rolActual != rolRequerido) {
        LaunchedEffect(rolActual) {
            onRedirigir(rutaPorRol(rolActual))
        }
    } else {
        contenido()
    }
}
