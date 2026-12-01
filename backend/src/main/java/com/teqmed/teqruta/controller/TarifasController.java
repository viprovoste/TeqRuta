package com.teqmed.teqruta.controller;

import com.teqmed.teqruta.dto.OperacionDtos.TarifaRequest;
import com.teqmed.teqruta.model.ParametrosTarifaEntity;
import com.teqmed.teqruta.model.RolUsuario;
import com.teqmed.teqruta.security.AuthInterceptor;
import com.teqmed.teqruta.security.UsuarioAutenticado;
import com.teqmed.teqruta.service.CatalogoTeqMedService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/tarifas")
public class TarifasController {

    private final CatalogoTeqMedService catalogo;

    public TarifasController(CatalogoTeqMedService catalogo) {
        this.catalogo = catalogo;
    }

    @GetMapping
    public ParametrosTarifaEntity consultarTarifaVigente() {
        return catalogo.obtenerTarifaVigente();
    }

    @PutMapping
    public ParametrosTarifaEntity actualizarTarifas(HttpServletRequest req, @RequestBody TarifaRequest body) {
        UsuarioAutenticado u = (UsuarioAutenticado) req.getAttribute(AuthInterceptor.ATTR_USUARIO);
        if (u == null || u.rol() != RolUsuario.ADMIN) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Solo el Administrador puede cambiar la tarifa de combustible.");
        }
        return catalogo.actualizarTarifaVigente(body, u.nombre());
    }
}
