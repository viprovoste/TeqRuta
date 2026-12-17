package com.teqmed.teqruta

import android.app.Application
import com.teqmed.teqruta.data.remote.AuthResponseDto
import com.teqmed.teqruta.data.remote.ProveedorRetrofit
import com.teqmed.teqruta.data.remote.TeqRutaApiService
import com.teqmed.teqruta.data.remote.UsuarioRemotoDto
import com.teqmed.teqruta.model.EstadoAuditoria
import com.teqmed.teqruta.model.RolUsuario
import com.teqmed.teqruta.model.Vehiculo
import com.teqmed.teqruta.repository.TeqRutaRepository
import com.teqmed.teqruta.viewmodel.TeqRutaViewModel
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class TeqRutaViewModelTest : StringSpec({

    val dispatcherPrueba = UnconfinedTestDispatcher()

    beforeSpec {
        Dispatchers.setMain(dispatcherPrueba)
    }

    afterSpec {
        Dispatchers.resetMain()
    }

    fun crearViewModelPrueba(
        apiMock: TeqRutaApiService,
        localFalso: AlmacenamientoEnMemoriaFalso = AlmacenamientoEnMemoriaFalso()
    ): TeqRutaViewModel {
        val appMock = mockk<Application>(relaxed = true)
        val repo = TeqRutaRepository(
            local = localFalso,
            proveedorRetrofit = ProveedorRetrofit(),
            apiOverride = apiMock
        )
        return TeqRutaViewModel(
            application = appMock,
            repository = repo,
            ejecutarCargaInicial = false
        ).also { it.cargarDatosIniciales() }
    }

    "aislamiento por usuario impide que un tecnico vea o cierre el viaje en ruta de otro tecnico" {
        val apiMock = mockk<TeqRutaApiService>()
        coEvery { apiMock.verificarSalud() } throws IOException("Sin red")
        coEvery { apiMock.login(any()) } throws IOException("Sin red")
        coEvery { apiMock.iniciarTraslado(any()) } throws IOException("Sin red")

        val vm = crearViewModelPrueba(apiMock)

        runTest {
            vm.onLoginCorreoChange("juan.perez@teqmed.cl")
            vm.onLoginClaveChange("123456")
            vm.autenticarORegistrar {}

            vm.usuarioActual.value?.correo shouldBe "juan.perez@teqmed.cl"
            vm.prepararFormularioViaje()
            vm.onViajeOdometroInicialChange("45335")
            vm.confirmarInicioViaje()

            vm.obtenerViajeEnCurso()?.tecnicoCorreo shouldBe "juan.perez@teqmed.cl"

            vm.cerrarSesion()
            vm.onLoginCorreoChange("diego.munoz@teqmed.cl")
            vm.onLoginClaveChange("123456")
            vm.autenticarORegistrar {}

            vm.obtenerViajeEnCurso() shouldBe null
            vm.obtenerTrasladosDelConductorActual().all {
                it.tecnicoCorreo.equals("diego.munoz@teqmed.cl", ignoreCase = true)
            } shouldBe true
        }
    }

    "flujo offline de inicio y cierre de traslado calcula costos y marca pendiente de sincronizar" {
        val apiMock = mockk<TeqRutaApiService>()
        coEvery { apiMock.verificarSalud() } throws IOException("Offline")
        coEvery { apiMock.login(any()) } throws IOException("Offline")
        coEvery { apiMock.iniciarTraslado(any()) } throws IOException("Offline")
        coEvery { apiMock.obtenerVehiculos() } throws IOException("Offline")
        coEvery { apiMock.finalizarTraslado(any(), any()) } throws IOException("Offline")

        val vm = crearViewModelPrueba(apiMock)

        runTest {
            vm.rellenarCredencialesDemo(RolUsuario.TECNICO)
            vm.autenticarORegistrar {}

            vm.prepararFormularioViaje()
            vm.onViajeDestinoChange("D02")
            vm.onViajeVehiculoChange("ABCD-34")
            vm.onViajeOdometroInicialChange("12000")
            vm.confirmarInicioViaje()

            vm.obtenerViajeEnCurso()?.estadoAuditoria shouldBe EstadoAuditoria.EN_RUTA

            vm.prepararFormularioViaje()
            vm.onViajeOdometroFinalChange("12012")
            vm.onViajePeajesChange("0")
            vm.onViajeFotoCapturada("file:///evidencia_tablero.jpg")
            vm.confirmarFinalizacionViaje()

            vm.obtenerViajeEnCurso() shouldBe null
            val cerrado = vm.obtenerTrasladosDelConductorActual().first()
            cerrado.kmDeclarados shouldBe 12
            cerrado.estadoAuditoria shouldBe EstadoAuditoria.VALIDADO
            cerrado.sincronizado shouldBe false
            cerrado.costoDesgasteParticularClp shouldBe (12 * 150)
        }
    }

    "control de autorizacion por rol impide auditar viajes en ruta o modificar tarifas sin ser admin" {
        val apiMock = mockk<TeqRutaApiService>()
        coEvery { apiMock.verificarSalud() } throws IOException("Offline")
        coEvery { apiMock.login(any()) } returns AuthResponseDto(
            token = "jwt_jefe",
            usuario = UsuarioRemotoDto("U02", "Carlos Soto", "jefe@teqmed.cl", RolUsuario.JEFE_SERVICIO)
        )
        coEvery { apiMock.obtenerVehiculos() } throws IOException("Offline")

        val local = AlmacenamientoEnMemoriaFalso()
        val viajeActivo = local.traslados.first().copy(
            id = "TR-ACTIVO",
            estadoAuditoria = EstadoAuditoria.EN_RUTA
        )
        local.traslados = listOf(viajeActivo) + local.traslados

        val vm = crearViewModelPrueba(apiMock, local)

        runTest {
            vm.rellenarCredencialesDemo(RolUsuario.JEFE_SERVICIO)
            vm.autenticarORegistrar {}
            vm.usuarioActual.value?.rol shouldBe RolUsuario.JEFE_SERVICIO

            vm.onTarifaCombustibleChange("1990")
            vm.validarYGuardarTarifas()
            vm.tarifas.value.precioCombustibleLitro shouldBe 1320

            vm.onComentarioAuditoriaChange("TR-ACTIVO", "Comentario de prueba")
            vm.auditarTraslado("TR-ACTIVO", aprobar = true)
            vm.erroresAuditoria.value.containsKey("TR-ACTIVO") shouldBe true
            vm.traslados.value.first { it.id == "TR-ACTIVO" }.estadoAuditoria shouldBe EstadoAuditoria.EN_RUTA
        }
    }

    "administrador puede registrar y editar vehiculos validando formato chileno de patente" {
        val apiMock = mockk<TeqRutaApiService>()
        coEvery { apiMock.verificarSalud() } throws IOException("Offline")
        coEvery { apiMock.login(any()) } returns AuthResponseDto(
            token = "jwt_admin",
            usuario = UsuarioRemotoDto("U03", "Ana Rivas", "admin@teqmed.cl", RolUsuario.ADMIN)
        )
        coEvery { apiMock.obtenerVehiculos() } throws IOException("Offline")
        coEvery { apiMock.crearVehiculo(any()) } answers {
            Vehiculo("V-NUEVO", "RTYU-45", "Toyota Hilux", "Empresa", 12.5, "Juan Pérez")
        }

        val vm = crearViewModelPrueba(apiMock)

        runTest {
            vm.rellenarCredencialesDemo(RolUsuario.ADMIN)
            vm.autenticarORegistrar {}
            vm.usuarioActual.value?.rol shouldBe RolUsuario.ADMIN

            vm.onVehiculoPatenteChange("rtyu45")
            vm.onVehiculoMarcaChange("Toyota Hilux")
            vm.onVehiculoRendimientoChange("12.5")
            vm.onVehiculoTrabajadorChange("Juan Pérez")
            vm.validarYGuardarVehiculo()

            vm.vehiculos.value.any { it.patente == "RTYU-45" } shouldBe true
        }
    }
})
