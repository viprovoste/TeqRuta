package com.teqmed.teqruta;

import com.teqmed.teqruta.dto.AuthDtos.AuthResponse;
import com.teqmed.teqruta.dto.AuthDtos.LoginRequest;
import com.teqmed.teqruta.dto.OperacionDtos.AuditarTrasladoRequest;
import com.teqmed.teqruta.dto.OperacionDtos.FinalizarViajeRequest;
import com.teqmed.teqruta.dto.OperacionDtos.IniciarViajeRequest;
import com.teqmed.teqruta.dto.OperacionDtos.TarifaRequest;
import com.teqmed.teqruta.model.EstadoAuditoria;
import com.teqmed.teqruta.model.TrasladoEntity;
import com.teqmed.teqruta.security.TokenService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.*;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class TeqRutaBackendTests {

    @Autowired
    private TestRestTemplate rest;

    @Autowired
    private TokenService tokenService;

    private HttpHeaders cabecerasFirmadas(String token, String metodo, String ruta) {
        String ts = String.valueOf(System.currentTimeMillis());
        String firma = tokenService.calcularFirmaHex(metodo, ruta, ts);
        HttpHeaders h = new HttpHeaders();
        h.setBearerAuth(token);
        h.set("X-TeqRuta-Timestamp", ts);
        h.set("X-TeqRuta-Signature", firma);
        h.setContentType(MediaType.APPLICATION_JSON);
        return h;
    }

    private String loginComo(String correo, String clave) {
        ResponseEntity<AuthResponse> resp = rest.postForEntity(
                "/api/auth/login",
                new LoginRequest(correo, clave),
                AuthResponse.class
        );
        assertEquals(HttpStatus.OK, resp.getStatusCode());
        assertNotNull(resp.getBody());
        return resp.getBody().token();
    }

    @Test
    void loginEntregaTokenFirmadoYRechazaFirmaManipulada() {
        String token = loginComo("juan.perez@teqmed.cl", "123456");
        assertTrue(tokenService.validarToken(token).isPresent());
        assertTrue(tokenService.validarToken(token + "x").isEmpty());

        HttpHeaders adulteradas = new HttpHeaders();
        adulteradas.setBearerAuth(token);
        adulteradas.set("X-TeqRuta-Timestamp", String.valueOf(System.currentTimeMillis()));
        adulteradas.set("X-TeqRuta-Signature", "firma_falsa_123");

        ResponseEntity<String> resp = rest.exchange(
                "/api/traslados",
                HttpMethod.GET,
                new HttpEntity<>(adulteradas),
                String.class
        );
        assertEquals(HttpStatus.UNAUTHORIZED, resp.getStatusCode());
    }

    @Test
    void tecnicoSoloVeSusPropiosTrasladosYNoPuedeCambiarTarifas() {
        String tokenJuan = loginComo("juan.perez@teqmed.cl", "123456");

        ResponseEntity<TrasladoEntity[]> misViajes = rest.exchange(
                "/api/traslados",
                HttpMethod.GET,
                new HttpEntity<>(cabecerasFirmadas(tokenJuan, "GET", "/api/traslados")),
                TrasladoEntity[].class
        );
        assertEquals(HttpStatus.OK, misViajes.getStatusCode());
        assertNotNull(misViajes.getBody());
        for (TrasladoEntity tr : misViajes.getBody()) {
            assertEquals("juan.perez@teqmed.cl", tr.getTecnicoCorreo());
        }

        // Intento de modificar tarifa siendo TECNICO -> 403 Forbidden
        ResponseEntity<String> intentoTarifa = rest.exchange(
                "/api/tarifas",
                HttpMethod.PUT,
                new HttpEntity<>(new TarifaRequest(1400, 180), cabecerasFirmadas(tokenJuan, "PUT", "/api/tarifas")),
                String.class
        );
        assertEquals(HttpStatus.FORBIDDEN, intentoTarifa.getStatusCode());
    }

    @Test
    void cicloCompletoViajeParticularConDesviacionYAprobacionDeJefe() {
        String tokenJuan = loginComo("juan.perez@teqmed.cl", "123456");

        IniciarViajeRequest inicio = new IniciarViajeRequest(
                "TR-TEST-01",
                "D02", // Talcahuano: 11 km oficiales
                "ABCD-34", // Particular: 18 km/L
                12000,
                "Lat: -36.8269, Lon: -73.0497",
                "content://foto_inicio",
                "30-11-2026 10:00"
        );
        ResponseEntity<TrasladoEntity> respIni = rest.exchange(
                "/api/traslados/iniciar",
                HttpMethod.POST,
                new HttpEntity<>(inicio, cabecerasFirmadas(tokenJuan, "POST", "/api/traslados/iniciar")),
                TrasladoEntity.class
        );
        assertEquals(HttpStatus.OK, respIni.getStatusCode());
        assertEquals(EstadoAuditoria.EN_RUTA, respIni.getBody().getEstadoAuditoria());

        // Jefe intenta auditar viaje que sigue EN_RUTA -> debe rechazarse con 400
        String tokenJefe = loginComo("jefe@teqmed.cl", "123456");
        ResponseEntity<String> auditarEnRuta = rest.exchange(
                "/api/traslados/TR-TEST-01/auditar",
                HttpMethod.PUT,
                new HttpEntity<>(new AuditarTrasladoRequest(true, "Intento prematuro"), cabecerasFirmadas(tokenJefe, "PUT", "/api/traslados/TR-TEST-01/auditar")),
                String.class
        );
        assertEquals(HttpStatus.BAD_REQUEST, auditarEnRuta.getStatusCode());

        // Cerrar con 18 km (supera >15% los 11 km oficiales) sin justificacion -> 400
        String rutaFin = "/api/traslados/TR-TEST-01/finalizar";
        ResponseEntity<String> cierreSinJustif = rest.exchange(
                rutaFin,
                HttpMethod.PUT,
                new HttpEntity<>(new FinalizarViajeRequest(12018, 0, "GPS Fin", "content://foto_fin", "", "30-11-2026 11:00"), cabecerasFirmadas(tokenJuan, "PUT", rutaFin)),
                String.class
        );
        assertEquals(HttpStatus.BAD_REQUEST, cierreSinJustif.getStatusCode());

        // Cerrar con justificacion valida -> CON_DESVIACION y suma desgaste particular
        ResponseEntity<TrasladoEntity> cierreOk = rest.exchange(
                rutaFin,
                HttpMethod.PUT,
                new HttpEntity<>(new FinalizarViajeRequest(12018, 1000, "GPS Fin", "content://foto_fin", "Desvio por congestion en Av. Colon", "30-11-2026 11:00"), cabecerasFirmadas(tokenJuan, "PUT", rutaFin)),
                TrasladoEntity.class
        );
        assertEquals(HttpStatus.OK, cierreOk.getStatusCode());
        TrasladoEntity cerrado = cierreOk.getBody();
        assertNotNull(cerrado);
        assertTrue(cerrado.isTieneDesviacion());
        assertEquals(EstadoAuditoria.CON_DESVIACION, cerrado.getEstadoAuditoria());
        assertEquals(18 * 150, cerrado.getCostoDesgasteParticularClp());

        // Jefe aprueba el traslado cerrado
        ResponseEntity<TrasladoEntity> auditado = rest.exchange(
                "/api/traslados/TR-TEST-01/auditar",
                HttpMethod.PUT,
                new HttpEntity<>(new AuditarTrasladoRequest(true, "Desvio verificado con respaldo GPS"), cabecerasFirmadas(tokenJefe, "PUT", "/api/traslados/TR-TEST-01/auditar")),
                TrasladoEntity.class
        );
        assertEquals(HttpStatus.OK, auditado.getStatusCode());
        assertEquals(EstadoAuditoria.APROBADO, auditado.getBody().getEstadoAuditoria());
    }

    @Test
    void bloqueaOdometroMenorAlUltimoRegistradoEnElVehiculo() {
        String tokenDiego = loginComo("diego.munoz@teqmed.cl", "123456");
        // PQRS-12 tiene odometro 31232 en datos semilla
        IniciarViajeRequest odometroRetrocedido = new IniciarViajeRequest(
                "TR-TEST-ODO",
                "D01",
                "PQRS-12",
                15000,
                "GPS",
                "",
                "30-11-2026 12:00"
        );
        ResponseEntity<String> resp = rest.exchange(
                "/api/traslados/iniciar",
                HttpMethod.POST,
                new HttpEntity<>(odometroRetrocedido, cabecerasFirmadas(tokenDiego, "POST", "/api/traslados/iniciar")),
                String.class
        );
        assertEquals(HttpStatus.BAD_REQUEST, resp.getStatusCode());
    }

    @Test
    void perfilFinanzasConsultaResumenPeroNoPuedeAuditar() {
        String tokenFinanzas = loginComo("gerencia@teqmed.cl", "123456");

        ResponseEntity<String> resumen = rest.exchange(
                "/api/reportes/resumen",
                HttpMethod.GET,
                new HttpEntity<>(cabecerasFirmadas(tokenFinanzas, "GET", "/api/reportes/resumen")),
                String.class
        );
        assertEquals(HttpStatus.OK, resumen.getStatusCode());

        ResponseEntity<String> intentoAuditar = rest.exchange(
                "/api/traslados/TR-1001/auditar",
                HttpMethod.PUT,
                new HttpEntity<>(new AuditarTrasladoRequest(true, "Intento desde finanzas"), cabecerasFirmadas(tokenFinanzas, "PUT", "/api/traslados/TR-1001/auditar")),
                String.class
        );
        assertEquals(HttpStatus.FORBIDDEN, intentoAuditar.getStatusCode());
    }
}
