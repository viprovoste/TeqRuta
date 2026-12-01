package com.teqmed.teqruta

import com.teqmed.teqruta.data.remote.FirmaApiInterceptor
import com.teqmed.teqruta.model.ParametrosTarifa
import com.teqmed.teqruta.model.ValidadorTeqRuta
import com.teqmed.teqruta.model.Vehiculo
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import io.kotest.matchers.string.shouldContain

class ValidadorYCalculoTest : StringSpec({

    "polimorfismo en vehiculo empresa vs particular debe diferenciar el reembolso por desgaste" {
        val tarifa = ParametrosTarifa(precioCombustibleLitro = 1320, reembolsoParticularKm = 150)

        val camionetaEmpresa = Vehiculo(
            id = "V01",
            patente = "KXYZ-89",
            marcaModelo = "Mitsubishi L200",
            tipo = "Empresa",
            rendimientoKmL = 14.0,
            trabajadorAsignado = "Juan Pérez"
        )
        val autoParticular = Vehiculo(
            id = "V03",
            patente = "ABCD-34",
            marcaModelo = "Suzuki Swift",
            tipo = "Particular",
            rendimientoKmL = 18.0,
            trabajadorAsignado = "Juan Pérez"
        )

        val calcEmpresa = camionetaEmpresa.crearCalculadora(tarifa)
        val calcParticular = autoParticular.crearCalculadora(tarifa)

        // 140 km a 14 km/L = 10 L * $1320 = $13.200 + $2.000 peaje = $15.200 (0 desgaste)
        calcEmpresa.calcularDesgasteParticular(140) shouldBe 0
        calcEmpresa.calcularCostoTotal(kmRecorridos = 140, peajesClp = 2000) shouldBe 15200

        // 180 km a 18 km/L = 10 L * $1320 = $13.200 + (180 * $150 = $27.000) + $2.000 = $42.200
        calcParticular.calcularDesgasteParticular(180) shouldBe 27000
        calcParticular.calcularCostoTotal(kmRecorridos = 180, peajesClp = 2000) shouldBe 42200
    }

    "calculo de desviacion mayor al 15 por ciento exige justificacion valida con palabras" {
        val desvChillan = ValidadorTeqRuta.calcularPorcentajeDesviacion(
            kmDeclarados = 125,
            distanciaOficialKm = 102.0
        )
        desvChillan shouldBe 22.5

        // Sin justificacion o solo numeros debe fallar
        ValidadorTeqRuta.validarJustificacion("", desvChillan) shouldNotBe null
        ValidadorTeqRuta.validarJustificacion("123456789", desvChillan) shouldNotBe null

        // Justificacion descriptiva debe pasar
        ValidadorTeqRuta.validarJustificacion("Desvío por obras viales en Ruta Itata", desvChillan) shouldBe null

        // Si la desviacion es menor o igual a 15%, la justificacion es opcional
        val desvNormal = ValidadorTeqRuta.calcularPorcentajeDesviacion(110, 100.0)
        desvNormal shouldBe 10.0
        ValidadorTeqRuta.validarJustificacion("", desvNormal) shouldBe null
    }

    "validador de odometro bloquea retroceso de kilometraje y errores de digitacion excesivos" {
        // El vehiculo tenia 45.335 km; ingresar 40.000 km debe dar error
        val errorRetroceso = ValidadorTeqRuta.validarOdometroInicial("40000", ultimoOdometroVehiculo = 45335)
        errorRetroceso shouldNotBe null
        errorRetroceso!! shouldContain "45335"

        // Odometro igual o superior al ultimo cerrado es valido
        ValidadorTeqRuta.validarOdometroInicial("45335", ultimoOdometroVehiculo = 45335) shouldBe null

        // Si el usuario digita un cero extra (453350 en vez de 45350 -> +408.015 km en un viaje) lo bloquea
        val errorDedo = ValidadorTeqRuta.validarOdometroFinal("453350", odometroInicial = 45335)
        errorDedo shouldNotBe null

        // Odometro final normal (+120 km) pasa sin errores
        ValidadorTeqRuta.validarOdometroFinal("45455", odometroInicial = 45335) shouldBe null
    }

    "normalizador de patente chilena y url de ngrok corrige entradas comunes del usuario" {
        ValidadorTeqRuta.validarPatenteChilena("kxyz89") shouldBe null
        ValidadorTeqRuta.normalizarPatente("kxyz89") shouldBe "KXYZ-89"
        ValidadorTeqRuta.validarPatenteChilena("123456") shouldNotBe null

        // Si el usuario pega link de ngrok sin https o con /api al final, lo normaliza limpio
        val urlLimpia = ValidadorTeqRuta.normalizarUrlServidor("mi-tunel.ngrok-free.app/api")
        urlLimpia shouldBe "https://mi-tunel.ngrok-free.app/"
        ValidadorTeqRuta.validarUrlServidor("https://mi-tunel.ngrok-free.app") shouldBe null
    }

    "firma hmac de api genera hash deterministico de 64 caracteres hexadecimales" {
        val firma1 = FirmaApiInterceptor.generarFirmaHmacHex(
            metodo = "post",
            ruta = "/api/traslados/iniciar",
            timestamp = "1700000000000"
        )
        val firma2 = FirmaApiInterceptor.generarFirmaHmacHex(
            metodo = "POST",
            ruta = "/api/traslados/iniciar",
            timestamp = "1700000000000"
        )
        firma1.length shouldBe 64
        firma1 shouldBe firma2
    }
})
