package com.teqmed.teqruta.model

import java.util.Locale
import kotlin.math.roundToInt

/**
 * Los 4 perfiles del Caso TeqRuta (TEQMED SpA) con privilegios diferenciados:
 * - TECNICO: Registra apertura y cierre de sus propios traslados en terreno.
 * - JEFE_SERVICIO: Revisa evidencias, desviaciones (>15%) y aprueba o rechaza traslados cerrados.
 * - FINANZAS: Consulta costos reales por cliente, tecnico y vehiculo para evaluar contratos.
 * - ADMIN: Mantiene actualizados vehiculos, destinos (clinicas) y tarifas de combustible.
 */
enum class RolUsuario(val etiqueta: String) {
    TECNICO("Técnico de Servicio"),
    JEFE_SERVICIO("Jefe de Servicio Técnico"),
    FINANZAS("Gerencia y Finanzas"),
    ADMIN("Administrador del Sistema")
}

data class Usuario(
    val id: String,
    val nombre: String,
    val correo: String,
    val clave: String = "",
    val rol: RolUsuario
)

data class Vehiculo(
    val id: String,
    val patente: String,
    val marcaModelo: String,
    val tipo: String, // "Empresa" o "Particular"
    val rendimientoKmL: Double,
    val trabajadorAsignado: String
) {
    fun crearCalculadora(tarifa: ParametrosTarifa): CalculadoraCostoMovilizacion {
        return if (tipo.equals("Particular", ignoreCase = true)) {
            CalculadoraVehiculoParticular(
                rendimientoKmL = rendimientoKmL,
                precioLitroClp = tarifa.precioCombustibleLitro,
                reembolsoPorKmClp = tarifa.reembolsoParticularKm
            )
        } else {
            CalculadoraFlotaEmpresa(
                rendimientoKmL = rendimientoKmL,
                precioLitroClp = tarifa.precioCombustibleLitro
            )
        }
    }
}

/**
 * Jerarquia POO con herencia y polimorfismo para el calculo auditable de movilizacion.
 * Los vehiculos de flota empresa solo consideran combustible + peajes, mientras que
 * los vehiculos particulares agregan reembolso por desgaste por kilometro recorrido.
 */
abstract class CalculadoraCostoMovilizacion(
    val rendimientoKmL: Double,
    val precioLitroClp: Int
) {
    fun calcularCostoCombustible(kmRecorridos: Int): Int {
        if (kmRecorridos <= 0 || rendimientoKmL <= 0.0) return 0
        val litros = kmRecorridos.toDouble() / rendimientoKmL
        return (litros * precioLitroClp).roundToInt()
    }

    open fun calcularDesgasteParticular(kmRecorridos: Int): Int = 0

    abstract fun descripcionModalidad(): String

    fun calcularCostoTotal(kmRecorridos: Int, peajesClp: Int): Int {
        val peajesSeguros = peajesClp.coerceAtLeast(0)
        return calcularCostoCombustible(kmRecorridos) + calcularDesgasteParticular(kmRecorridos) + peajesSeguros
    }
}

class CalculadoraFlotaEmpresa(
    rendimientoKmL: Double,
    precioLitroClp: Int
) : CalculadoraCostoMovilizacion(rendimientoKmL, precioLitroClp) {
    override fun descripcionModalidad(): String = "Flota TEQMED (Combustible + Peajes)"
}

class CalculadoraVehiculoParticular(
    rendimientoKmL: Double,
    precioLitroClp: Int,
    val reembolsoPorKmClp: Int
) : CalculadoraCostoMovilizacion(rendimientoKmL, precioLitroClp) {
    override fun calcularDesgasteParticular(kmRecorridos: Int): Int {
        if (kmRecorridos <= 0) return 0
        return kmRecorridos * reembolsoPorKmClp.coerceAtLeast(0)
    }

    override fun descripcionModalidad(): String =
        "Vehículo Particular (Combustible + Desgaste $$reembolsoPorKmClp/km + Peajes)"
}

data class DestinoClinica(
    val id: String,
    val nombre: String,
    val ciudad: String,
    val direccion: String,
    val distanciaOficialKm: Double,
    val peajeBaseClp: Int,
    val latitudRef: Double = -36.8269,
    val longitudRef: Double = -73.0497
)

data class ParametrosTarifa(
    val precioCombustibleLitro: Int = 1320,
    val reembolsoParticularKm: Int = 150,
    val ultimaActualizacion: String = "28-11-2026 08:30 (CNE Biobío)"
)

