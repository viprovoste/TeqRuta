package com.teqmed.teqruta.controller;

import com.teqmed.teqruta.dto.OperacionDtos.DestinoRequest;
import com.teqmed.teqruta.model.DestinoEntity;
import com.teqmed.teqruta.model.RolUsuario;
import com.teqmed.teqruta.security.AuthInterceptor;
import com.teqmed.teqruta.security.UsuarioAutenticado;
import com.teqmed.teqruta.service.CatalogoTeqMedService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/destinos")
public class DestinosController {

    private final CatalogoTeqMedService catalogo;

    public DestinosController(CatalogoTeqMedService catalogo) {
        this.catalogo = catalogo;
    }

    @GetMapping
    public List<DestinoEntity> consultarCatastro() {
        return catalogo.obtenerCatastroClinicas();
    }

    @GetMapping("/ciudades")
    public List<String> consultarCiudadesDisponibles() {
        java.util.LinkedHashSet<String> ciudades = new java.util.LinkedHashSet<>();
        catalogo.obtenerCatastroClinicas().forEach(d -> ciudades.add(d.getCiudad()));
        ciudades.addAll(List.of("Concepcion", "Talcahuano", "San Pedro de la Paz", "Chillan", "Los Angeles", "Temuco"));
        return ciudades.stream().toList();
    }

    @PostMapping
    public DestinoEntity altaClinica(HttpServletRequest req, @RequestBody DestinoRequest body) {
        validarAdmin(req);
        return catalogo.registrarClinica(body);
    }

    @PutMapping("/{id}")
    public DestinoEntity actualizarClinica(HttpServletRequest req, @PathVariable String id, @RequestBody DestinoRequest body) {
        validarAdmin(req);
        return catalogo.editarClinica(id, body);
    }

    @DeleteMapping("/{id}")
    public Map<String, String> bajaClinica(HttpServletRequest req, @PathVariable String id) {
        validarAdmin(req);
        catalogo.eliminarClinica(id);
        return Map.of("mensaje", "Clinica eliminada del catastro.");
    }

    private void validarAdmin(HttpServletRequest req) {
        UsuarioAutenticado u = (UsuarioAutenticado) req.getAttribute(AuthInterceptor.ATTR_USUARIO);
        if (u == null || u.rol() != RolUsuario.ADMIN) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Accion exclusiva del Administrador TEQMED.");
        }
    }
}
