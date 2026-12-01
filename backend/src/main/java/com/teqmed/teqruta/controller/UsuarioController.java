package com.teqmed.teqruta.controller;

import com.teqmed.teqruta.dto.AuthDtos.ActualizarPerfilRequest;
import com.teqmed.teqruta.dto.AuthDtos.UsuarioDto;
import com.teqmed.teqruta.model.RolUsuario;
import com.teqmed.teqruta.model.UsuarioEntity;
import com.teqmed.teqruta.repository.UsuarioRepository;
import com.teqmed.teqruta.security.AuthInterceptor;
import com.teqmed.teqruta.security.UsuarioAutenticado;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
@RequestMapping("/api/usuarios")
public class UsuarioController {

    private final UsuarioRepository usuarioRepo;
    private final PasswordEncoder codificadorClave;

    public UsuarioController(UsuarioRepository usuarioRepo, PasswordEncoder codificadorClave) {
        this.usuarioRepo = usuarioRepo;
        this.codificadorClave = codificadorClave;
    }

    @GetMapping("/me")
    public UsuarioDto perfilActual(HttpServletRequest req) {
        UsuarioAutenticado auth = extraerSesion(req);
        UsuarioEntity cuenta = usuarioRepo.findById(auth.id())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Perfil no encontrado."));
        return UsuarioDto.fromEntity(cuenta);
    }

    @GetMapping
    public List<UsuarioDto> listarCuentasTeqMed(HttpServletRequest req) {
        UsuarioAutenticado auth = extraerSesion(req);
        if (!auth.tieneAlgunRol(RolUsuario.ADMIN, RolUsuario.JEFE_SERVICIO, RolUsuario.FINANZAS)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Su rol no tiene permiso para consultar el listado general de personal.");
        }
        return usuarioRepo.findAll().stream().map(UsuarioDto::fromEntity).toList();
    }

    @PutMapping("/perfil")
    public UsuarioDto modificarMiPerfil(HttpServletRequest req, @RequestBody ActualizarPerfilRequest datos) {
        UsuarioAutenticado auth = extraerSesion(req);
        UsuarioEntity cuenta = usuarioRepo.findById(auth.id())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Perfil no encontrado."));

        String nuevoNombre = datos.nombre() != null ? datos.nombre().trim() : "";
        if (nuevoNombre.length() < 3) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El nombre debe contener al menos 3 letras.");
        }
        cuenta.setNombre(nuevoNombre);

        String claveNueva = datos.nuevaClave() != null ? datos.nuevaClave() : "";
        if (!claveNueva.isBlank()) {
            String claveActual = datos.claveActual() != null ? datos.claveActual() : "";
            if (!codificadorClave.matches(claveActual, cuenta.getClaveHash())) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La contrasena actual ingresada no es correcta.");
            }
            if (claveNueva.length() < 6 || claveNueva.length() > 64) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La nueva contrasena debe tener al menos 6 caracteres.");
            }
            cuenta.setClaveHash(codificadorClave.encode(claveNueva));
        }

        usuarioRepo.save(cuenta);
        return UsuarioDto.fromEntity(cuenta);
    }

    private UsuarioAutenticado extraerSesion(HttpServletRequest req) {
        UsuarioAutenticado sesion = (UsuarioAutenticado) req.getAttribute(AuthInterceptor.ATTR_USUARIO);
        if (sesion == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Sesion no autenticada.");
        }
        return sesion;
    }
}
