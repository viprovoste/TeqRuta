package com.teqmed.teqruta

import com.teqmed.teqruta.data.remote.FirmaApiInterceptor
import com.teqmed.teqruta.model.ParametrosTarifa
import com.teqmed.teqruta.model.ValidadorTeqRuta
import com.teqmed.teqruta.model.Vehiculo
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe

class ValidadorYCalculoTest : StringSpec({

    "calculo polimorfico diferencia vehiculo de empresa y particular y detecta desvio sobre 15 por ciento" {
        val tarifa = ParametrosTarifa(precioCombustibleLitro = 1320, reembolsoParticularKm = 150)

        val camionetaEmpresa = Vehiculo("V01", "KXYZ-89", "Mitsubishi L200", "Empresa", 14.0, "Juan Pérez")
        val autoParticular = Vehiculo("V03", "ABCD-34", "Suzuki Swift", "Particular", 18.0, "Juan Pérez")

        camionetaEmpresa.crearCalculadora(tarifa).calcularCostoTotal(140, peajesClp = 2000) shouldBe 15200
        autoParticular.crearCalculadora(tarifa).calcularCostoTotal(180, peajesClp = 2000) shouldBe 42200

        val desvio = ValidadorTeqRuta.calcularPorcentajeDesviacion(125, 102.0)
        desvio shouldBe 22.5
        ValidadorTeqRuta.validarJustificacion("", desvio) shouldNotBe null
        ValidadorTeqRuta.validarJustificacion("Obras viales en Ruta Itata", desvio) shouldBe null
    }

    "validadores bloquean retroceso de odometro, dedazos, patentes invalidas y verifican firma HMAC" {
        ValidadorTeqRuta.validarOdometroInicial("40000", ultimoOdometroVehiculo = 45335) shouldNotBe null
        ValidadorTeqRuta.validarOdometroInicial("45335", ultimoOdometroVehiculo = 45335) shouldBe null
        ValidadorTeqRuta.validarOdometroFinal("453350", odometroInicial = 45335) shouldNotBe null
        ValidadorTeqRuta.validarOdometroFinal("45455", odometroInicial = 45335) shouldBe null

        ValidadorTeqRuta.normalizarPatente("kxyz89") shouldBe "KXYZ-89"
        ValidadorTeqRuta.normalizarUrlServidor("mi-tunel.ngrok-free.app/api") shouldBe "https://mi-tunel.ngrok-free.app/"

        val firma = FirmaApiInterceptor.generarFirmaHmacHex("POST", "/api/traslados/iniciar", "1700000000000")
        firma.length shouldBe 64
    }
})
