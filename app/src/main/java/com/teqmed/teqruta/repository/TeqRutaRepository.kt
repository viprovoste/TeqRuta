package com.teqmed.teqruta.repository

import com.teqmed.teqruta.data.AlmacenamientoLocal
import com.teqmed.teqruta.data.remote.ActualizarPerfilRequestDto
import com.teqmed.teqruta.data.remote.AuditarTrasladoRequestDto
import com.teqmed.teqruta.data.remote.AuthResponseDto
import com.teqmed.teqruta.data.remote.DestinoRequestDto
import com.teqmed.teqruta.data.remote.FinalizarViajeRequestDto
import com.teqmed.teqruta.data.remote.HealthResponseDto
import com.teqmed.teqruta.data.remote.IndicadoresApiService
import com.teqmed.teqruta.data.remote.IniciarViajeRequestDto
import com.teqmed.teqruta.data.remote.LoginRequestDto
import com.teqmed.teqruta.data.remote.ProveedorRetrofit
import com.teqmed.teqruta.data.remote.RecuperarClaveRequestDto
import com.teqmed.teqruta.data.remote.RegistroRequestDto
import com.teqmed.teqruta.data.remote.TarifaRequestDto
import com.teqmed.teqruta.data.remote.TeqRutaApiService
import com.teqmed.teqruta.data.remote.VehiculoRequestDto
import com.teqmed.teqruta.model.DestinoClinica
import com.teqmed.teqruta.model.ParametrosTarifa
import com.teqmed.teqruta.model.ReferenciaCombustibleExterna
import com.teqmed.teqruta.model.RolUsuario
import com.teqmed.teqruta.model.Traslado
import com.teqmed.teqruta.model.Usuario
import com.teqmed.teqruta.model.Vehiculo
import kotlin.math.roundToInt

/**
 * Repositorio central MVVM que coordina:
 * - Persistencia remota en Spring Boot (via Retrofit, compatible con emulador y tunel ngrok).
 * - Persistencia local Offline-First en DataStore cuando no hay conectividad en terreno.
 * - Consulta a la API publica externa mindicador.cl para referencia de precios de combustible.
 */
