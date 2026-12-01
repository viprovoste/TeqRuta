package com.teqmed.teqruta.controller;

import com.teqmed.teqruta.dto.OperacionDtos.AuditarTrasladoRequest;
import com.teqmed.teqruta.dto.OperacionDtos.FinalizarViajeRequest;
import com.teqmed.teqruta.dto.OperacionDtos.IniciarViajeRequest;
import com.teqmed.teqruta.dto.OperacionDtos.ResumenFinanzasResponse;
import com.teqmed.teqruta.model.TrasladoEntity;
import com.teqmed.teqruta.security.AuthInterceptor;
import com.teqmed.teqruta.security.UsuarioAutenticado;
import com.teqmed.teqruta.service.GestionTrasladosService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
@RequestMapping("/api")
public class TrasladosController {

    private final GestionTrasladosService servicio;

    public TrasladosController(GestionTrasladosService servicio) {
        this.servicio = servicio;
    }

    @GetMapping("/traslados")
    public List<TrasladoEntity> listarTraslados(HttpServletRequest req) {
        return servicio.listarPorRol(sesion(req));
    }

    @PostMapping("/traslados/iniciar")
    public TrasladoEntity iniciarTraslado(HttpServletRequest req, @RequestBody IniciarViajeRequest body) {
        return servicio.abrirTrasladoTerreno(sesion(req), body);
    }

    @PutMapping("/traslados/{id}/finalizar")
    public TrasladoEntity finalizarTraslado(HttpServletRequest req, @PathVariable String id, @RequestBody FinalizarViajeRequest body) {
        return servicio.cerrarTrasladoTerreno(sesion(req), id, body);
    }

    @PutMapping("/traslados/{id}/auditar")
    public TrasladoEntity auditarTraslado(HttpServletRequest req, @PathVariable String id, @RequestBody AuditarTrasladoRequest body) {
        return servicio.registrarAuditoriaJefe(sesion(req), id, body);
    }

    @PostMapping("/traslados/sincronizar")
    public List<TrasladoEntity> sincronizarOffline(HttpServletRequest req, @RequestBody List<TrasladoEntity> lote) {
        return servicio.sincronizarLoteOffline(sesion(req), lote);
    }

    @GetMapping("/reportes/resumen")
    public ResumenFinanzasResponse resumenFinanzas(HttpServletRequest req) {
        return servicio.construirResumenRentabilidad(sesion(req));
    }

    private UsuarioAutenticado sesion(HttpServletRequest req) {
        UsuarioAutenticado u = (UsuarioAutenticado) req.getAttribute(AuthInterceptor.ATTR_USUARIO);
        if (u == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Sesion requerida.");
        }
        return u;
    }
}
