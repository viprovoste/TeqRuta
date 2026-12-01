package com.teqmed.teqruta.data.remote

import okhttp3.Interceptor
import okhttp3.Response
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

/**
 * Interceptor OkHttp que:
 * 1. Incluye 'ngrok-skip-browser-warning' para que los tuneles ngrok respondan JSON directo sin HTML intermedio.
 * 2. Adjunta el token firmado 'Authorization: Bearer <token>' del usuario autenticado.
 * 3. Firma digitalmente cada peticion con HMAC-SHA256 ('X-TeqRuta-Signature' + 'X-TeqRuta-Timestamp').
 */
class FirmaApiInterceptor(
    private val obtenerToken: () -> String?,
    private val claveFirmaSecreta: String = CLAVE_FIRMA_COMPARTIDA
) : Interceptor {

    companion object {
        const val CLAVE_FIRMA_COMPARTIDA = "TeqMed_Biobio_ClaveFirmaSegura_2026_DSY1105"

        fun generarFirmaHmacHex(
            metodo: String,
            ruta: String,
            timestamp: String,
            secreto: String = CLAVE_FIRMA_COMPARTIDA
        ): String {
            val mensaje = "${metodo.uppercase()}|$ruta|$timestamp"
            val mac = Mac.getInstance("HmacSHA256")
            mac.init(SecretKeySpec(secreto.toByteArray(Charsets.UTF_8), "HmacSHA256"))
            val bytes = mac.doFinal(mensaje.toByteArray(Charsets.UTF_8))
            return bytes.joinToString("") { "%02x".format(it) }
        }
    }

    override fun intercept(chain: Interceptor.Chain): Response {
        val original = chain.request()
        val timestamp = System.currentTimeMillis().toString()
        val firma = generarFirmaHmacHex(
            metodo = original.method,
            ruta = original.url.encodedPath,
            timestamp = timestamp,
            secreto = claveFirmaSecreta
        )

        val builder = original.newBuilder()
            .header("Accept", "application/json")
            .header("ngrok-skip-browser-warning", "true")
            .header("X-TeqRuta-Timestamp", timestamp)
            .header("X-TeqRuta-Signature", firma)

        val token = obtenerToken()
        if (!token.isNullOrBlank()) {
            builder.header("Authorization", "Bearer $token")
        }

        return chain.proceed(builder.build())
    }
}