enum class EstadoAuditoria(val etiqueta: String) {
    EN_RUTA("En Ruta"),
    VALIDADO("Validado Automático"),
    CON_DESVIACION("Con Desviación (>15%)"),
    APROBADO("Aprobado por Jefe"),
    RECHAZADO("Rechazado / Observado")
}

data class Traslado(
    val id: String,
    val tecnicoNombre: String,
    val tecnicoCorreo: String,
    val destinoId: String,
    val destinoNombre: String,
    val destinoCiudad: String,
    val distanciaOficialKm: Double,
    val vehiculoPatente: String,
    val vehiculoMarca: String,
    val vehiculoTipo: String,
    val rendimientoAplicado: Double,
    val tarifaCombustibleAplicada: Int,
    val reembolsoKmAplicado: Int,
    val fechaHoraInicio: String,
    val fechaHoraFin: String = "",
    val odometroInicial: Int,
    val odometroFinal: Int = 0,
    val peajesClp: Int = 0,
    val gpsInicio: String,
    val gpsFin: String = "",
    val fotoUri: String = "",
    val kmDeclarados: Int = 0,
    val porcentajeDesviacion: Double = 0.0,
    val tieneDesviacion: Boolean = false,
    val justificacionTecnico: String = "",
    val costoCombustibleClp: Int = 0,
    val costoDesgasteParticularClp: Int = 0,
    val costoTotalClp: Int = 0,
    val estadoAuditoria: EstadoAuditoria = EstadoAuditoria.EN_RUTA,
    val comentarioAuditoria: String = "",
    val auditadoPor: String = "",
    val sincronizado: Boolean = false
)

/**
 * Datos obtenidos desde la API publica externa (mindicador.cl) para calcular
 * el valor referencial del litro de combustible en la Region del Biobio.
 */
data class ReferenciaCombustibleExterna(
    val valorDolarClp: Double,
    val valorUfClp: Double,
    val fechaIndicador: String,
    val litro93ReferencialClp: Int,
    val fuente: String = "mindicador.cl (Banco Central / Ref. ENAP Biobío)"
)

/**
 * Motor centralizado de validaciones y reglas de negocio desacoplado de la interfaz.
 * Previene entradas invalidas, desbordamientos numericos, retroceso de odometro y errores de usuario.
 */
object ValidadorTeqRuta {

    const val MAX_ODOMETRO_KM = 1_500_000
    const val MAX_KM_UN_VIAJE = 2_000
    const val MAX_PEAJES_CLP = 150_000
    const val UMBRAL_DESVIACION_PCT = 15.0

    private val REGEX_CORREO = Regex("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")
    private val REGEX_PATENTE_CHILENA = Regex("^([A-Z]{4}[0-9]{2}|[A-Z]{2}[0-9]{4})$")

    fun validarNombrePersona(nombre: String): String? {
        val limpio = nombre.trim().replace(Regex("\\s+"), " ")
        return when {
            limpio.isBlank() -> "Debe ingresar el nombre completo"
            limpio.length < 3 -> "El nombre debe tener al menos 3 caracteres"
            limpio.length > 80 -> "El nombre es demasiado extenso (máx. 80 caracteres)"
            !limpio.any { it.isLetter() } -> "El nombre debe contener letras válidas"
            else -> null
        }
    }

    fun validarCorreo(correo: String): String? {
        val limpio = correo.trim()
        return when {
            limpio.isBlank() -> "Debe ingresar su correo electrónico"
            limpio.contains(" ") -> "El correo no puede contener espacios"
            !REGEX_CORREO.matches(limpio) -> "Formato de correo inválido (ejemplo: nombre@teqmed.cl)"
            else -> null
        }
    }

    fun validarClave(clave: String): String? {
        return when {
            clave.isBlank() -> "Debe ingresar su contraseña"
            clave.length < 6 -> "La contraseña debe tener al menos 6 caracteres"
            clave.length > 64 -> "La contraseña no debe superar los 64 caracteres"
            else -> null
        }
    }

    fun normalizarPatente(entrada: String): String {
        val alfanumerico = entrada.uppercase(Locale.ROOT).filter { it.isLetterOrDigit() }
        return if (alfanumerico.length == 6) {
            "${alfanumerico.substring(0, 4)}-${alfanumerico.substring(4)}"
        } else {
            entrada.trim().uppercase(Locale.ROOT)
        }
    }

    fun validarPatenteChilena(patente: String): String? {
        val soloLetrasNumeros = patente.uppercase(Locale.ROOT).filter { it.isLetterOrDigit() }
        return when {
            soloLetrasNumeros.isBlank() -> "Debe ingresar la patente del vehículo"
            !REGEX_PATENTE_CHILENA.matches(soloLetrasNumeros) ->
                "Formato de patente inválido. Use formato chileno (ej. KXYZ-89 o AB-1234)"
            else -> null
        }
    }

