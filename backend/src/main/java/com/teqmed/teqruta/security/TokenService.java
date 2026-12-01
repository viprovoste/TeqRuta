package com.teqmed.teqruta.security;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.teqmed.teqruta.model.RolUsuario;
import com.teqmed.teqruta.model.UsuarioEntity;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

@Service
public class TokenService {

    private final String secretKey;
    private final long expirationMs;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public TokenService(
            @Value("${teqruta.security.secret}") String secretKey,
            @Value("${teqruta.security.expiration-ms:43200000}") long expirationMs
    ) {
        this.secretKey = secretKey;
        this.expirationMs = expirationMs;
    }

    public String generarToken(UsuarioEntity usuario) {
        try {
            Map<String, Object> header = Map.of("alg", "HS256", "typ", "JWT");
            Map<String, Object> payload = new LinkedHashMap<>();
            payload.put("sub", usuario.getId());
            payload.put("correo", usuario.getCorreo());
            payload.put("nombre", usuario.getNombre());
            payload.put("rol", usuario.getRol().name());
            payload.put("exp", System.currentTimeMillis() + expirationMs);

            String headerB64 = encodeUrl(objectMapper.writeValueAsBytes(header));
            String payloadB64 = encodeUrl(objectMapper.writeValueAsBytes(payload));
            String contenido = headerB64 + "." + payloadB64;
            String firma = firmarHmacBase64Url(contenido);
            return contenido + "." + firma;
        } catch (Exception e) {
            throw new IllegalStateException("No se pudo firmar el token de sesion", e);
        }
    }

    public Optional<UsuarioAutenticado> validarToken(String token) {
        if (token == null || token.isBlank()) {
            return Optional.empty();
        }
        String[] partes = token.trim().split("\\.");
        if (partes.length != 3) {
            return Optional.empty();
        }
        try {
            String contenido = partes[0] + "." + partes[1];
            String firmaEsperada = firmarHmacBase64Url(contenido);
            if (!MessageDigest.isEqual(
                    firmaEsperada.getBytes(StandardCharsets.UTF_8),
                    partes[2].getBytes(StandardCharsets.UTF_8)
            )) {
                return Optional.empty();
            }

            byte[] payloadBytes = Base64.getUrlDecoder().decode(partes[1]);
            Map<String, Object> datos = objectMapper.readValue(payloadBytes, new TypeReference<>() {});

            Number exp = (Number) datos.get("exp");
            if (exp == null || System.currentTimeMillis() > exp.longValue()) {
                return Optional.empty();
            }

            String id = String.valueOf(datos.get("sub"));
            String correo = String.valueOf(datos.get("correo"));
            String nombre = String.valueOf(datos.get("nombre"));
            RolUsuario rol = RolUsuario.valueOf(String.valueOf(datos.get("rol")));
            return Optional.of(new UsuarioAutenticado(id, correo, nombre, rol));
        } catch (Exception e) {
            return Optional.empty();
        }
    }

    public String calcularFirmaHex(String metodo, String ruta, String timestamp) {
        try {
            String mensaje = metodo.toUpperCase() + "|" + ruta + "|" + timestamp;
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secretKey.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            byte[] raw = mac.doFinal(mensaje.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder(raw.length * 2);
            for (byte b : raw) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (Exception e) {
            throw new IllegalStateException("Error calculando firma HMAC", e);
        }
    }

    public boolean verificarFirmaPeticion(String metodo, String ruta, String timestamp, String firmaRecibida) {
        if (timestamp == null || timestamp.isBlank() || firmaRecibida == null || firmaRecibida.isBlank()) {
            return false;
        }
        try {
            long ts = Long.parseLong(timestamp.trim());
            long diferencia = Math.abs(System.currentTimeMillis() - ts);
            // Tolerancia de 15 minutos por desfase de reloj en celulares
            if (diferencia > 15 * 60 * 1000L) {
                return false;
            }
            String esperada = calcularFirmaHex(metodo, ruta, timestamp.trim());
            return MessageDigest.isEqual(
                    esperada.getBytes(StandardCharsets.UTF_8),
                    firmaRecibida.trim().toLowerCase().getBytes(StandardCharsets.UTF_8)
            );
        } catch (NumberFormatException e) {
            return false;
        }
    }

    private String firmarHmacBase64Url(String texto) throws Exception {
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(secretKey.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
        byte[] raw = mac.doFinal(texto.getBytes(StandardCharsets.UTF_8));
        return encodeUrl(raw);
    }

    private String encodeUrl(byte[] bytes) {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }
}
