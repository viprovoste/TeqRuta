package com.teqmed.teqruta.data.remote

import com.teqmed.teqruta.model.DestinoClinica
import com.teqmed.teqruta.model.ParametrosTarifa
import com.teqmed.teqruta.model.Traslado
import com.teqmed.teqruta.model.Vehiculo
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path

interface TeqRutaApiService {

    @GET("api/health")
    suspend fun verificarSalud(): HealthResponseDto

    // Autenticacion y cuentas de usuario
    @POST("api/auth/login")
    suspend fun login(@Body request: LoginRequestDto): AuthResponseDto

    @POST("api/auth/registro")
    suspend fun registrar(@Body request: RegistroRequestDto): AuthResponseDto

    @POST("api/auth/recuperar-clave")
    suspend fun recuperarClave(@Body request: RecuperarClaveRequestDto): Map<String, String>

    @GET("api/usuarios")
    suspend fun obtenerUsuarios(): List<UsuarioRemotoDto>

    @PUT("api/usuarios/perfil")
    suspend fun actualizarPerfil(@Body request: ActualizarPerfilRequestDto): UsuarioRemotoDto

    // Catalogo de flota de vehiculos
    @GET("api/vehiculos")
    suspend fun obtenerVehiculos(): List<Vehiculo>

    @POST("api/vehiculos")
    suspend fun crearVehiculo(@Body request: VehiculoRequestDto): Vehiculo

    @PUT("api/vehiculos/{id}")
    suspend fun editarVehiculo(@Path("id") id: String, @Body request: VehiculoRequestDto): Vehiculo

    @DELETE("api/vehiculos/{id}")
    suspend fun eliminarVehiculo(@Path("id") id: String): Map<String, String>

    // Catastro de destinos (clinicas y hospitales)
    @GET("api/destinos")
    suspend fun obtenerDestinos(): List<DestinoClinica>

    @GET("api/destinos/ciudades")
    suspend fun obtenerCiudades(): List<String>

    @POST("api/destinos")
    suspend fun crearDestino(@Body request: DestinoRequestDto): DestinoClinica

    @PUT("api/destinos/{id}")
    suspend fun editarDestino(@Path("id") id: String, @Body request: DestinoRequestDto): DestinoClinica

    @DELETE("api/destinos/{id}")
    suspend fun eliminarDestino(@Path("id") id: String): Map<String, String>

    // Tarifas centralizadas
    @GET("api/tarifas")
    suspend fun obtenerTarifas(): ParametrosTarifa

    @PUT("api/tarifas")
    suspend fun actualizarTarifas(@Body request: TarifaRequestDto): ParametrosTarifa

    // Traslados operativos y auditoria
    @GET("api/traslados")
    suspend fun obtenerTraslados(): List<Traslado>

    @POST("api/traslados/iniciar")
    suspend fun iniciarTraslado(@Body request: IniciarViajeRequestDto): Traslado

    @PUT("api/traslados/{id}/finalizar")
    suspend fun finalizarTraslado(@Path("id") id: String, @Body request: FinalizarViajeRequestDto): Traslado

    @PUT("api/traslados/{id}/auditar")
    suspend fun auditarTraslado(@Path("id") id: String, @Body request: AuditarTrasladoRequestDto): Traslado

    @POST("api/traslados/sincronizar")
    suspend fun sincronizarTraslados(@Body trasladosLocales: List<Traslado>): List<Traslado>
}
