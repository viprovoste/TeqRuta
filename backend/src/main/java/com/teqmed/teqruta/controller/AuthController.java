package com.teqmed.teqruta.controller;

import com.teqmed.teqruta.dto.AuthDtos.AuthResponse;
import com.teqmed.teqruta.dto.AuthDtos.LoginRequest;
import com.teqmed.teqruta.dto.AuthDtos.RecuperarClaveRequest;
import com.teqmed.teqruta.dto.AuthDtos.RegistroRequest;
import com.teqmed.teqruta.dto.AuthDtos.UsuarioDto;
import com.teqmed.teqruta.model.RolUsuario;
import com.teqmed.teqruta.model.UsuarioEntity;
import com.teqmed.teqruta.repository.UsuarioRepository;
import com.teqmed.teqruta.security.TokenService;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Pattern;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private static final Pattern REGEX_CORREO = Pattern.compile("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");

    private final UsuarioRepository usuarioRepo;
    private final PasswordEncoder codificadorClave;
    private final TokenService tokenService;

    public AuthController(UsuarioRepository usuarioRepo, PasswordEncoder codificadorClave, TokenService tokenService) {
        this.usuarioRepo = usuarioRepo;
        this.codificadorClave = codificadorClave;
        this.tokenService = tokenService;
    }

    @PostMapping("/login")
    public AuthResponse iniciarSesion(@RequestBody LoginRequest req) {
        String correo = limpiarTexto(req.correo()).toLowerCase(Locale.ROOT);
        String clave = req.clave() != null ? req.clave() : "";

        if (correo.isEmpty() || clave.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Ingrese su correo y contrasena.");
        }

        UsuarioEntity cuenta = usuarioRepo.findByCorreoIgnoreCase(correo)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Credenciales invalidas. Revise correo y contrasena."));

        if (!codificadorClave.matches(clave, cuenta.getClaveHash())) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Credenciales invalidas. Revise correo y contrasena.");
        }

        String jwt = tokenService.generarToken(cuenta);
        return new AuthResponse(jwt, UsuarioDto.fromEntity(cuenta));
    }

    @PostMapping("/registro")
    public AuthResponse registrarCuenta(@RequestBody RegistroRequest req) {
        String nombre = limpiarTexto(req.nombre());
        String correo = limpiarTexto(req.correo()).toLowerCase(Locale.ROOT);
        String clave = req.clave() != null ? req.clave() : "";
        RolUsuario rolAsignado = req.rol() != null ? req.rol() : RolUsuario.TECNICO;

        if (nombre.length() < 3) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El nombre completo debe tener al menos 3 caracteres.");
        }
        if (!REGEX_CORREO.matcher(correo).matches()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Formato de correo invalido (ejemplo: nombre@teqmed.cl).");
        }
        if (clave.length() < 6 || clave.length() > 64) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La contrasena debe tener entre 6 y 64 caracteres.");
        }
        if (usuarioRepo.existsByCorreoIgnoreCase(correo)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Este correo ya se encuentra registrado en TeqRuta.");
        }

        String nuevoId = "U-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase(Locale.ROOT);
        UsuarioEntity nuevo = new UsuarioEntity(
                nuevoId,
                nombre,
                correo,
                codificadorClave.encode(clave),
                rolAsignado
        );
        usuarioRepo.save(nuevo);

        String jwt = tokenService.generarToken(nuevo);
        return new AuthResponse(jwt, UsuarioDto.fromEntity(nuevo));
    }

    @PostMapping("/recuperar-clave")
    public Map<String, String> recuperarContrasena(@RequestBody RecuperarClaveRequest req) {
        String correo = limpiarTexto(req.correo()).toLowerCase(Locale.ROOT);
        String nombreVerif = limpiarTexto(req.nombreVerificacion());
        String nuevaClave = req.nuevaClave() != null ? req.nuevaClave() : "";

        if (correo.isEmpty() || nombreVerif.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Complete su correo y nombre registrado para verificar identidad.");
        }
        if (nuevaClave.length() < 6 || nuevaClave.length() > 64) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La nueva contrasena debe tener al menos 6 caracteres.");
        }

        UsuarioEntity cuenta = usuarioRepo.findByCorreoIgnoreCase(correo)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "No existe una cuenta asociada a ese correo."));

        String primerNombreCuenta = cuenta.getNombre().trim().split("\\s+")[0].toLowerCase(Locale.ROOT);
        String nombreIngresadoLower = nombreVerif.toLowerCase(Locale.ROOT);
        if (!cuenta.getNombre().equalsIgnoreCase(nombreVerif) && !nombreIngresadoLower.contains(primerNombreCuenta)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El nombre ingresado no coincide con el titular de la cuenta.");
        }

        cuenta.setClaveHash(codificadorClave.encode(nuevaClave));
        usuarioRepo.save(cuenta);
        return Map.of("mensaje", "Contrasena restablecida correctamente. Ya puede iniciar sesion.");
    }

    private String limpiarTexto(String valor) {
        return valor == null ? "" : valor.trim();
    }
}
