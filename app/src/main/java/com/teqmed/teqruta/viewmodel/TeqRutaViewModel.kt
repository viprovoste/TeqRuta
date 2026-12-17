package com.teqmed.teqruta.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.teqmed.teqruta.data.TeqRutaDataStore
import com.teqmed.teqruta.data.remote.DestinoRequestDto
import com.teqmed.teqruta.data.remote.FinalizarViajeRequestDto
import com.teqmed.teqruta.data.remote.IniciarViajeRequestDto
import com.teqmed.teqruta.data.remote.ProveedorRetrofit
import com.teqmed.teqruta.data.remote.VehiculoRequestDto
import com.teqmed.teqruta.model.ConexionServidorUiState
import com.teqmed.teqruta.model.DestinoClinica
import com.teqmed.teqruta.model.DestinoErrores
import com.teqmed.teqruta.model.DestinoFormUiState
import com.teqmed.teqruta.model.EstadoAuditoria
import com.teqmed.teqruta.model.LoginErrores
import com.teqmed.teqruta.model.LoginUiState
import com.teqmed.teqruta.model.ModoAutenticacion
import com.teqmed.teqruta.model.ParametrosTarifa
import com.teqmed.teqruta.model.PerfilUiState
import com.teqmed.teqruta.model.RolUsuario
import com.teqmed.teqruta.model.TarifaErrores
import com.teqmed.teqruta.model.TarifaFormUiState
import com.teqmed.teqruta.model.Traslado
import com.teqmed.teqruta.model.Usuario
import com.teqmed.teqruta.model.ValidadorTeqRuta
import com.teqmed.teqruta.model.Vehiculo
import com.teqmed.teqruta.model.VehiculoErrores
import com.teqmed.teqruta.model.VehiculoFormUiState
import com.teqmed.teqruta.model.ViajeErrores
import com.teqmed.teqruta.model.ViajeUiState
import com.teqmed.teqruta.repository.TeqRutaRepository
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

/**
 * ViewModel principal bajo arquitectura MVVM.
 * Centraliza la logica de negocio, validaciones de formularios, control de acceso por rol
 * y sincronizacion entre el microservicio Spring Boot (emulador o ngrok) y DataStore local.
 */
