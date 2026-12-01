package com.teqmed.teqruta.controller;

import com.teqmed.teqruta.dto.OperacionDtos.VehiculoRequest;
import com.teqmed.teqruta.model.RolUsuario;
import com.teqmed.teqruta.model.VehiculoEntity;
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
@RequestMapping("/api/vehiculos")
public class FlotaController {

    private final CatalogoTeqMedService catalogo;

    public FlotaController(CatalogoTeqMedService catalogo) {
        this.catalogo = catalogo;
    }

    @GetMapping
    public List<VehiculoEntity> consultarFlota() {
        return catalogo.obtenerFlota();
    }

    @PostMapping
    public VehiculoEntity altaVehiculo(HttpServletRequest req, @RequestBody VehiculoRequest body) {
        validarAdmin(req);
        return catalogo.registrarVehiculo(body);
    }

    @PutMapping("/{id}")
    public VehiculoEntity actualizarVehiculo(HttpServletRequest req, @PathVariable String id, @RequestBody VehiculoRequest body) {
        validarAdmin(req);
        return catalogo.editarVehiculo(id, body);
    }

    @DeleteMapping("/{id}")
    public Map<String, String> bajaVehiculo(HttpServletRequest req, @PathVariable String id) {
        validarAdmin(req);
        catalogo.darBajaVehiculo(id);
        return Map.of("mensaje", "Vehiculo dado de baja de la flota TEQMED.");
    }

    private void validarAdmin(HttpServletRequest req) {
        UsuarioAutenticado u = (UsuarioAutenticado) req.getAttribute(AuthInterceptor.ATTR_USUARIO);
        if (u == null || u.rol() != RolUsuario.ADMIN) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Accion exclusiva del Administrador TEQMED.");
        }
    }
}
