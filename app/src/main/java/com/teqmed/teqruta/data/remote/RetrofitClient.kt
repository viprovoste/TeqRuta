package com.teqmed.teqruta.data.remote

import com.teqmed.teqruta.model.ValidadorTeqRuta
import okhttp3.OkHttpClient
import org.json.JSONObject
import retrofit2.HttpException
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.io.IOException
import java.util.concurrent.TimeUnit

class ProveedorRetrofit {

    @Volatile
    var tokenSesion: String? = null

    @Volatile
    private var baseUrlActual: String = "http://10.0.2.2:8080/"

    @Volatile
    private var apiCacheada: TeqRutaApiService? = null

    fun obtenerUrlBase(): String = baseUrlActual

    @Synchronized
    fun actualizarUrlBase(nuevaUrl: String) {
        val normalizada = ValidadorTeqRuta.normalizarUrlServidor(nuevaUrl)
        if (normalizada != baseUrlActual || apiCacheada == null) {
            baseUrlActual = normalizada
            apiCacheada = construirServicioPropio(normalizada)
        }
    }

    @Synchronized
    fun apiPropia(): TeqRutaApiService {
        val existente = apiCacheada
        if (existente != null) return existente
        val creada = construirServicioPropio(baseUrlActual)
        apiCacheada = creada
        return creada
    }

    private fun construirServicioPropio(baseUrl: String): TeqRutaApiService {
        val clienteHttp = OkHttpClient.Builder()
            .addInterceptor(FirmaApiInterceptor(obtenerToken = { tokenSesion }))
            .connectTimeout(7, TimeUnit.SECONDS)
            .readTimeout(10, TimeUnit.SECONDS)
            .writeTimeout(10, TimeUnit.SECONDS)
            .build()

        return Retrofit.Builder()
            .baseUrl(baseUrl)
            .client(clienteHttp)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(TeqRutaApiService::class.java)
    }

    val apiExternaIndicadores: IndicadoresApiService by lazy {
        val clientePublico = OkHttpClient.Builder()
            .connectTimeout(8, TimeUnit.SECONDS)
            .readTimeout(8, TimeUnit.SECONDS)
            .build()

        Retrofit.Builder()
            .baseUrl("https://mindicador.cl/")
            .client(clientePublico)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(IndicadoresApiService::class.java)
    }

    companion object {
        private fun leerCuerpoSinConsumir(error: HttpException): String? {
            return try {
                error.response()?.errorBody()?.source()?.let { source ->
                    source.request(Long.MAX_VALUE)
                    source.buffer.clone().readUtf8()
                }
            } catch (_: Exception) {
                null
            }
        }

        /**
         * Detecta si el fallo proviene de falta de internet, servidor apagado o tunel ngrok cerrado
         * (codigos 502/503/504 o 404 HTML de ngrok sin JSON del backend).
         */
        fun esServidorInalcanzable(error: Throwable): Boolean {
            if (error is IOException) return true
            if (error is HttpException) {
                val codigo = error.code()
                if (codigo in listOf(502, 503, 504)) return true
                if (codigo == 404) {
                    val cuerpo = leerCuerpoSinConsumir(error).orEmpty()
                    return !cuerpo.contains("\"mensaje\"")
                }
            }
            return false
        }

        fun extraerMensajeError(error: Throwable): String {
            return when (error) {
                is HttpException -> {
                    val cuerpo = leerCuerpoSinConsumir(error)
                    if (!cuerpo.isNullOrBlank()) {
                        try {
                            val json = JSONObject(cuerpo)
                            val msg = json.optString("mensaje")
                            if (msg.isNotBlank()) return msg
                        } catch (_: Exception) {
                            // Respuesta HTML de proxy o ngrok caido
                        }
                    }
                    when (error.code()) {
                        401 -> "Sesión no autorizada o credenciales incorrectas."
                        403 -> "Tu rol de usuario no tiene permisos para realizar esta acción."
                        404 -> "El túnel ngrok o la ruta del servidor no está activa (verifique puerto 8080)."
                        409 -> "El registro ya existe o presenta un conflicto activo."
                        502, 503, 504 -> "El túnel ngrok está activo, pero Spring Boot en el puerto 8080 está apagado."
                        else -> "Error del servidor (HTTP ${error.code()})."
                    }
                }
                is IOException -> "Sin respuesta del servidor. Operando con respaldo local Offline-First."
                else -> error.localizedMessage ?: "Ocurrió un error inesperado."
            }
        }
    }
}