class TeqRutaViewModel(
    application: Application,
    private val repository: TeqRutaRepository,
    ejecutarCargaInicial: Boolean = true
) : AndroidViewModel(application) {

    // Constructor requerido por AndroidViewModelFactory cuando se invoca viewModel() en Compose
    constructor(application: Application) : this(
        application = application,
        repository = TeqRutaRepository(local = TeqRutaDataStore(application)),
        ejecutarCargaInicial = true
    )

    private val _cargandoDatos = MutableStateFlow(true)
    val cargandoDatos: StateFlow<Boolean> = _cargandoDatos

    private val _mensajeFeedback = MutableStateFlow<String?>(null)
    val mensajeExitoAnimado: StateFlow<String?> = _mensajeFeedback

    private val _esMensajeError = MutableStateFlow(false)
    val esMensajeError: StateFlow<Boolean> = _esMensajeError

    private val _sincronizandoOffline = MutableStateFlow(false)
    val sincronizandoOffline: StateFlow<Boolean> = _sincronizandoOffline

    private val _conexionState = MutableStateFlow(ConexionServidorUiState())
    val conexionState: StateFlow<ConexionServidorUiState> = _conexionState

    private val _usuarioActual = MutableStateFlow<Usuario?>(null)
    val usuarioActual: StateFlow<Usuario?> = _usuarioActual

    private val _usuarios = MutableStateFlow<List<Usuario>>(emptyList())
    val usuarios: StateFlow<List<Usuario>> = _usuarios

    private val _vehiculos = MutableStateFlow<List<Vehiculo>>(emptyList())
    val vehiculos: StateFlow<List<Vehiculo>> = _vehiculos

    private val _destinos = MutableStateFlow<List<DestinoClinica>>(emptyList())
    val destinos: StateFlow<List<DestinoClinica>> = _destinos

    private val _ciudadesCatalogo = MutableStateFlow(
        listOf("Concepción", "Talcahuano", "San Pedro de la Paz", "Chillán", "Los Ángeles", "Temuco")
    )
    val ciudadesCatalogo: StateFlow<List<String>> = _ciudadesCatalogo

    private val _tarifas = MutableStateFlow(ParametrosTarifa())
    val tarifas: StateFlow<ParametrosTarifa> = _tarifas

    private val _traslados = MutableStateFlow<List<Traslado>>(emptyList())
    val traslados: StateFlow<List<Traslado>> = _traslados

    private val _loginState = MutableStateFlow(LoginUiState())
    val loginState: StateFlow<LoginUiState> = _loginState

    private val _perfilState = MutableStateFlow(PerfilUiState())
    val perfilState: StateFlow<PerfilUiState> = _perfilState

    private val _viajeState = MutableStateFlow(ViajeUiState())
    val viajeState: StateFlow<ViajeUiState> = _viajeState

    private val _vehiculoFormState = MutableStateFlow(VehiculoFormUiState())
    val vehiculoFormState: StateFlow<VehiculoFormUiState> = _vehiculoFormState

    private val _destinoFormState = MutableStateFlow(DestinoFormUiState())
    val destinoFormState: StateFlow<DestinoFormUiState> = _destinoFormState

    private val _tarifaFormState = MutableStateFlow(TarifaFormUiState())
    val tarifaFormState: StateFlow<TarifaFormUiState> = _tarifaFormState

    private val _filtroCliente = MutableStateFlow("Todos")
    val filtroCliente: StateFlow<String> = _filtroCliente

    private val _filtroVehiculo = MutableStateFlow("Todos")
    val filtroVehiculo: StateFlow<String> = _filtroVehiculo

    private val _filtroTecnico = MutableStateFlow("Todos")
    val filtroTecnico: StateFlow<String> = _filtroTecnico

    private val _comentariosAuditoria = MutableStateFlow<Map<String, String>>(emptyMap())
    val comentariosAuditoria: StateFlow<Map<String, String>> = _comentariosAuditoria

    private val _erroresAuditoria = MutableStateFlow<Map<String, String>>(emptyMap())
    val erroresAuditoria: StateFlow<Map<String, String>> = _erroresAuditoria

    init {
        if (ejecutarCargaInicial) {
            cargarDatosIniciales()
        } else {
            _cargandoDatos.value = false
        }
    }

    fun cargarDatosIniciales() {
        viewModelScope.launch {
            try {
                val urlBase = repository.inicializarConfiguracionRed()
                _conexionState.update { it.copy(urlServidor = urlBase) }

                val listaUsuarios = repository.local.obtenerUsuarios()
                val listaVehiculos = repository.local.obtenerVehiculos()
                val listaDestinos = repository.local.obtenerDestinos()
                val tarifaActual = repository.local.obtenerTarifas()
                val listaTraslados = repository.local.obtenerTraslados()
                val sesionCorreo = repository.local.obtenerSesionCorreo()

                _usuarios.value = listaUsuarios
                _vehiculos.value = listaVehiculos
                _destinos.value = listaDestinos
                _tarifas.value = tarifaActual
                _traslados.value = listaTraslados

                _tarifaFormState.update {
                    it.copy(
                        precioCombustibleLitro = tarifaActual.precioCombustibleLitro.toString(),
                        reembolsoParticularKm = tarifaActual.reembolsoParticularKm.toString()
                    )
                }

                if (!sesionCorreo.isNullOrBlank()) {
                    _usuarioActual.value = listaUsuarios.find {
                        it.correo.equals(sesionCorreo, ignoreCase = true)
                    }
                }

                inicializarSeleccionPorDefectoViaje()
            } catch (_: Exception) {
                // Si ocurre error leyendo preferencias corruptas, se parte limpio sin cerrar la app
            } finally {
                _cargandoDatos.value = false
            }

            // Intentar conexion silenciosa con Spring Boot / ngrok en segundo plano
            verificarConexionYSincronizarSilencioso()
        }
    }

    private suspend fun verificarConexionYSincronizarSilencioso() {
        val salud = repository.verificarSaludServidor()
        if (salud.isSuccess) {
            _conexionState.update {
                it.copy(
                    conectadoOnline = true,
                    estadoMensaje = "Conectado en línea con API REST (${it.urlServidor})"
                )
            }
            if (repository.obtenerTokenEnMemoria() != null && _usuarioActual.value != null) {
                aplicarSincronizacionDesdeServidor()
            }
        } else {
            _conexionState.update {
                it.copy(
                    conectadoOnline = false,
                    estadoMensaje = "Modo Offline-First activo (sin conexión al servidor)"
                )
            }
        }
    }

    private suspend fun aplicarSincronizacionDesdeServidor(): Boolean {
        val rol = _usuarioActual.value?.rol
        val resultado = repository.sincronizarCatalogosYTrasladosRemotos(rol)
        return resultado.fold(
            onSuccess = { sync ->
                _vehiculos.value = sync.vehiculos
                _destinos.value = sync.destinos
                _tarifas.value = sync.tarifas
                _traslados.value = sync.traslados
                if (sync.ciudades.isNotEmpty()) {
                    _ciudadesCatalogo.value = sync.ciudades
                }
                if (!sync.usuarios.isNullOrEmpty()) {
                    _usuarios.value = sync.usuarios
                }
                _tarifaFormState.update {
                    it.copy(
                        precioCombustibleLitro = sync.tarifas.precioCombustibleLitro.toString(),
                        reembolsoParticularKm = sync.tarifas.reembolsoParticularKm.toString()
                    )
                }
                _conexionState.update {
                    it.copy(
                        conectadoOnline = true,
                        estadoMensaje = "Sincronizado con API REST (${it.urlServidor})"
                    )
                }
                true
            },
            onFailure = {
                _conexionState.update { st ->
                    st.copy(
                        conectadoOnline = false,
                        estadoMensaje = "Operando localmente (servidor no disponible)"
                    )
                }
                false
            }
        )
    }

    fun refrescarCatalogosEnTiempoReal() {
        if (repository.obtenerTokenEnMemoria() == null || _usuarioActual.value == null) return
        viewModelScope.launch {
            val ok = aplicarSincronizacionDesdeServidor()
            if (ok && obtenerViajeEnCurso() == null) {
                val destValido = _destinos.value.any { it.id == _viajeState.value.destinoId }
                val vehValido = _vehiculos.value.any { it.patente.equals(_viajeState.value.vehiculoPatente, true) }
                if (!destValido || !vehValido) {
                    inicializarSeleccionPorDefectoViaje()
                }
            }
        }
    }

    fun mostrarFeedbackAnimado(mensaje: String, esError: Boolean = false) {
        viewModelScope.launch {
            _esMensajeError.value = esError
            _mensajeFeedback.value = mensaje
            delay(3200)
            if (_mensajeFeedback.value == mensaje) {
                _mensajeFeedback.value = null
            }
        }
    }

    // ========================================================================
    // CONFIGURACIÓN DE CONEXIÓN A SERVIDOR SPRING BOOT / TÚNEL NGROK
    // ========================================================================
    fun onUrlServidorChange(nuevaUrl: String) {
        _conexionState.update { it.copy(urlServidor = nuevaUrl, errorUrl = null) }
    }

    fun guardarYProbarUrlServidor() {
        val urlCruda = _conexionState.value.urlServidor
        val error = ValidadorTeqRuta.validarUrlServidor(urlCruda)
        if (error != null) {
            _conexionState.update { it.copy(errorUrl = error) }
            return
        }

        viewModelScope.launch {
            _conexionState.update { it.copy(probandoConexion = true, errorUrl = null) }
            val urlNormalizada = repository.cambiarUrlServidor(urlCruda)
            val salud = repository.verificarSaludServidor()
            salud.fold(
                onSuccess = { info ->
                    _conexionState.update {
                        it.copy(
                            urlServidor = urlNormalizada,
                            conectadoOnline = true,
                            probandoConexion = false,
                            estadoMensaje = "Conectado a ${info.servicio} (${info.horaServidor})"
                        )
                    }
                    if (repository.obtenerTokenEnMemoria() != null && _usuarioActual.value != null) {
                        aplicarSincronizacionDesdeServidor()
                    }
                    mostrarFeedbackAnimado("Conexión exitosa con el servidor: $urlNormalizada")
                },
                onFailure = { err ->
                    val detalle = ProveedorRetrofit.extraerMensajeError(err)
                    _conexionState.update {
                        it.copy(
                            urlServidor = urlNormalizada,
                            conectadoOnline = false,
                            probandoConexion = false,
                            estadoMensaje = "URL guardada, pero el servidor no responde aún ($detalle)"
                        )
                    }
                    mostrarFeedbackAnimado("No se pudo conectar al servidor. Seguirá operando en modo Offline.", esError = true)
                }
            )
        }
    }

    // ========================================================================
    // P01: LOGIN, REGISTRO, RECUPERACIÓN DE CLAVE Y PERFIL (4 ROLES)
    // ========================================================================
    fun onModoAutenticacionChange(nuevoModo: ModoAutenticacion) {
        _loginState.update {
            it.copy(
                modo = nuevoModo,
                errores = LoginErrores(),
                mensajeExito = null
            )
        }
    }

    fun onModoRegistroChange(esRegistro: Boolean) {
        onModoAutenticacionChange(if (esRegistro) ModoAutenticacion.REGISTRO else ModoAutenticacion.LOGIN)
    }

    fun onLoginNombreChange(valor: String) {
        _loginState.update {
            it.copy(nombre = valor.take(80), errores = it.errores.copy(nombre = null, general = null), mensajeExito = null)
        }
    }

    fun onLoginCorreoChange(valor: String) {
        _loginState.update {
            it.copy(correo = valor.trim().take(100), errores = it.errores.copy(correo = null, general = null), mensajeExito = null)
        }
    }

    fun onLoginClaveChange(valor: String) {
        _loginState.update {
            it.copy(clave = valor.take(64), errores = it.errores.copy(clave = null, general = null), mensajeExito = null)
        }
    }

    fun onLoginConfirmarClaveChange(valor: String) {
        _loginState.update {
            it.copy(confirmarClave = valor.take(64), errores = it.errores.copy(confirmarClave = null, general = null))
        }
    }

    fun onLoginRolChange(rol: RolUsuario) {
        _loginState.update { it.copy(rolSeleccionado = rol) }
    }

    fun rellenarCredencialesDemo(rol: RolUsuario) {
        val cuenta = _usuarios.value.find { it.rol == rol }
        val correoDemo = cuenta?.correo ?: when (rol) {
            RolUsuario.TECNICO -> "juan.perez@teqmed.cl"
            RolUsuario.JEFE_SERVICIO -> "jefe@teqmed.cl"
            RolUsuario.FINANZAS -> "gerencia@teqmed.cl"
            RolUsuario.ADMIN -> "admin@teqmed.cl"
        }
        _loginState.update {
            it.copy(
                modo = ModoAutenticacion.LOGIN,
                correo = correoDemo,
                clave = "123456",
                rolSeleccionado = rol,
                errores = LoginErrores(),
                mensajeExito = null
            )
        }
    }

    fun autenticarORegistrar(onExitoNavegar: (Usuario) -> Unit) {
        val st = _loginState.value
        if (st.procesando) return

        when (st.modo) {
            ModoAutenticacion.LOGIN -> ejecutarLogin(st, onExitoNavegar)
            ModoAutenticacion.REGISTRO -> ejecutarRegistro(st, onExitoNavegar)
            ModoAutenticacion.RECUPERAR_CLAVE -> ejecutarRecuperacionClave(st)
        }
    }

    private fun ejecutarLogin(st: LoginUiState, onExitoNavegar: (Usuario) -> Unit) {
        val correoLimpio = st.correo.trim().lowercase(Locale.ROOT)
        val errCorreo = ValidadorTeqRuta.validarCorreo(correoLimpio)
        val errClave = ValidadorTeqRuta.validarClave(st.clave)

        if (errCorreo != null || errClave != null) {
            _loginState.update { it.copy(errores = LoginErrores(correo = errCorreo, clave = errClave)) }
            return
        }

        viewModelScope.launch {
            _loginState.update { it.copy(procesando = true, errores = LoginErrores()) }

            val remoto = repository.loginRemoto(correoLimpio, st.clave)
            remoto.fold(
                onSuccess = { auth ->
                    val usuario = auth.usuario.aDominio(claveLocal = st.clave)
                    activarSesionUsuario(usuario, auth.token, st.clave)
                    aplicarSincronizacionDesdeServidor()
                    _loginState.update { it.copy(procesando = false) }
                    onExitoNavegar(usuario)
                },
                onFailure = { error ->
                    if (ProveedorRetrofit.esServidorInalcanzable(error)) {
                        // Respaldo Offline-First cuando no hay red hacia el servidor
                        val localUser = _usuarios.value.find {
                            it.correo.equals(correoLimpio, ignoreCase = true) && it.clave == st.clave
                        }
                        if (localUser != null) {
                            activarSesionUsuario(localUser, token = null, clavePlana = st.clave)
                            _conexionState.update { it.copy(conectadoOnline = false) }
                            _loginState.update { it.copy(procesando = false) }
                            mostrarFeedbackAnimado("Ingreso en modo Offline (sin conexión al servidor)")
                            onExitoNavegar(localUser)
                        } else {
                            _loginState.update {
                                it.copy(
                                    procesando = false,
                                    errores = LoginErrores(general = "Sin conexión al servidor y credenciales no coinciden con respaldo local.")
                                )
                            }
                        }
                    } else {
                        _loginState.update {
                            it.copy(
                                procesando = false,
                                errores = LoginErrores(general = ProveedorRetrofit.extraerMensajeError(error))
                            )
                        }
                    }
                }
            )
        }
    }

    private fun ejecutarRegistro(st: LoginUiState, onExitoNavegar: (Usuario) -> Unit) {
        val nombreLimpio = st.nombre.trim().replace(Regex("\\s+"), " ")
        val correoLimpio = st.correo.trim().lowercase(Locale.ROOT)

        val errNombre = ValidadorTeqRuta.validarNombrePersona(nombreLimpio)
        val errCorreo = ValidadorTeqRuta.validarCorreo(correoLimpio)
        val errClave = ValidadorTeqRuta.validarClave(st.clave)
        val errConfirmar = if (st.confirmarClave != st.clave) {
            "Las contraseñas ingresadas no coinciden"
        } else null

        if (errNombre != null || errCorreo != null || errClave != null || errConfirmar != null) {
            _loginState.update {
                it.copy(
                    errores = LoginErrores(
                        nombre = errNombre,
                        correo = errCorreo,
                        clave = errClave,
                        confirmarClave = errConfirmar
                    )
                )
            }
            return
        }

        viewModelScope.launch {
            _loginState.update { it.copy(procesando = true, errores = LoginErrores()) }
            val remoto = repository.registrarRemoto(nombreLimpio, correoLimpio, st.clave, st.rolSeleccionado)
            remoto.fold(
                onSuccess = { auth ->
                    val creado = auth.usuario.aDominio(claveLocal = st.clave)
                    activarSesionUsuario(creado, auth.token, st.clave)
                    aplicarSincronizacionDesdeServidor()
                    _loginState.update { it.copy(procesando = false) }
                    mostrarFeedbackAnimado("Cuenta creada y sincronizada como ${creado.rol.etiqueta}")
                    onExitoNavegar(creado)
                },
                onFailure = { error ->
                    if (ProveedorRetrofit.esServidorInalcanzable(error)) {
                        val yaExisteLocal = _usuarios.value.any { it.correo.equals(correoLimpio, ignoreCase = true) }
                        if (yaExisteLocal) {
                            _loginState.update {
                                it.copy(
                                    procesando = false,
                                    errores = LoginErrores(correo = "Este correo ya está registrado localmente")
                                )
                            }
                            return@fold
                        }
                        val nuevoLocal = Usuario(
                            id = generarIdUnico("U"),
                            nombre = nombreLimpio,
                            correo = correoLimpio,
                            clave = st.clave,
                            rol = st.rolSeleccionado
                        )
                        activarSesionUsuario(nuevoLocal, token = null, clavePlana = st.clave)
                        _loginState.update { it.copy(procesando = false) }
                        mostrarFeedbackAnimado("Usuario registrado localmente en modo Offline")
                        onExitoNavegar(nuevoLocal)
                    } else {
                        _loginState.update {
                            it.copy(
                                procesando = false,
                                errores = LoginErrores(general = ProveedorRetrofit.extraerMensajeError(error))
                            )
                        }
                    }
                }
            )
        }
    }

    private fun ejecutarRecuperacionClave(st: LoginUiState) {
        val correoLimpio = st.correo.trim().lowercase(Locale.ROOT)
        val nombreVerif = st.nombre.trim()

        val errCorreo = ValidadorTeqRuta.validarCorreo(correoLimpio)
        val errNombre = if (nombreVerif.length < 3) "Ingrese su nombre registrado para validar identidad" else null
        val errClave = ValidadorTeqRuta.validarClave(st.clave)
        val errConfirmar = if (st.confirmarClave != st.clave) "La confirmación no coincide con la nueva contraseña" else null

        if (errCorreo != null || errNombre != null || errClave != null || errConfirmar != null) {
            _loginState.update {
                it.copy(
                    errores = LoginErrores(
                        nombre = errNombre,
                        correo = errCorreo,
                        clave = errClave,
                        confirmarClave = errConfirmar
                    )
                )
            }
            return
        }

        viewModelScope.launch {
            _loginState.update { it.copy(procesando = true, errores = LoginErrores()) }
            val remoto = repository.recuperarClaveRemota(correoLimpio, nombreVerif, st.clave)
            remoto.fold(
                onSuccess = { msg ->
                    actualizarClaveEnCacheLocal(correoLimpio, st.clave)
                    _loginState.update {
                        it.copy(
                            modo = ModoAutenticacion.LOGIN,
                            clave = "",
                            confirmarClave = "",
                            procesando = false,
                            mensajeExito = msg,
                            errores = LoginErrores()
                        )
                    }
                },
                onFailure = { error ->
                    if (ProveedorRetrofit.esServidorInalcanzable(error)) {
                        val cuenta = _usuarios.value.find { it.correo.equals(correoLimpio, ignoreCase = true) }
                        val primerNombre = cuenta?.nombre?.trim()?.split(" ")?.firstOrNull().orEmpty()
                        if (cuenta == null || (!cuenta.nombre.equals(nombreVerif, true) && !nombreVerif.contains(primerNombre, true))) {
                            _loginState.update {
                                it.copy(
                                    procesando = false,
                                    errores = LoginErrores(general = "No se encontró coincidencia de correo y nombre en el respaldo local.")
                                )
                            }
                        } else {
                            actualizarClaveEnCacheLocal(correoLimpio, st.clave)
                            _loginState.update {
                                it.copy(
                                    modo = ModoAutenticacion.LOGIN,
                                    clave = "",
                                    confirmarClave = "",
                                    procesando = false,
                                    mensajeExito = "Contraseña actualizada localmente. Ya puede ingresar.",
                                    errores = LoginErrores()
                                )
                            }
                        }
                    } else {
                        _loginState.update {
                            it.copy(
                                procesando = false,
                                errores = LoginErrores(general = ProveedorRetrofit.extraerMensajeError(error))
                            )
                        }
                    }
                }
            )
        }
    }

    private suspend fun activarSesionUsuario(usuario: Usuario, token: String?, clavePlana: String) {
        val usuarioConClave = usuario.copy(clave = clavePlana)
        val listaActualizada = if (_usuarios.value.any { it.correo.equals(usuario.correo, ignoreCase = true) }) {
            _usuarios.value.map {
                if (it.correo.equals(usuario.correo, ignoreCase = true)) usuarioConClave else it
            }
        } else {
            _usuarios.value + usuarioConClave
        }
        _usuarios.value = listaActualizada
        _usuarioActual.value = usuarioConClave
        repository.configurarTokenEnMemoria(token)
        repository.local.guardarUsuarios(listaActualizada)
        repository.local.guardarSesionActiva(usuario.correo, token)
        inicializarSeleccionPorDefectoViaje()
    }

    private suspend fun actualizarClaveEnCacheLocal(correo: String, nuevaClave: String) {
        val nuevaLista = _usuarios.value.map {
            if (it.correo.equals(correo, ignoreCase = true)) it.copy(clave = nuevaClave) else it
        }
        _usuarios.value = nuevaLista
        repository.local.guardarUsuarios(nuevaLista)
    }

    // Edición de perfil del usuario autenticado
    fun prepararEdicionPerfil() {
        val actual = _usuarioActual.value ?: return
        _perfilState.value = PerfilUiState(nombre = actual.nombre)
    }

    fun onPerfilNombreChange(valor: String) {
        _perfilState.update { it.copy(nombre = valor.take(80), errorNombre = null) }
    }

    fun onPerfilClaveActualChange(valor: String) {
        _perfilState.update { it.copy(claveActual = valor.take(64), errorClaveActual = null) }
    }

    fun onPerfilNuevaClaveChange(valor: String) {
        _perfilState.update { it.copy(nuevaClave = valor.take(64), errorNuevaClave = null) }
    }

    fun guardarCambiosPerfil(onGuardado: () -> Unit = {}) {
        val actual = _usuarioActual.value ?: return
        val st = _perfilState.value
        if (st.guardando) return

        val nombreLimpio = st.nombre.trim().replace(Regex("\\s+"), " ")
        val errNombre = ValidadorTeqRuta.validarNombrePersona(nombreLimpio)
        val quiereCambiarClave = st.nuevaClave.isNotBlank()
        val errClaveAct = if (quiereCambiarClave && st.claveActual.isBlank()) {
            "Ingrese su contraseña actual para confirmar el cambio"
        } else null
        val errNuevaClave = if (quiereCambiarClave) ValidadorTeqRuta.validarClave(st.nuevaClave) else null

        if (errNombre != null || errClaveAct != null || errNuevaClave != null) {
            _perfilState.update {
                it.copy(
                    errorNombre = errNombre,
                    errorClaveActual = errClaveAct,
                    errorNuevaClave = errNuevaClave
                )
            }
            return
        }

        viewModelScope.launch {
            _perfilState.update { it.copy(guardando = true) }
            val remoto = repository.actualizarPerfilRemoto(nombreLimpio, st.claveActual, st.nuevaClave)
            remoto.fold(
                onSuccess = { actualizadoRemoto ->
                    val claveFinal = if (quiereCambiarClave) st.nuevaClave else actual.clave
                    val consolidado = actualizadoRemoto.copy(clave = claveFinal)
                    aplicarActualizacionPerfilLocal(consolidado)
                    _perfilState.update { it.copy(guardando = false, claveActual = "", nuevaClave = "") }
                    mostrarFeedbackAnimado("Perfil actualizado correctamente")
                    onGuardado()
                },
                onFailure = { error ->
                    if (ProveedorRetrofit.esServidorInalcanzable(error)) {
                        if (quiereCambiarClave && actual.clave.isNotBlank() && actual.clave != st.claveActual) {
                            _perfilState.update {
                                it.copy(guardando = false, errorClaveActual = "La contraseña actual no es correcta")
                            }
                            return@fold
                        }
                        val consolidado = actual.copy(
                            nombre = nombreLimpio,
                            clave = if (quiereCambiarClave) st.nuevaClave else actual.clave
                        )
                        aplicarActualizacionPerfilLocal(consolidado)
                        _perfilState.update { it.copy(guardando = false, claveActual = "", nuevaClave = "") }
                        mostrarFeedbackAnimado("Perfil actualizado en respaldo local")
                        onGuardado()
                    } else {
                        _perfilState.update {
                            it.copy(guardando = false, errorNombre = ProveedorRetrofit.extraerMensajeError(error))
                        }
                    }
                }
            )
        }
    }

    private suspend fun aplicarActualizacionPerfilLocal(usuarioActualizado: Usuario) {
        _usuarioActual.value = usuarioActualizado
        val nuevaLista = _usuarios.value.map {
            if (it.correo.equals(usuarioActualizado.correo, ignoreCase = true)) usuarioActualizado else it
        }
        _usuarios.value = nuevaLista
        repository.local.guardarUsuarios(nuevaLista)
    }

    fun cerrarSesion() {
        _usuarioActual.value = null
        _loginState.value = LoginUiState()
        _filtroCliente.value = "Todos"
        _filtroVehiculo.value = "Todos"
        _filtroTecnico.value = "Todos"
        repository.configurarTokenEnMemoria(null)
        viewModelScope.launch {
            repository.local.guardarSesionActiva(null, null)
        }
    }

    // ========================================================================
    // P03: REGISTRO OPERATIVO DE TRASLADOS EN TERRENO (AISLADO POR TÉCNICO)
    // ========================================================================
    fun obtenerViajeEnCurso(): Traslado? {
        val correoUsuario = _usuarioActual.value?.correo ?: return null
        return _traslados.value.find {
            it.estadoAuditoria == EstadoAuditoria.EN_RUTA &&
                it.tecnicoCorreo.equals(correoUsuario, ignoreCase = true)
        }
    }

    fun obtenerTrasladosDelConductorActual(): List<Traslado> {
        val correoUsuario = _usuarioActual.value?.correo ?: return emptyList()
        return _traslados.value.filter {
            it.tecnicoCorreo.equals(correoUsuario, ignoreCase = true)
        }
    }

    fun obtenerVehiculosDisponiblesConductor(): List<Vehiculo> {
        val actual = _usuarioActual.value
        val patentesOcupadasPorOtros = _traslados.value
            .filter {
                it.estadoAuditoria == EstadoAuditoria.EN_RUTA &&
                    !it.tecnicoCorreo.equals(actual?.correo.orEmpty(), ignoreCase = true)
            }
            .map { it.vehiculoPatente.uppercase(Locale.ROOT) }
            .toSet()

        val disponibles = _vehiculos.value.filter { v ->
            v.patente.uppercase(Locale.ROOT) !in patentesOcupadasPorOtros
        }
        if (actual == null) return disponibles

        val primerNombre = actual.nombre.trim().split(" ").firstOrNull().orEmpty()
        val propiosOFlota = disponibles.filter { v ->
            v.tipo.equals("Empresa", ignoreCase = true) ||
                v.trabajadorAsignado.contains(primerNombre, ignoreCase = true) ||
                v.trabajadorAsignado.equals(actual.nombre, ignoreCase = true)
        }
        return propiosOFlota.ifEmpty { disponibles }
    }

    fun obtenerUltimoOdometroVehiculo(patente: String): Int {
        val maxHistorico = _traslados.value
            .filter { it.vehiculoPatente.equals(patente, ignoreCase = true) }
            .maxOfOrNull { maxOf(it.odometroInicial, it.odometroFinal) }
        return maxHistorico ?: 0
    }

    private fun inicializarSeleccionPorDefectoViaje() {
        val destDefault = _destinos.value.firstOrNull()
        val vehDefault = obtenerVehiculosDisponiblesConductor().firstOrNull() ?: _vehiculos.value.firstOrNull()
        val odoSugerido = vehDefault?.let { obtenerUltimoOdometroVehiculo(it.patente) } ?: 0
        _viajeState.update {
            it.copy(
                destinoId = destDefault?.id ?: "",
                vehiculoPatente = vehDefault?.patente ?: "",
                odometroInicial = if (odoSugerido > 0) odoSugerido.toString() else "",
                peajesClp = (destDefault?.peajeBaseClp ?: 0).toString()
            )
        }
    }

    fun onViajeDestinoChange(destinoId: String) {
        val destino = _destinos.value.find { it.id == destinoId }
        _viajeState.update {
            it.copy(
                destinoId = destinoId,
                peajesClp = (destino?.peajeBaseClp ?: 0).toString(),
                errores = it.errores.copy(destinoId = null, general = null)
            )
        }
    }

    fun onViajeVehiculoChange(patente: String) {
        val ultimoOdo = obtenerUltimoOdometroVehiculo(patente)
        _viajeState.update {
            it.copy(
                vehiculoPatente = patente,
                odometroInicial = if (ultimoOdo > 0) ultimoOdo.toString() else "",
                errores = it.errores.copy(vehiculoPatente = null, odometroInicial = null, general = null)
            )
        }
    }

    fun onViajeOdometroInicialChange(valor: String) {
        val filtrado = valor.filter { it.isDigit() }.take(7)
        _viajeState.update {
            it.copy(odometroInicial = filtrado, errores = it.errores.copy(odometroInicial = null, general = null))
        }
    }

    fun onViajeOdometroFinalChange(valor: String) {
        val filtrado = valor.filter { it.isDigit() }.take(7)
        _viajeState.update {
            it.copy(odometroFinal = filtrado, errores = it.errores.copy(odometroFinal = null, general = null))
        }
    }

    fun onViajePeajesChange(valor: String) {
        val filtrado = valor.filter { it.isDigit() }.take(6)
        _viajeState.update {
            it.copy(peajesClp = filtrado, errores = it.errores.copy(peajesClp = null, general = null))
        }
    }

    fun onViajeJustificacionChange(valor: String) {
        _viajeState.update {
            it.copy(justificacion = valor.take(300), errores = it.errores.copy(justificacion = null, general = null))
        }
    }

    fun onViajeFotoCapturada(uriString: String) {
        _viajeState.update {
            it.copy(fotoUri = uriString, errores = it.errores.copy(fotoRespaldo = null, general = null))
        }
    }

    fun onUbicacionGpsActualizada(coordenadas: String) {
        _viajeState.update { it.copy(gpsActual = coordenadas) }
    }

    fun prepararFormularioViaje() {
        val enCurso = obtenerViajeEnCurso()
        if (enCurso != null) {
            val destino = _destinos.value.find { it.id == enCurso.destinoId }
            _viajeState.update {
                it.copy(
                    destinoId = enCurso.destinoId,
                    vehiculoPatente = enCurso.vehiculoPatente,
                    odometroInicial = enCurso.odometroInicial.toString(),
                    odometroFinal = "",
                    peajesClp = (destino?.peajeBaseClp ?: enCurso.peajesClp).toString(),
                    justificacion = "",
                    fotoUri = enCurso.fotoUri,
                    guardando = false,
                    errores = ViajeErrores()
                )
            }
        } else {
            val destDefault = _destinos.value.firstOrNull()
            val vehiculosDisp = obtenerVehiculosDisponiblesConductor()
            val vehDefault = vehiculosDisp.firstOrNull()
            val ultimoOdo = vehDefault?.let { obtenerUltimoOdometroVehiculo(it.patente) } ?: 0
            _viajeState.update {
                it.copy(
                    destinoId = destDefault?.id ?: "",
                    vehiculoPatente = vehDefault?.patente ?: "",
                    odometroInicial = if (ultimoOdo > 0) ultimoOdo.toString() else "",
                    odometroFinal = "",
                    peajesClp = (destDefault?.peajeBaseClp ?: 0).toString(),
                    justificacion = "",
                    fotoUri = "",
                    guardando = false,
                    errores = ViajeErrores()
                )
            }
        }
    }

    fun confirmarInicioViaje(onExito: () -> Unit = {}) {
        val usuario = _usuarioActual.value
        if (usuario == null || usuario.rol != RolUsuario.TECNICO) {
            _viajeState.update {
                it.copy(errores = ViajeErrores(general = "Solo un Técnico de Servicio autenticado puede iniciar traslados."))
            }
            return
        }
        if (_viajeState.value.guardando) return
        if (obtenerViajeEnCurso() != null) {
            _viajeState.update {
                it.copy(errores = ViajeErrores(general = "Ya tienes un traslado en curso. Debes finalizarlo primero."))
            }
            return
        }

        val st = _viajeState.value
        val destino = _destinos.value.find { it.id == st.destinoId }
        val vehiculo = _vehiculos.value.find { it.patente.equals(st.vehiculoPatente, ignoreCase = true) }

        val ocupadoPorOtro = vehiculo != null && _traslados.value.any {
            it.estadoAuditoria == EstadoAuditoria.EN_RUTA &&
                it.vehiculoPatente.equals(vehiculo.patente, ignoreCase = true) &&
                !it.tecnicoCorreo.equals(usuario.correo, ignoreCase = true)
        }

        val errDestino = if (destino == null) "Seleccione una clínica u hospital activo" else null
        val errVehiculo = when {
            vehiculo == null -> "Seleccione un vehículo disponible"
            ocupadoPorOtro -> "El vehículo ${vehiculo.patente} está actualmente en ruta con otro técnico"
            else -> null
        }
        val ultimoOdo = vehiculo?.let { obtenerUltimoOdometroVehiculo(it.patente) } ?: 0
        val errOdoIni = ValidadorTeqRuta.validarOdometroInicial(st.odometroInicial, ultimoOdo)

        if (errDestino != null || errVehiculo != null || errOdoIni != null) {
            _viajeState.update {
                it.copy(
                    errores = ViajeErrores(
                        destinoId = errDestino,
                        vehiculoPatente = errVehiculo,
                        odometroInicial = errOdoIni
                    )
                )
            }
            return
        }

        val odoIni = st.odometroInicial.trim().toInt()
        val idViaje = generarIdUnico("TR")
        val horaInicio = obtenerFechaHoraActual()
        val tarifaActual = _tarifas.value

        val trasladoLocalBase = Traslado(
            id = idViaje,
            tecnicoNombre = usuario.nombre,
            tecnicoCorreo = usuario.correo,
            destinoId = destino!!.id,
            destinoNombre = destino.nombre,
            destinoCiudad = destino.ciudad,
            distanciaOficialKm = destino.distanciaOficialKm,
            vehiculoPatente = vehiculo!!.patente,
            vehiculoMarca = vehiculo.marcaModelo,
            vehiculoTipo = vehiculo.tipo,
            rendimientoAplicado = vehiculo.rendimientoKmL,
            tarifaCombustibleAplicada = tarifaActual.precioCombustibleLitro,
            reembolsoKmAplicado = if (vehiculo.tipo.equals("Particular", true)) tarifaActual.reembolsoParticularKm else 0,
            fechaHoraInicio = horaInicio,
            odometroInicial = odoIni,
            gpsInicio = st.gpsActual,
            fotoUri = st.fotoUri,
            estadoAuditoria = EstadoAuditoria.EN_RUTA,
            sincronizado = false
        )

        viewModelScope.launch {
            _viajeState.update { it.copy(guardando = true, errores = ViajeErrores()) }
            val dto = IniciarViajeRequestDto(
                id = idViaje,
                destinoId = destino.id,
                vehiculoPatente = vehiculo.patente,
                odometroInicial = odoIni,
                gpsInicio = st.gpsActual,
                fotoUri = st.fotoUri,
                fechaHoraInicio = horaInicio
            )

            val remoto = repository.iniciarTrasladoRemoto(dto)
            remoto.fold(
                onSuccess = { guardadoServidor ->
                    val consolidado = guardadoServidor.copy(
                        fotoUri = st.fotoUri.ifBlank { guardadoServidor.fotoUri },
                        sincronizado = true
                    )
                    val nuevaLista = listOf(consolidado) + _traslados.value.filterNot { it.id == consolidado.id }
                    _traslados.value = nuevaLista
                    repository.local.guardarTraslados(nuevaLista)
                    _viajeState.update { it.copy(guardando = false) }
                    mostrarFeedbackAnimado("Viaje iniciado hacia ${destino.nombre} (sincronizado en línea)")
                    onExito()
                },
                onFailure = { error ->
                    if (ProveedorRetrofit.esServidorInalcanzable(error)) {
                        val nuevaLista = listOf(trasladoLocalBase) + _traslados.value
                        _traslados.value = nuevaLista
                        repository.local.guardarTraslados(nuevaLista)
                        _conexionState.update { it.copy(conectadoOnline = false) }
                        _viajeState.update { it.copy(guardando = false) }
                        mostrarFeedbackAnimado("Viaje iniciado en modo Offline. Se sincronizará al recuperar señal.")
                        onExito()
                    } else {
                        _viajeState.update {
                            it.copy(
                                guardando = false,
                                errores = ViajeErrores(general = ProveedorRetrofit.extraerMensajeError(error))
                            )
                        }
                    }
                }
            )
        }
    }

    fun confirmarFinalizacionViaje(onExito: () -> Unit = {}) {
        val usuario = _usuarioActual.value
        val enCurso = obtenerViajeEnCurso()
        if (usuario == null || usuario.rol != RolUsuario.TECNICO || enCurso == null) {
            _viajeState.update {
                it.copy(errores = ViajeErrores(general = "No existe un traslado activo asociado a tu sesión."))
            }
            return
        }
        if (_viajeState.value.guardando) return

        val st = _viajeState.value
        val errOdoFin = ValidadorTeqRuta.validarOdometroFinal(st.odometroFinal, enCurso.odometroInicial)
        val errPeajes = ValidadorTeqRuta.validarPeajes(st.peajesClp)

        val odoFinSeguro = st.odometroFinal.trim().toIntOrNull() ?: 0
        val kmRecorridos = if (errOdoFin == null) odoFinSeguro - enCurso.odometroInicial else 0
        val porcentajeDesv = ValidadorTeqRuta.calcularPorcentajeDesviacion(kmRecorridos, enCurso.distanciaOficialKm)
        val superaUmbral = porcentajeDesv > ValidadorTeqRuta.UMBRAL_DESVIACION_PCT

        val errJustif = if (errOdoFin == null) {
            ValidadorTeqRuta.validarJustificacion(st.justificacion, porcentajeDesv)
        } else null

        val fotoEfectiva = st.fotoUri.ifBlank { enCurso.fotoUri }
        val errFoto = if (fotoEfectiva.isBlank()) {
            "Debe capturar o adjuntar fotografía de respaldo del odómetro o peaje"
        } else null

        if (errOdoFin != null || errPeajes != null || errJustif != null || errFoto != null) {
            _viajeState.update {
                it.copy(
                    errores = ViajeErrores(
                        odometroFinal = errOdoFin,
                        peajesClp = errPeajes,
                        justificacion = errJustif,
                        fotoRespaldo = errFoto
                    )
                )
            }
            return
        }

        val peajes = st.peajesClp.trim().toInt()
        val horaFin = obtenerFechaHoraActual()

        // Polimorfismo POO: calcula segun si el vehiculo del viaje es Flota Empresa o Particular
        val vehiculoRef = Vehiculo(
            id = "",
            patente = enCurso.vehiculoPatente,
            marcaModelo = enCurso.vehiculoMarca,
            tipo = enCurso.vehiculoTipo,
            rendimientoKmL = enCurso.rendimientoAplicado,
            trabajadorAsignado = enCurso.tecnicoNombre
        )
        val tarifaSnapshot = ParametrosTarifa(
            precioCombustibleLitro = enCurso.tarifaCombustibleAplicada,
            reembolsoParticularKm = enCurso.reembolsoKmAplicado
        )
        val calculadora = vehiculoRef.crearCalculadora(tarifaSnapshot)
        val costoCombustible = calculadora.calcularCostoCombustible(kmRecorridos)
        val costoDesgaste = calculadora.calcularDesgasteParticular(kmRecorridos)
        val costoTotal = calculadora.calcularCostoTotal(kmRecorridos, peajes)

        val cerradoLocal = enCurso.copy(
            fechaHoraFin = horaFin,
            odometroFinal = odoFinSeguro,
            peajesClp = peajes,
            gpsFin = st.gpsActual,
            fotoUri = fotoEfectiva,
            kmDeclarados = kmRecorridos,
            porcentajeDesviacion = porcentajeDesv,
            tieneDesviacion = superaUmbral,
            justificacionTecnico = st.justificacion.trim().ifBlank { "Recorrido dentro del rango oficial." },
            costoCombustibleClp = costoCombustible,
            costoDesgasteParticularClp = costoDesgaste,
            costoTotalClp = costoTotal,
            estadoAuditoria = if (superaUmbral) EstadoAuditoria.CON_DESVIACION else EstadoAuditoria.VALIDADO,
            sincronizado = false
        )

        viewModelScope.launch {
            _viajeState.update { it.copy(guardando = true, errores = ViajeErrores()) }

            val dto = FinalizarViajeRequestDto(
                odometroFinal = odoFinSeguro,
                peajesClp = peajes,
                gpsFin = st.gpsActual,
                fotoUri = fotoEfectiva,
                justificacionTecnico = cerradoLocal.justificacionTecnico,
                fechaHoraFin = horaFin
            )

            // Si el viaje aun no existia en el servidor (se abrio offline), intentamos subir el lote completo
            val resultadoRemoto = if (enCurso.sincronizado) {
                repository.finalizarTrasladoRemoto(enCurso.id, dto)
            } else {
                repository.sincronizarCatalogosYTrasladosRemotos(usuario.rol).fold(
                    onSuccess = { repository.finalizarTrasladoRemoto(enCurso.id, dto) },
                    onFailure = { Result.failure(it) }
                )
            }

            resultadoRemoto.fold(
                onSuccess = { cerradoServidor ->
                    val consolidado = cerradoServidor.copy(
                        fotoUri = fotoEfectiva,
                        sincronizado = true
                    )
                    val nuevaLista = _traslados.value.map { if (it.id == enCurso.id) consolidado else it }
                    _traslados.value = nuevaLista
                    repository.local.guardarTraslados(nuevaLista)
                    _viajeState.update { it.copy(guardando = false) }
                    mostrarFeedbackAnimado("Visita cerrada y sincronizada. Costo total: $${consolidado.costoTotalClp} CLP")
                    onExito()
                },
                onFailure = { error ->
                    if (ProveedorRetrofit.esServidorInalcanzable(error)) {
                        val nuevaLista = _traslados.value.map { if (it.id == enCurso.id) cerradoLocal else it }
                        _traslados.value = nuevaLista
                        repository.local.guardarTraslados(nuevaLista)
                        _conexionState.update { it.copy(conectadoOnline = false) }
                        _viajeState.update { it.copy(guardando = false) }
                        mostrarFeedbackAnimado("Visita cerrada en modo Offline ($$costoTotal CLP). Pendiente de sincronizar.")
                        onExito()
                    } else {
                        _viajeState.update {
                            it.copy(
                                guardando = false,
                                errores = ViajeErrores(general = ProveedorRetrofit.extraerMensajeError(error))
                            )
                        }
                    }
                }
            )
        }
    }

    fun sincronizarViajesOffline() {
        if (_sincronizandoOffline.value) return
        viewModelScope.launch {
            _sincronizandoOffline.value = true
            val exito = aplicarSincronizacionDesdeServidor()
            _sincronizandoOffline.value = false
            if (exito) {
                mostrarFeedbackAnimado("Datos y traslados sincronizados con el servidor Spring Boot")
            } else {
                mostrarFeedbackAnimado("No hay conexión con el servidor. Tus registros siguen seguros en el teléfono.", esError = true)
            }
        }
    }

    // ========================================================================
    // P02: MANTENCIÓN DE CATÁLOGOS Y TARIFAS - EXCLUSIVO ROL ADMIN (CRUD)
    // ========================================================================
    fun onVehiculoPatenteChange(valor: String) {
        val limpia = valor.uppercase(Locale.ROOT).filter { it.isLetterOrDigit() || it == '-' }.take(8)
        _vehiculoFormState.update {
            it.copy(patente = limpia, errores = it.errores.copy(patente = null))
        }
    }

    fun onVehiculoMarcaChange(valor: String) {
        _vehiculoFormState.update {
            it.copy(marcaModelo = valor.take(80), errores = it.errores.copy(marcaModelo = null))
        }
    }

    fun onVehiculoTipoChange(valor: String) {
        _vehiculoFormState.update { it.copy(tipo = valor) }
    }

    fun onVehiculoRendimientoChange(valor: String) {
        val filtrado = valor.filter { it.isDigit() || it == '.' || it == ',' }.take(5)
        _vehiculoFormState.update {
            it.copy(rendimientoKmL = filtrado, errores = it.errores.copy(rendimientoKmL = null))
        }
    }

    fun onVehiculoTrabajadorChange(valor: String) {
        _vehiculoFormState.update {
            it.copy(trabajadorAsignado = valor.take(80), errores = it.errores.copy(trabajadorAsignado = null))
        }
    }

    fun cargarVehiculoParaEditar(vehiculo: Vehiculo) {
        _vehiculoFormState.value = VehiculoFormUiState(
            editandoId = vehiculo.id,
            patente = vehiculo.patente,
            marcaModelo = vehiculo.marcaModelo,
            tipo = vehiculo.tipo,
            rendimientoKmL = vehiculo.rendimientoKmL.toString(),
            trabajadorAsignado = vehiculo.trabajadorAsignado
        )
    }

    fun cancelarEdicionVehiculo() {
        _vehiculoFormState.value = VehiculoFormUiState()
    }

    fun validarYGuardarVehiculo() {
        if (_usuarioActual.value?.rol != RolUsuario.ADMIN) {
            mostrarFeedbackAnimado("Acción denegada: solo el Administrador puede gestionar la flota.", esError = true)
            return
        }

        val st = _vehiculoFormState.value
        val errFormatoPatente = ValidadorTeqRuta.validarPatenteChilena(st.patente)
        val patenteNormalizada = ValidadorTeqRuta.normalizarPatente(st.patente)

        val duplicada = errFormatoPatente == null && _vehiculos.value.any {
            it.patente.equals(patenteNormalizada, ignoreCase = true) && it.id != st.editandoId
        }
        val errPatente = when {
            errFormatoPatente != null -> errFormatoPatente
            duplicada -> "La patente $patenteNormalizada ya está registrada en la flota"
            else -> null
        }

        val marcaLimpia = st.marcaModelo.trim()
        val errMarca = if (marcaLimpia.length < 3) "Ingrese marca y modelo válidos (mín. 3 caracteres)" else null

        val rend = st.rendimientoKmL.replace(",", ".").toDoubleOrNull()
        val errRend = if (rend == null || rend < 1.0 || rend > 40.0) {
            "Ingrese un rendimiento válido entre 1 y 40 km/L"
        } else null

        val errTrab = ValidadorTeqRuta.validarNombrePersona(st.trabajadorAsignado)

        if (errPatente != null || errMarca != null || errRend != null || errTrab != null) {
            _vehiculoFormState.update {
                it.copy(
                    errores = VehiculoErrores(
                        patente = errPatente,
                        marcaModelo = errMarca,
                        rendimientoKmL = errRend,
                        trabajadorAsignado = errTrab
                    )
                )
            }
            return
        }

        val dto = VehiculoRequestDto(
            patente = patenteNormalizada,
            marcaModelo = marcaLimpia,
            tipo = st.tipo,
            rendimientoKmL = rend!!,
            trabajadorAsignado = st.trabajadorAsignado.trim()
        )

        viewModelScope.launch {
            val idEdicion = st.editandoId
            val resultado = if (idEdicion == null) {
                repository.crearVehiculoRemoto(dto)
            } else {
                repository.editarVehiculoRemoto(idEdicion, dto)
            }

            resultado.fold(
                onSuccess = { guardado ->
                    val nuevaLista = if (idEdicion == null) {
                        _vehiculos.value + guardado
                    } else {
                        _vehiculos.value.map { if (it.id == idEdicion) guardado else it }
                    }
                    _vehiculos.value = nuevaLista
                    repository.local.guardarVehiculos(nuevaLista)
                    _vehiculoFormState.value = VehiculoFormUiState()
                    mostrarFeedbackAnimado(
                        if (idEdicion == null) "Vehículo ${guardado.patente} agregado y sincronizado"
                        else "Vehículo ${guardado.patente} actualizado"
                    )
                },
                onFailure = { error ->
                    if (ProveedorRetrofit.esServidorInalcanzable(error)) {
                        val localObj = Vehiculo(
                            id = idEdicion ?: generarIdUnico("V"),
                            patente = patenteNormalizada,
                            marcaModelo = marcaLimpia,
                            tipo = st.tipo,
                            rendimientoKmL = rend,
                            trabajadorAsignado = st.trabajadorAsignado.trim()
                        )
                        val nuevaLista = if (idEdicion == null) {
                            _vehiculos.value + localObj
                        } else {
                            _vehiculos.value.map { if (it.id == idEdicion) localObj else it }
                        }
                        _vehiculos.value = nuevaLista
                        repository.local.guardarVehiculos(nuevaLista)
                        _vehiculoFormState.value = VehiculoFormUiState()
                        mostrarFeedbackAnimado("Vehículo ${localObj.patente} guardado localmente (modo Offline)")
                    } else {
                        mostrarFeedbackAnimado(ProveedorRetrofit.extraerMensajeError(error), esError = true)
                    }
                }
            )
        }
    }

    fun eliminarVehiculo(vehiculo: Vehiculo) {
        if (_usuarioActual.value?.rol != RolUsuario.ADMIN) return
        val enRuta = _traslados.value.any {
            it.estadoAuditoria == EstadoAuditoria.EN_RUTA &&
                it.vehiculoPatente.equals(vehiculo.patente, ignoreCase = true)
        }
        if (enRuta) {
            mostrarFeedbackAnimado("No se puede eliminar ${vehiculo.patente} mientras tiene un viaje en ruta.", esError = true)
            return
        }

        viewModelScope.launch {
            val res = repository.eliminarVehiculoRemoto(vehiculo.id)
            if (res.isSuccess || ProveedorRetrofit.esServidorInalcanzable(res.exceptionOrNull()!!)) {
                val nuevaLista = _vehiculos.value.filterNot { it.id == vehiculo.id }
                _vehiculos.value = nuevaLista
                repository.local.guardarVehiculos(nuevaLista)
                if (_vehiculoFormState.value.editandoId == vehiculo.id) {
                    _vehiculoFormState.value = VehiculoFormUiState()
                }
                mostrarFeedbackAnimado("Vehículo ${vehiculo.patente} eliminado del catálogo")
            } else {
                mostrarFeedbackAnimado(ProveedorRetrofit.extraerMensajeError(res.exceptionOrNull()!!), esError = true)
            }
        }
    }

    // Catastro de Destinos (CRUD)
    fun onDestinoNombreChange(valor: String) {
        _destinoFormState.update { it.copy(nombre = valor.take(120), errores = it.errores.copy(nombre = null)) }
    }

    fun onDestinoCiudadChange(valor: String) {
        _destinoFormState.update { it.copy(ciudad = valor.take(60), errores = it.errores.copy(ciudad = null)) }
    }

    fun onDestinoDireccionChange(valor: String) {
        _destinoFormState.update { it.copy(direccion = valor.take(150), errores = it.errores.copy(direccion = null)) }
    }

    fun onDestinoDistanciaChange(valor: String) {
        val filtrado = valor.filter { it.isDigit() || it == '.' || it == ',' }.take(6)
        _destinoFormState.update {
            it.copy(distanciaOficialKm = filtrado, errores = it.errores.copy(distanciaOficialKm = null))
        }
    }

    fun onDestinoPeajeChange(valor: String) {
        val filtrado = valor.filter { it.isDigit() }.take(6)
        _destinoFormState.update {
            it.copy(peajeBaseClp = filtrado, errores = it.errores.copy(peajeBaseClp = null))
        }
    }

    fun cargarDestinoParaEditar(destino: DestinoClinica) {
        _destinoFormState.value = DestinoFormUiState(
            editandoId = destino.id,
            nombre = destino.nombre,
            ciudad = destino.ciudad,
            direccion = destino.direccion,
            distanciaOficialKm = destino.distanciaOficialKm.toString(),
            peajeBaseClp = destino.peajeBaseClp.toString()
        )
    }

    fun cancelarEdicionDestino() {
        _destinoFormState.value = DestinoFormUiState()
    }

    fun validarYGuardarDestino() {
        if (_usuarioActual.value?.rol != RolUsuario.ADMIN) {
            mostrarFeedbackAnimado("Acción denegada: solo el Administrador puede modificar destinos.", esError = true)
            return
        }

        val st = _destinoFormState.value
        val nomLimpio = st.nombre.trim()
        val ciuLimpia = st.ciudad.trim()
        val dirLimpia = st.direccion.trim()
        val dist = st.distanciaOficialKm.replace(",", ".").toDoubleOrNull()
        val errPeaje = ValidadorTeqRuta.validarPeajes(st.peajeBaseClp)

        val duplicado = _destinos.value.any {
            it.nombre.equals(nomLimpio, ignoreCase = true) &&
                it.ciudad.equals(ciuLimpia, ignoreCase = true) &&
                it.id != st.editandoId
        }

        val errNom = when {
            nomLimpio.length < 3 -> "El nombre de la clínica u hospital es obligatorio (mín. 3 caracteres)"
            duplicado -> "Ya existe este destino registrado en $ciuLimpia"
            else -> null
        }
        val errCiu = if (ciuLimpia.length < 3) "Indique la ciudad del destino" else null
        val errDir = if (dirLimpia.length < 4) "Indique la dirección exacta del recinto" else null
        val errDist = if (dist == null || dist <= 0.0 || dist > 1500.0) {
            "Ingrese una distancia oficial válida entre 0.5 y 1.500 km"
        } else null

        if (errNom != null || errCiu != null || errDir != null || errDist != null || errPeaje != null) {
            _destinoFormState.update {
                it.copy(
                    errores = DestinoErrores(
                        nombre = errNom,
                        ciudad = errCiu,
                        direccion = errDir,
                        distanciaOficialKm = errDist,
                        peajeBaseClp = errPeaje
                    )
                )
            }
            return
        }

        val peajeVal = st.peajeBaseClp.trim().toInt()
        val dto = DestinoRequestDto(
            nombre = nomLimpio,
            ciudad = ciuLimpia,
            direccion = dirLimpia,
            distanciaOficialKm = dist!!,
            peajeBaseClp = peajeVal
        )

        viewModelScope.launch {
            val idEdicion = st.editandoId
            val res = if (idEdicion == null) {
                repository.crearDestinoRemoto(dto)
            } else {
                repository.editarDestinoRemoto(idEdicion, dto)
            }

            res.fold(
                onSuccess = { guardado ->
                    val nuevaLista = if (idEdicion == null) {
                        _destinos.value + guardado
                    } else {
                        _destinos.value.map { if (it.id == idEdicion) guardado else it }
                    }
                    _destinos.value = nuevaLista
                    repository.local.guardarDestinos(nuevaLista)
                    _destinoFormState.value = DestinoFormUiState()
                    mostrarFeedbackAnimado(
                        if (idEdicion == null) "Destino '${guardado.nombre}' guardado en el catastro"
                        else "Destino '${guardado.nombre}' actualizado"
                    )
                },
                onFailure = { error ->
                    if (ProveedorRetrofit.esServidorInalcanzable(error)) {
                        val localObj = DestinoClinica(
                            id = idEdicion ?: generarIdUnico("D"),
                            nombre = nomLimpio,
                            ciudad = ciuLimpia,
                            direccion = dirLimpia,
                            distanciaOficialKm = dist,
                            peajeBaseClp = peajeVal
                        )
                        val nuevaLista = if (idEdicion == null) {
                            _destinos.value + localObj
                        } else {
                            _destinos.value.map { if (it.id == idEdicion) localObj else it }
                        }
                        _destinos.value = nuevaLista
                        repository.local.guardarDestinos(nuevaLista)
                        _destinoFormState.value = DestinoFormUiState()
                        mostrarFeedbackAnimado("Destino '${localObj.nombre}' guardado localmente")
                    } else {
                        mostrarFeedbackAnimado(ProveedorRetrofit.extraerMensajeError(error), esError = true)
                    }
                }
            )
        }
    }

    fun eliminarDestino(destino: DestinoClinica) {
        if (_usuarioActual.value?.rol != RolUsuario.ADMIN) return
        val enRuta = _traslados.value.any {
            it.estadoAuditoria == EstadoAuditoria.EN_RUTA && it.destinoId == destino.id
        }
        if (enRuta) {
            mostrarFeedbackAnimado("No se puede eliminar '${destino.nombre}' porque hay un traslado en curso hacia ella.", esError = true)
            return
        }

        viewModelScope.launch {
            val res = repository.eliminarDestinoRemoto(destino.id)
            if (res.isSuccess || ProveedorRetrofit.esServidorInalcanzable(res.exceptionOrNull()!!)) {
                val nuevaLista = _destinos.value.filterNot { it.id == destino.id }
                _destinos.value = nuevaLista
                repository.local.guardarDestinos(nuevaLista)
                if (_destinoFormState.value.editandoId == destino.id) {
                    _destinoFormState.value = DestinoFormUiState()
                }
                mostrarFeedbackAnimado("Destino '${destino.nombre}' eliminado")
            } else {
                mostrarFeedbackAnimado(ProveedorRetrofit.extraerMensajeError(res.exceptionOrNull()!!), esError = true)
            }
        }
    }

    // Tarifas + API Externa Publica (mindicador.cl)
    fun onTarifaCombustibleChange(valor: String) {
        val filtrado = valor.filter { it.isDigit() }.take(4)
        _tarifaFormState.update {
            it.copy(precioCombustibleLitro = filtrado, errores = it.errores.copy(precioCombustibleLitro = null))
        }
    }

    fun onTarifaReembolsoChange(valor: String) {
        val filtrado = valor.filter { it.isDigit() }.take(4)
        _tarifaFormState.update {
            it.copy(reembolsoParticularKm = filtrado, errores = it.errores.copy(reembolsoParticularKm = null))
        }
    }

    fun consultarReferenciaCombustibleExterna() {
        if (_tarifaFormState.value.consultandoApiExterna) return
        viewModelScope.launch {
            _tarifaFormState.update { it.copy(consultandoApiExterna = true, errorApiExterna = null) }
            val res = repository.consultarReferenciaCombustiblePublica()
            res.fold(
                onSuccess = { ref ->
                    _tarifaFormState.update {
                        it.copy(
                            consultandoApiExterna = false,
                            referenciaExterna = ref,
                            errorApiExterna = null
                        )
                    }
                },
                onFailure = {
                    _tarifaFormState.update {
                        it.copy(
                            consultandoApiExterna = false,
                            errorApiExterna = "No se pudo consultar mindicador.cl. Verifique su conexión a internet."
                        )
                    }
                }
            )
        }
    }

    fun aplicarValorSugeridoApiExterna() {
        val sugerido = _tarifaFormState.value.referenciaExterna?.litro93ReferencialClp ?: return
        _tarifaFormState.update {
            it.copy(
                precioCombustibleLitro = sugerido.toString(),
                errores = it.errores.copy(precioCombustibleLitro = null)
            )
        }
    }

    fun validarYGuardarTarifas() {
        if (_usuarioActual.value?.rol != RolUsuario.ADMIN) {
            mostrarFeedbackAnimado("Solo el Administrador puede actualizar las tarifas centralizadas.", esError = true)
            return
        }

        val st = _tarifaFormState.value
        val precio = st.precioCombustibleLitro.toIntOrNull()
        val reembolso = st.reembolsoParticularKm.toIntOrNull()

        val errPrecio = if (precio == null || precio < 500 || precio > 3500) {
            "Ingrese un precio por litro válido entre $500 y $3.500 CLP"
        } else null
        val errReemb = if (reembolso == null || reembolso < 50 || reembolso > 1000) {
            "Ingrese un reembolso particular válido entre $50 y $1.000 CLP/km"
        } else null

        if (errPrecio != null || errReemb != null) {
            _tarifaFormState.update {
                it.copy(errores = TarifaErrores(precioCombustibleLitro = errPrecio, reembolsoParticularKm = errReemb))
            }
            return
        }

        viewModelScope.launch {
            val res = repository.actualizarTarifasRemoto(precio!!, reembolso!!)
            res.fold(
                onSuccess = { tarifaRemota ->
                    _tarifas.value = tarifaRemota
                    repository.local.guardarTarifas(tarifaRemota)
                    mostrarFeedbackAnimado("Tarifa actualizada a $$precio CLP/L y sincronizada en el servidor")
                },
                onFailure = { error ->
                    if (ProveedorRetrofit.esServidorInalcanzable(error)) {
                        val localTarifa = ParametrosTarifa(
                            precioCombustibleLitro = precio,
                            reembolsoParticularKm = reembolso,
                            ultimaActualizacion = "${obtenerFechaHoraActual()} (Local Offline)"
                        )
                        _tarifas.value = localTarifa
                        repository.local.guardarTarifas(localTarifa)
                        mostrarFeedbackAnimado("Tarifa actualizada en respaldo local a $$precio CLP/L")
                    } else {
                        mostrarFeedbackAnimado(ProveedorRetrofit.extraerMensajeError(error), esError = true)
                    }
                }
            )
        }
    }

    // ========================================================================
    // P04: AUDITORÍA DEL JEFE DE SERVICIO Y REPORTES DE FINANZAS
    // ========================================================================
    fun onFiltroClienteChange(cliente: String) {
        _filtroCliente.value = cliente
    }

    fun onFiltroVehiculoChange(patente: String) {
        _filtroVehiculo.value = patente
    }

    fun onFiltroTecnicoChange(tecnico: String) {
        _filtroTecnico.value = tecnico
    }

    fun onComentarioAuditoriaChange(trasladoId: String, comentario: String) {
        _comentariosAuditoria.update { it + (trasladoId to comentario.take(250)) }
        _erroresAuditoria.update { it - trasladoId }
    }

    fun auditarTraslado(trasladoId: String, aprobar: Boolean) {
        val jefe = _usuarioActual.value
        if (jefe == null || jefe.rol != RolUsuario.JEFE_SERVICIO) {
            mostrarFeedbackAnimado("Solo el Jefe de Servicio Técnico tiene autorización para auditar traslados.", esError = true)
            return
        }

        val objetivo = _traslados.value.find { it.id == trasladoId } ?: return
        if (objetivo.estadoAuditoria == EstadoAuditoria.EN_RUTA) {
            _erroresAuditoria.update {
                it + (trasladoId to "No se puede aprobar ni rechazar un traslado que aún sigue en ruta.")
            }
            return
        }

        val comentario = (_comentariosAuditoria.value[trasladoId] ?: objetivo.comentarioAuditoria).trim()
        if (comentario.length < 5 || !comentario.any { it.isLetter() }) {
            _erroresAuditoria.update {
                it + (trasladoId to "Ingrese un comentario de auditoría válido (mín. 5 caracteres con texto).")
            }
            return
        }

        viewModelScope.launch {
            val res = repository.auditarTrasladoRemoto(trasladoId, aprobar, comentario)
            res.fold(
                onSuccess = { auditadoRemoto ->
                    val nuevaLista = _traslados.value.map {
                        if (it.id == trasladoId) auditadoRemoto.copy(fotoUri = it.fotoUri.ifBlank { auditadoRemoto.fotoUri }, sincronizado = true)
                        else it
                    }
                    _traslados.value = nuevaLista
                    repository.local.guardarTraslados(nuevaLista)
                    mostrarFeedbackAnimado(
                        if (aprobar) "Traslado $trasladoId aprobado y registrado en servidor"
                        else "Traslado $trasladoId rechazado / observado"
                    )
                },
                onFailure = { error ->
                    if (ProveedorRetrofit.esServidorInalcanzable(error)) {
                        val nuevoEstado = if (aprobar) EstadoAuditoria.APROBADO else EstadoAuditoria.RECHAZADO
                        val nuevaLista = _traslados.value.map { t ->
                            if (t.id == trasladoId) {
                                t.copy(
                                    estadoAuditoria = nuevoEstado,
                                    comentarioAuditoria = comentario,
                                    auditadoPor = jefe.nombre,
                                    sincronizado = false
                                )
                            } else t
                        }
                        _traslados.value = nuevaLista
                        repository.local.guardarTraslados(nuevaLista)
                        mostrarFeedbackAnimado("Auditoría de $trasladoId guardada localmente (Offline)")
                    } else {
                        _erroresAuditoria.update {
                            it + (trasladoId to ProveedorRetrofit.extraerMensajeError(error))
                        }
                    }
                }
            )
        }
    }

    private fun generarIdUnico(prefijo: String): String {
        val sufijo = UUID.randomUUID().toString().replace("-", "").take(6).uppercase(Locale.ROOT)
        return "$prefijo-$sufijo"
    }

    private fun obtenerFechaHoraActual(): String {
        val sdf = SimpleDateFormat("dd-MM-yyyy HH:mm", Locale.getDefault())
        return sdf.format(Date())
    }
}
