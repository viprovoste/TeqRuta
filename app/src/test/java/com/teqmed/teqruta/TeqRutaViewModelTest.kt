package com.teqmed.teqruta

import android.app.Application
import com.teqmed.teqruta.data.remote.AuthResponseDto
import com.teqmed.teqruta.data.remote.ProveedorRetrofit
import com.teqmed.teqruta.data.remote.TeqRutaApiService
import com.teqmed.teqruta.data.remote.UsuarioRemotoDto
import com.teqmed.teqruta.model.EstadoAuditoria
import com.teqmed.teqruta.model.RolUsuario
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

    beforeSpec { Dispatchers.setMain(dispatcherPrueba) }
    afterSpec { Dispatchers.resetMain() }

    fun crearViewModelPrueba(
        apiMock: TeqRutaApiService,
        localFalso: AlmacenamientoEnMemoriaFalso = AlmacenamientoEnMemoriaFalso()
    ): TeqRutaViewModel {
        val appMock = mockk<Application>(relaxed = true)
        val repo = TeqRutaRepository(local = localFalso, proveedorRetrofit = ProveedorRetrofit(), apiOverride = apiMock)
        return TeqRutaViewModel(application = appMock, repository = repo, ejecutarCargaInicial = false)
            .also { it.cargarDatosIniciales() }
    }

    "ciclo completo de traslado aisla viajes por cada tecnico y calcula costos en modo offline" {
        val apiMock = mockk<TeqRutaApiService>()
        coEvery { apiMock.verificarSalud() } throws IOException("Sin red")
        coEvery { apiMock.login(any()) } throws IOException("Sin red")
        coEvery { apiMock.iniciarTraslado(any()) } throws IOException("Sin red")
        coEvery { apiMock.obtenerVehiculos() } throws IOException("Sin red")
        coEvery { apiMock.finalizarTraslado(any(), any()) } throws IOException("Sin red")

        val vm = crearViewModelPrueba(apiMock)

        runTest {
            vm.onLoginCorreoChange("juan.perez@teqmed.cl")
            vm.onLoginClaveChange("123456")
            vm.autenticarORegistrar {}

            vm.prepararFormularioViaje()
            vm.onViajeDestinoChange("D02")
            vm.onViajeVehiculoChange("ABCD-34")
            vm.onViajeOdometroInicialChange("12000")
            vm.confirmarInicioViaje()

            // Otro tecnico no debe ver el viaje en ruta de Juan
            vm.cerrarSesion()
            vm.onLoginCorreoChange("diego.munoz@teqmed.cl")
            vm.onLoginClaveChange("123456")
            vm.autenticarORegistrar {}
            vm.obtenerViajeEnCurso() shouldBe null

            // Juan vuelve a entrar y cierra su visita con foto y odometro valido
            vm.cerrarSesion()
            vm.rellenarCredencialesDemo(RolUsuario.TECNICO)
            vm.autenticarORegistrar {}
            vm.prepararFormularioViaje()
            vm.onViajeOdometroFinalChange("12012")
            vm.onViajePeajesChange("0")
            vm.onViajeFotoCapturada("file:///respaldo.jpg")
            vm.confirmarFinalizacionViaje()

            val cerrado = vm.obtenerTrasladosDelConductorActual().first()
            cerrado.kmDeclarados shouldBe 12
            cerrado.estadoAuditoria shouldBe EstadoAuditoria.VALIDADO
        }
    }

    "autorizacion por rol impide cambiar tarifas sin ser admin ni auditar viajes que siguen en ruta" {
        val apiMock = mockk<TeqRutaApiService>()
        coEvery { apiMock.verificarSalud() } throws IOException("Offline")
        coEvery { apiMock.login(any()) } returns AuthResponseDto(
            token = "jwt_jefe",
            usuario = UsuarioRemotoDto("U02", "Carlos Soto", "jefe@teqmed.cl", RolUsuario.JEFE_SERVICIO)
        )
        coEvery { apiMock.obtenerVehiculos() } throws IOException("Offline")

        val local = AlmacenamientoEnMemoriaFalso()
        local.traslados = listOf(local.traslados.first().copy(id = "TR-ACTIVO", estadoAuditoria = EstadoAuditoria.EN_RUTA)) + local.traslados

        val vm = crearViewModelPrueba(apiMock, local)

        runTest {
            vm.rellenarCredencialesDemo(RolUsuario.JEFE_SERVICIO)
            vm.autenticarORegistrar {}

            vm.onTarifaCombustibleChange("1990")
            vm.validarYGuardarTarifas()
            vm.tarifas.value.precioCombustibleLitro shouldBe 1320

            vm.onComentarioAuditoriaChange("TR-ACTIVO", "Intento prematuro")
            vm.auditarTraslado("TR-ACTIVO", aprobar = true)
            vm.erroresAuditoria.value.containsKey("TR-ACTIVO") shouldBe true
        }
    }
})
