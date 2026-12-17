package com.teqmed.teqruta.model

// ============================================================================
// 1. LOGIN, REGISTRO Y RECUPERACIÓN DE CONTRASEÑA
// ============================================================================
enum class ModoAutenticacion {
    LOGIN,
    REGISTRO,
    RECUPERAR_CLAVE
}

data class LoginErrores(
    val nombre: String? = null,
    val correo: String? = null,
    val clave: String? = null,
    val confirmarClave: String? = null,
    val general: String? = null
)

data class LoginUiState(
    val modo: ModoAutenticacion = ModoAutenticacion.LOGIN,
    val nombre: String = "",
    val correo: String = "",
    val clave: String = "",
    val confirmarClave: String = "",
    val rolSeleccionado: RolUsuario = RolUsuario.TECNICO,
    val procesando: Boolean = false,
    val mensajeExito: String? = null,
    val errores: LoginErrores = LoginErrores()
) {
    val esModoRegistro: Boolean get() = modo == ModoAutenticacion.REGISTRO
    val esModoRecuperacion: Boolean get() = modo == ModoAutenticacion.RECUPERAR_CLAVE
}

// ============================================================================
// 2. EDICIÓN DE PERFIL DE USUARIO Y CONEXIÓN NGROK
// ============================================================================
data class PerfilUiState(
    val nombre: String = "",
    val claveActual: String = "",
    val nuevaClave: String = "",
    val errorNombre: String? = null,
    val errorClaveActual: String? = null,
    val errorNuevaClave: String? = null,
    val guardando: Boolean = false
)

data class ConexionServidorUiState(
    val urlServidor: String = "http://10.0.2.2:8080/",
    val conectadoOnline: Boolean = false,
    val probandoConexion: Boolean = false,
    val estadoMensaje: String = "Modo local activo (listo para conectar a Spring Boot / ngrok)",
    val errorUrl: String? = null
)

// ============================================================================
// 3. FORMULARIO DE INICIO Y FINALIZACIÓN DE VIAJE
// ============================================================================
data class ViajeErrores(
    val destinoId: String? = null,
    val vehiculoPatente: String? = null,
    val odometroInicial: String? = null,
    val odometroFinal: String? = null,
    val peajesClp: String? = null,
    val justificacion: String? = null,
    val fotoRespaldo: String? = null,
    val general: String? = null
)

data class ViajeUiState(
    val destinoId: String = "",
    val vehiculoPatente: String = "",
    val odometroInicial: String = "",
    val odometroFinal: String = "",
    val peajesClp: String = "0",
    val justificacion: String = "",
    val fotoUri: String = "",
    val gpsActual: String = "Lat: -36.8269, Lon: -73.0497 (Sede Concepción)",
    val guardando: Boolean = false,
    val errores: ViajeErrores = ViajeErrores()
)

// ============================================================================
// 4. FORMULARIOS DEL PANEL DE ADMINISTRADOR
// ============================================================================
data class VehiculoErrores(
    val patente: String? = null,
    val marcaModelo: String? = null,
    val rendimientoKmL: String? = null,
    val trabajadorAsignado: String? = null
)

data class VehiculoFormUiState(
    val editandoId: String? = null,
    val patente: String = "",
    val marcaModelo: String = "",
    val tipo: String = "Empresa",
    val rendimientoKmL: String = "",
    val trabajadorAsignado: String = "",
    val errores: VehiculoErrores = VehiculoErrores()
)

data class DestinoErrores(
    val nombre: String? = null,
    val ciudad: String? = null,
    val direccion: String? = null,
    val distanciaOficialKm: String? = null,
    val peajeBaseClp: String? = null
)

data class DestinoFormUiState(
    val editandoId: String? = null,
    val nombre: String = "",
    val ciudad: String = "Concepción",
    val direccion: String = "",
    val distanciaOficialKm: String = "",
    val peajeBaseClp: String = "0",
    val errores: DestinoErrores = DestinoErrores()
)

data class TarifaErrores(
    val precioCombustibleLitro: String? = null,
    val reembolsoParticularKm: String? = null
)

data class TarifaFormUiState(
    val precioCombustibleLitro: String = "1320",
    val reembolsoParticularKm: String = "150",
    val consultandoApiExterna: Boolean = false,
    val referenciaExterna: ReferenciaCombustibleExterna? = null,
    val errorApiExterna: String? = null,
    val errores: TarifaErrores = TarifaErrores()
)
