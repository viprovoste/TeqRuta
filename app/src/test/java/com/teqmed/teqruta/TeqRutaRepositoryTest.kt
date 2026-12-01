package com.teqmed.teqruta

import com.teqmed.teqruta.data.AlmacenamientoLocal
import com.teqmed.teqruta.data.TeqRutaDataStore
import com.teqmed.teqruta.data.remote.AuthResponseDto
import com.teqmed.teqruta.data.remote.IndicadorItemDto
import com.teqmed.teqruta.data.remote.IndicadoresApiService
import com.teqmed.teqruta.data.remote.MindicadorResponseDto
import com.teqmed.teqruta.data.remote.ProveedorRetrofit
import com.teqmed.teqruta.data.remote.TeqRutaApiService
import com.teqmed.teqruta.data.remote.UsuarioRemotoDto
import com.teqmed.teqruta.model.DestinoClinica
import com.teqmed.teqruta.model.ParametrosTarifa
import com.teqmed.teqruta.model.RolUsuario
import com.teqmed.teqruta.model.Traslado
import com.teqmed.teqruta.model.Usuario
import com.teqmed.teqruta.model.Vehiculo
import com.teqmed.teqruta.repository.TeqRutaRepository
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.ints.shouldBeBetween
import io.kotest.matchers.shouldBe
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest

class AlmacenamientoEnMemoriaFalso : AlmacenamientoLocal {
    var correoSesion: String? = null
    var tokenSesion: String? = null
    var urlServidor: String = "http://10.0.2.2:8080/"
    var usuarios: List<Usuario> = TeqRutaDataStore.usuariosSemilla()
    var vehiculos: List<Vehiculo> = TeqRutaDataStore.vehiculosSemilla()
    var destinos: List<DestinoClinica> = TeqRutaDataStore.destinosSemilla()
    var tarifas: ParametrosTarifa = ParametrosTarifa()
    var traslados: List<Traslado> = TeqRutaDataStore.trasladosSemilla()

    override suspend fun obtenerSesionCorreo(): String? = correoSesion
    override suspend fun obtenerSesionToken(): String? = tokenSesion
    override suspend fun guardarSesionActiva(correo: String?, token: String?) {
        correoSesion = correo
        tokenSesion = token
    }
    override suspend fun obtenerUrlServidor(): String = urlServidor
    override suspend fun guardarUrlServidor(url: String) { urlServidor = url }
    override suspend fun obtenerUsuarios(): List<Usuario> = usuarios
    override suspend fun guardarUsuarios(lista: List<Usuario>) { usuarios = lista }
    override suspend fun obtenerVehiculos(): List<Vehiculo> = vehiculos
    override suspend fun guardarVehiculos(lista: List<Vehiculo>) { vehiculos = lista }
    override suspend fun obtenerDestinos(): List<DestinoClinica> = destinos
    override suspend fun guardarDestinos(lista: List<DestinoClinica>) { destinos = lista }
    override suspend fun obtenerTarifas(): ParametrosTarifa = tarifas
    override suspend fun guardarTarifas(tarifa: ParametrosTarifa) { tarifas = tarifa }
    override suspend fun obtenerTraslados(): List<Traslado> = traslados
    override suspend fun guardarTraslados(lista: List<Traslado>) { traslados = lista }
}

class TeqRutaRepositoryTest : StringSpec({

    "loginRemoto debe autenticar contra la API y almacenar el token firmado en memoria" {
        val mockApi = mockk<TeqRutaApiService>()
        val localFalso = AlmacenamientoEnMemoriaFalso()
        val proveedor = ProveedorRetrofit()

        val respuestaEsperada = AuthResponseDto(
            token = "header.payload.firmaValida",
            usuario = UsuarioRemotoDto("U01", "Juan Pérez", "juan.perez@teqmed.cl", RolUsuario.TECNICO)
        )
        coEvery { mockApi.login(any()) } returns respuestaEsperada

        val repo = TeqRutaRepository(
            local = localFalso,
            proveedorRetrofit = proveedor,
            apiOverride = mockApi
        )

        runTest {
            val res = repo.loginRemoto("juan.perez@teqmed.cl", "123456")
            res.isSuccess shouldBe true
            repo.obtenerTokenEnMemoria() shouldBe "header.payload.firmaValida"
        }
    }

    "sincronizarCatalogosYTrasladosRemotos envia pendientes offline al backend y actualiza cache local" {
        val mockApi = mockk<TeqRutaApiService>()
        val localFalso = AlmacenamientoEnMemoriaFalso()
        val proveedor = ProveedorRetrofit().apply { tokenSesion = "token_activo" }

        val tarifaServidor = ParametrosTarifa(1350, 160, "30-11-2026 10:00")
        val sincronizadosServidor = localFalso.traslados.map { it.copy(sincronizado = true) }

        coEvery { mockApi.obtenerVehiculos() } returns localFalso.vehiculos
        coEvery { mockApi.obtenerDestinos() } returns localFalso.destinos
        coEvery { mockApi.obtenerTarifas() } returns tarifaServidor
        coEvery { mockApi.sincronizarTraslados(any()) } returns sincronizadosServidor

        val repo = TeqRutaRepository(
            local = localFalso,
            proveedorRetrofit = proveedor,
            apiOverride = mockApi
        )

        runTest {
            val res = repo.sincronizarCatalogosYTrasladosRemotos(RolUsuario.TECNICO)
            res.isSuccess shouldBe true
            localFalso.tarifas.precioCombustibleLitro shouldBe 1350
            localFalso.traslados.all { it.sincronizado } shouldBe true
            coVerify(exactly = 1) { mockApi.sincronizarTraslados(any()) }
        }
    }

    "consultarReferenciaCombustiblePublica consume API externa sin alterar la tarifa oficial local" {
        val mockExterna = mockk<IndicadoresApiService>()
        val localFalso = AlmacenamientoEnMemoriaFalso()

        coEvery { mockExterna.consultarIndicadores() } returns MindicadorResponseDto(
            version = "1.7.0",
            dolar = IndicadorItemDto(codigo = "dolar", valor = 965.4, fecha = "2026-11-30T04:00:00.000Z"),
            uf = IndicadorItemDto(codigo = "uf", valor = 38120.0, fecha = "2026-11-30T04:00:00.000Z")
        )

        val repo = TeqRutaRepository(
            local = localFalso,
            indicadoresOverride = mockExterna
        )

        runTest {
            val res = repo.consultarReferenciaCombustiblePublica()
            res.isSuccess shouldBe true
            val ref = res.getOrThrow()
            ref.valorDolarClp shouldBe 965.4
            ref.litro93ReferencialClp.shouldBeBetween(950, 2200)
            // Verifica que no haya sobreescrito la tarifa propia del sistema
            localFalso.tarifas.precioCombustibleLitro shouldBe 1320
        }
    }
})