    fun validarOdometroInicial(texto: String, ultimoOdometroVehiculo: Int): String? {
        val limpio = texto.trim()
        if (limpio.isBlank()) return "El odómetro inicial es obligatorio"
        val numero = limpio.toLongOrNull()
            ?: return "Ingrese solo números enteros válidos en el odómetro"
        return when {
            numero <= 0L -> "El odómetro inicial debe ser mayor a 0 km"
            numero > MAX_ODOMETRO_KM -> "Valor fuera de rango real (máx. 1.500.000 km)"
            numero < ultimoOdometroVehiculo ->
                "No puede ser menor al último kilometraje del vehículo ($ultimoOdometroVehiculo km)"
            else -> null
        }
    }

    fun validarOdometroFinal(texto: String, odometroInicial: Int): String? {
        val limpio = texto.trim()
        if (limpio.isBlank()) return "Debe ingresar el odómetro final al terminar la visita"
        val numero = limpio.toLongOrNull()
            ?: return "Ingrese solo números enteros válidos en el odómetro"
        return when {
            numero <= odometroInicial ->
                "El odómetro final debe ser mayor al inicial ($odometroInicial km)"
            numero - odometroInicial > MAX_KM_UN_VIAJE ->
                "Diferencia excesiva (${numero - odometroInicial} km en un viaje). Revise si digitó un número de más"
            numero > MAX_ODOMETRO_KM ->
                "Valor fuera de rango real (máx. 1.500.000 km)"
            else -> null
        }
    }

    fun validarPeajes(texto: String): String? {
        val limpio = texto.trim()
        if (limpio.isBlank()) return "Ingrese 0 si no pagó peajes en el tramo"
        val monto = limpio.toLongOrNull()
            ?: return "Ingrese un monto numérico válido en pesos"
        return when {
            monto < 0L -> "El monto de peajes no puede ser negativo"
            monto > MAX_PEAJES_CLP -> "Monto de peajes excesivo (máx. $150.000 CLP). Revise los ceros digitados"
            else -> null
        }
    }

    fun calcularPorcentajeDesviacion(kmDeclarados: Int, distanciaOficialKm: Double): Double {
        if (kmDeclarados <= 0 || distanciaOficialKm <= 0.0) return 0.0
        val raw = ((kmDeclarados - distanciaOficialKm) / distanciaOficialKm) * 100.0
        return (raw * 10.0).roundToInt() / 10.0
    }

    fun validarJustificacion(justificacion: String, porcentajeDesviacion: Double): String? {
        if (porcentajeDesviacion <= UMBRAL_DESVIACION_PCT) return null
        val limpia = justificacion.trim()
        return when {
            limpia.length < 8 ->
                "Desviación de +$porcentajeDesviacion% (>15%). Explique el motivo con al menos 8 caracteres"
            !limpia.any { it.isLetter() } ->
                "La justificación debe describir con palabras el motivo del desvío"
            else -> null
        }
    }

    fun normalizarUrlServidor(urlCruda: String): String {
        var limpia = urlCruda.trim().replace(" ", "")
        if (limpia.isBlank()) return "http://10.0.2.2:8080/"
        if (!limpia.startsWith("http://", ignoreCase = true) && !limpia.startsWith("https://", ignoreCase = true)) {
            limpia = if (limpia.contains("ngrok", ignoreCase = true)) {
                "https://$limpia"
            } else {
                "http://$limpia"
            }
        }
        // Si el usuario pego accidentalmente "/api" al final, lo quitamos para no duplicar rutas
        limpia = limpia.removeSuffix("/").removeSuffix("/api")
        return "$limpia/"
    }

    fun validarUrlServidor(urlCruda: String): String? {
        val limpia = urlCruda.trim()
        if (limpia.isBlank()) return "Ingrese la dirección del servidor (ej. https://xxxx.ngrok-free.app)"
        if (limpia.contains(" ")) return "La URL no debe contener espacios intermedios"
        val normalizada = normalizarUrlServidor(limpia)
        val sinProtocolo = normalizada.removePrefix("https://").removePrefix("http://").removeSuffix("/")
        if (sinProtocolo.length < 4 || (!sinProtocolo.contains(".") && !sinProtocolo.contains("localhost"))) {
            return "Dirección inválida. Ejemplo: https://tu-tunel.ngrok-free.app o http://10.0.2.2:8080"
        }
        return null
    }
}