open class TeqRutaRepository(
    val local: AlmacenamientoLocal,
    private val proveedorRetrofit: ProveedorRetrofit = ProveedorRetrofit(),
    private val apiOverride: TeqRutaApiService? = null,
    private val indicadoresOverride: IndicadoresApiService? = null
) {

    private fun api(): TeqRutaApiService = apiOverride ?: proveedorRetrofit.apiPropia()
    private fun apiExterna(): IndicadoresApiService = indicadoresOverride ?: proveedorRetrofit.apiExternaIndicadores

    fun configurarTokenEnMemoria(token: String?) {
        proveedorRetrofit.tokenSesion = token
    }

    fun obtenerTokenEnMemoria(): String? = proveedorRetrofit.tokenSesion

    suspend fun inicializarConfiguracionRed(): String {
        val urlGuardada = local.obtenerUrlServidor()
        proveedorRetrofit.actualizarUrlBase(urlGuardada)
        proveedorRetrofit.tokenSesion = local.obtenerSesionToken()
        return proveedorRetrofit.obtenerUrlBase()
    }

    suspend fun cambiarUrlServidor(nuevaUrl: String): String {
        proveedorRetrofit.actualizarUrlBase(nuevaUrl)
        val urlFinal = proveedorRetrofit.obtenerUrlBase()
        local.guardarUrlServidor(urlFinal)
        return urlFinal
    }

    open suspend fun verificarSaludServidor(): Result<HealthResponseDto> {
        return runCatching { api().verificarSalud() }
    }

    open suspend fun loginRemoto(correo: String, clave: String): Result<AuthResponseDto> {
        return runCatching {
            val resp = api().login(LoginRequestDto(correo = correo, clave = clave))
            proveedorRetrofit.tokenSesion = resp.token
            resp
        }
    }

    open suspend fun registrarRemoto(
        nombre: String,
        correo: String,
        clave: String,
        rol: RolUsuario
    ): Result<AuthResponseDto> {
        return runCatching {
            val resp = api().registrar(RegistroRequestDto(nombre, correo, clave, rol))
            proveedorRetrofit.tokenSesion = resp.token
            resp
        }
    }

    open suspend fun recuperarClaveRemota(
        correo: String,
        nombreVerificacion: String,
        nuevaClave: String
    ): Result<String> {
        return runCatching {
            val resp = api().recuperarClave(RecuperarClaveRequestDto(correo, nombreVerificacion, nuevaClave))
            resp["mensaje"] ?: "Contraseña actualizada correctamente."
        }
    }

    open suspend fun actualizarPerfilRemoto(
        nombre: String,
        claveActual: String,
        nuevaClave: String
    ): Result<Usuario> {
        return runCatching {
            val dto = api().actualizarPerfil(ActualizarPerfilRequestDto(nombre, claveActual, nuevaClave))
            dto.aDominio()
        }
    }

    open suspend fun sincronizarCatalogosYTrasladosRemotos(rolActual: RolUsuario?): Result<DatosRemotosSincronizados> {
        return runCatching {
            val vehiculos = api().obtenerVehiculos()
            val destinos = api().obtenerDestinos()
            val tarifas = api().obtenerTarifas()
            val ciudades = runCatching { api().obtenerCiudades() }.getOrNull()
                ?: destinos.map { it.ciudad }.distinct()

            val localesActuales = local.obtenerTraslados()
            val pendientesLocales = localesActuales.filter { !it.sincronizado }
            val trasladosServidor = if (pendientesLocales.isNotEmpty() && proveedorRetrofit.tokenSesion != null) {
                api().sincronizarTraslados(pendientesLocales)
            } else {
                api().obtenerTraslados()
            }

            val usuariosRemotos = if (rolActual != null && rolActual != RolUsuario.TECNICO) {
                runCatching { api().obtenerUsuarios().map { it.aDominio("123456") } }.getOrNull()
            } else null

            local.guardarVehiculos(vehiculos)
            local.guardarDestinos(destinos)
            local.guardarTarifas(tarifas)

            // Conservar viajes de otros usuarios en cache local solo si no chocan con los sincronizados
            val fusionados = fusionarTrasladosConCacheLocal(localesActuales, trasladosServidor)
            local.guardarTraslados(fusionados)
            if (usuariosRemotos != null && usuariosRemotos.isNotEmpty()) {
                local.guardarUsuarios(usuariosRemotos)
            }

            DatosRemotosSincronizados(
                vehiculos = vehiculos,
                destinos = destinos,
                tarifas = tarifas,
                traslados = fusionados,
                usuarios = usuariosRemotos,
                ciudades = ciudades
            )
        }
    }

    private fun fusionarTrasladosConCacheLocal(
        locales: List<Traslado>,
        remotos: List<Traslado>
    ): List<Traslado> {
        val mapaRemotos = remotos.associateBy { it.id }
        val pendientesNoSubidos = locales.filter { it.id !in mapaRemotos && !it.sincronizado }
        return pendientesNoSubidos + remotos
    }

    open suspend fun iniciarTrasladoRemoto(request: IniciarViajeRequestDto): Result<Traslado> {
        return runCatching { api().iniciarTraslado(request) }
    }

    open suspend fun finalizarTrasladoRemoto(id: String, request: FinalizarViajeRequestDto): Result<Traslado> {
        return runCatching { api().finalizarTraslado(id, request) }
    }

    open suspend fun auditarTrasladoRemoto(id: String, aprobar: Boolean, comentario: String): Result<Traslado> {
        return runCatching { api().auditarTraslado(id, AuditarTrasladoRequestDto(aprobar, comentario)) }
    }

    open suspend fun crearVehiculoRemoto(req: VehiculoRequestDto): Result<Vehiculo> {
        return runCatching { api().crearVehiculo(req) }
    }

    open suspend fun editarVehiculoRemoto(id: String, req: VehiculoRequestDto): Result<Vehiculo> {
        return runCatching { api().editarVehiculo(id, req) }
    }

    open suspend fun eliminarVehiculoRemoto(id: String): Result<Unit> {
        return runCatching { api().eliminarVehiculo(id); Unit }
    }

    open suspend fun crearDestinoRemoto(req: DestinoRequestDto): Result<DestinoClinica> {
        return runCatching { api().crearDestino(req) }
    }

    open suspend fun editarDestinoRemoto(id: String, req: DestinoRequestDto): Result<DestinoClinica> {
        return runCatching { api().editarDestino(id, req) }
    }

    open suspend fun eliminarDestinoRemoto(id: String): Result<Unit> {
        return runCatching { api().eliminarDestino(id); Unit }
    }

    open suspend fun actualizarTarifasRemoto(precioLitro: Int, reembolsoKm: Int): Result<ParametrosTarifa> {
        return runCatching { api().actualizarTarifas(TarifaRequestDto(precioLitro, reembolsoKm)) }
    }

    /**
     * Consulta la API publica externa mindicador.cl para obtener Dolar Observado y UF vigentes,
     * calculando la referencia publica del litro de combustible en la Region del Biobio sin
     * sobrescribir automaticamente los parametros propios hasta que el Administrador lo confirme.
     */
    open suspend fun consultarReferenciaCombustiblePublica(): Result<ReferenciaCombustibleExterna> {
        return runCatching {
            val respuesta = apiExterna().consultarIndicadores()
            val dolar = respuesta.dolar?.valor ?: throw IllegalStateException("Indicador dólar no disponible")
            val uf = respuesta.uf?.valor ?: 38000.0
            val fechaCruda = respuesta.dolar.fecha?.take(10) ?: "Vigente"

            // Estimacion referencial CNE Biobio basada en tipo de cambio internacional + impuesto especifico UTM/UF
            val estimado = ((dolar * 1.12) + (uf * 0.0068)).roundToInt().coerceIn(950, 2200)
            ReferenciaCombustibleExterna(
                valorDolarClp = (dolar * 100.0).roundToInt() / 100.0,
                valorUfClp = (uf * 100.0).roundToInt() / 100.0,
                fechaIndicador = fechaCruda,
                litro93ReferencialClp = estimado
            )
        }
    }
}

data class DatosRemotosSincronizados(
    val vehiculos: List<Vehiculo>,
    val destinos: List<DestinoClinica>,
    val tarifas: ParametrosTarifa,
    val traslados: List<Traslado>,
    val usuarios: List<Usuario>? = null,
    val ciudades: List<String> = emptyList()
)
