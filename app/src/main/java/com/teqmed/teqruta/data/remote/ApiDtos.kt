package com.teqmed.teqruta.data.remote

import com.teqmed.teqruta.model.RolUsuario
import com.teqmed.teqruta.model.Usuario

data class LoginRequestDto(
    val correo: String,
    val clave: String
)

data class RegistroRequestDto(
    val nombre: String,
    val correo: String,
    val clave: String,
    val rol: RolUsuario
)

data class RecuperarClaveRequestDto(
    val correo: String,
    val nombreVerificacion: String,
    val nuevaClave: String
)

data class ActualizarPerfilRequestDto(
    val nombre: String,
    val claveActual: String,
    val nuevaClave: String
)

data class UsuarioRemotoDto(
    val id: String,
    val nombre: String,
    val correo: String,
    val rol: RolUsuario
) {
    fun aDominio(claveLocal: String = ""): Usuario {
        return Usuario(
            id = id,
            nombre = nombre,
            correo = correo,
            clave = claveLocal,
            rol = rol
        )
    }
}

data class AuthResponseDto(
    val token: String,
    val usuario: UsuarioRemotoDto
)

data class IniciarViajeRequestDto(
    val id: String,
    val destinoId: String,
    val vehiculoPatente: String,
    val odometroInicial: Int,
    val gpsInicio: String,
    val fotoUri: String,
    val fechaHoraInicio: String
)

data class FinalizarViajeRequestDto(
    val odometroFinal: Int,
    val peajesClp: Int,
    val gpsFin: String,
    val fotoUri: String,
    val justificacionTecnico: String,
    val fechaHoraFin: String
)

data class AuditarTrasladoRequestDto(
    val aprobar: Boolean,
    val comentarioAuditoria: String
)

data class VehiculoRequestDto(
    val patente: String,
    val marcaModelo: String,
    val tipo: String,
    val rendimientoKmL: Double,
    val trabajadorAsignado: String
)

data class DestinoRequestDto(
    val nombre: String,
    val ciudad: String,
    val direccion: String,
    val distanciaOficialKm: Double,
    val peajeBaseClp: Int,
    val latitudRef: Double = -36.8269,
    val longitudRef: Double = -73.0497
)

data class TarifaRequestDto(
    val precioCombustibleLitro: Int,
    val reembolsoParticularKm: Int
)

data class HealthResponseDto(
    val estado: String,
    val servicio: String,
    val horaServidor: String
)

// Modelos para API publica externa https://mindicador.cl/api
data class IndicadorItemDto(
    val codigo: String? = null,
    val nombre: String? = null,
    val fecha: String? = null,
    val valor: Double? = null
)

data class MindicadorResponseDto(
    val version: String? = null,
    val dolar: IndicadorItemDto? = null,
    val uf: IndicadorItemDto? = null,
    val utm: IndicadorItemDto? = null
)
