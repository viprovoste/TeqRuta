package com.teqmed.teqruta.data.remote

import retrofit2.http.GET

/**
 * Servicio Retrofit para consumir la API publica externa mindicador.cl (Banco Central de Chile),
 * usada como referencia publica para estimar el precio vigente del litro de combustible en Biobio.
 */
interface IndicadoresApiService {

    @GET("api")
    suspend fun consultarIndicadores(): MindicadorResponseDto
}
