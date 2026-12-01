package com.teqmed.teqruta.controller;

import com.teqmed.teqruta.dto.AuthDtos.UsuarioDto;
import com.teqmed.teqruta.model.RolUsuario;
import com.teqmed.teqruta.model.UsuarioEntity;
import com.teqmed.teqruta.repository.UsuarioRepository;
import com.teqmed.teqruta.security.AuthInterceptor;
import com.teqmed.teqruta.security.UsuarioAutenticado;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
@RequestMapping("/api/usuarios")
public class UsuarioController {

    private final UsuarioRepository usuarioRepo;

    public UsuarioController(UsuarioRepository usuarioRepo) {
        this.usuarioRepo = usuarioRepo;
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
        if (!auth.tieneAlgunRol(RolUsuario.ADMIN, RolUsuario.JEFE_SERVICIO)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Su rol no tiene permiso para consultar el listado general de personal.");
        }
        return usuarioRepo.findAll().stream().map(UsuarioDto::fromEntity).toList();
    }

    private UsuarioAutenticado extraerSesion(HttpServletRequest req) {
        UsuarioAutenticado sesion = (UsuarioAutenticado) req.getAttribute(AuthInterceptor.ATTR_USUARIO);
        if (sesion == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Sesion no autenticada.");
        }
        return sesion;
    }
}
