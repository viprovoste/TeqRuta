package com.teqmed.teqruta.service;

import com.teqmed.teqruta.dto.OperacionDtos.AuditarTrasladoRequest;
import com.teqmed.teqruta.dto.OperacionDtos.FinalizarViajeRequest;
import com.teqmed.teqruta.dto.OperacionDtos.IniciarViajeRequest;
import com.teqmed.teqruta.dto.OperacionDtos.ResumenFinanzasResponse;
import com.teqmed.teqruta.model.DestinoEntity;
import com.teqmed.teqruta.model.EstadoAuditoria;
import com.teqmed.teqruta.model.ParametrosTarifaEntity;
import com.teqmed.teqruta.model.RolUsuario;
import com.teqmed.teqruta.model.TrasladoEntity;
import com.teqmed.teqruta.model.VehiculoEntity;
import com.teqmed.teqruta.repository.DestinoRepository;
import com.teqmed.teqruta.repository.TrasladoRepository;
import com.teqmed.teqruta.repository.VehiculoRepository;
import com.teqmed.teqruta.security.UsuarioAutenticado;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

@Service
public class GestionTrasladosService {

    private final TrasladoRepository trasladoRepo;
    private final DestinoRepository destinoRepo;
    private final VehiculoRepository flotaRepo;
    private final CatalogoTeqMedService catalogoService;
    private final CalculoTrasladoService calculoService;

    public GestionTrasladosService(
            TrasladoRepository trasladoRepo,
            DestinoRepository destinoRepo,
            VehiculoRepository flotaRepo,
            CatalogoTeqMedService catalogoService,
            CalculoTrasladoService calculoService
    ) {
        this.trasladoRepo = trasladoRepo;
        this.destinoRepo = destinoRepo;
        this.flotaRepo = flotaRepo;
        this.catalogoService = catalogoService;
        this.calculoService = calculoService;
    }

    public List<TrasladoEntity> listarPorRol(UsuarioAutenticado sesion) {
        if (sesion.rol() == RolUsuario.TECNICO) {
            return trasladoRepo.findByTecnicoCorreoIgnoreCaseOrderByIdDesc(sesion.correo());
        }
        return trasladoRepo.findAllByOrderByIdDesc();
    }

    public TrasladoEntity abrirTrasladoTerreno(UsuarioAutenticado sesion, IniciarViajeRequest req) {
        if (sesion.rol() != RolUsuario.TECNICO) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Solo los tecnicos de terreno pueden iniciar traslados operativos.");
        }

        if (trasladoRepo.findFirstByTecnicoCorreoIgnoreCaseAndEstadoAuditoria(sesion.correo(), EstadoAuditoria.EN_RUTA).isPresent()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Ya mantiene un viaje en curso. Debe cerrarlo antes de abrir otro.");
        }

        DestinoEntity destino = destinoRepo.findById(req.destinoId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Seleccione una clinica valida del catastro."));

        VehiculoEntity vehiculo = flotaRepo.findByPatenteIgnoreCase(req.vehiculoPatente())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Seleccione un vehiculo registrado en la flota."));

        if (trasladoRepo.existsByVehiculoPatenteIgnoreCaseAndEstadoAuditoria(vehiculo.getPatente(), EstadoAuditoria.EN_RUTA)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "El vehiculo " + vehiculo.getPatente() + " se encuentra actualmente en ruta con otro tecnico.");
        }

        int ultimoOdoVehiculo = obtenerMaximoOdometroVehiculo(vehiculo.getPatente());
        if (req.odometroInicial() <= 0 || req.odometroInicial() > 1500000) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Ingrese un odometro inicial valido entre 1 y 1.500.000 km.");
        }
        if (req.odometroInicial() < ultimoOdoVehiculo) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "El odometro inicial (" + req.odometroInicial() + " km) no puede ser menor al ultimo registrado en el vehiculo " + vehiculo.getPatente() + " (" + ultimoOdoVehiculo + " km)."
            );
        }

        ParametrosTarifaEntity tarifa = catalogoService.obtenerTarifaVigente();
        String idViaje = (req.id() != null && !req.id().isBlank())
                ? req.id().trim()
                : "TR-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase(Locale.ROOT);

        TrasladoEntity nuevo = new TrasladoEntity();
        nuevo.setId(idViaje);
        nuevo.setTecnicoNombre(sesion.nombre());
        nuevo.setTecnicoCorreo(sesion.correo());
        nuevo.setDestinoId(destino.getId());
        nuevo.setDestinoNombre(destino.getNombre());
        nuevo.setDestinoCiudad(destino.getCiudad());
        nuevo.setDistanciaOficialKm(destino.getDistanciaOficialKm());
        nuevo.setVehiculoPatente(vehiculo.getPatente());
        nuevo.setVehiculoMarca(vehiculo.getMarcaModelo());
        nuevo.setVehiculoTipo(vehiculo.getTipo());
        nuevo.setRendimientoAplicado(vehiculo.getRendimientoKmL());
        nuevo.setTarifaCombustibleAplicada(tarifa.getPrecioCombustibleLitro());
        nuevo.setReembolsoKmAplicado("Particular".equalsIgnoreCase(vehiculo.getTipo()) ? tarifa.getReembolsoParticularKm() : 0);
        nuevo.setFechaHoraInicio(req.fechaHoraInicio() != null && !req.fechaHoraInicio().isBlank() ? req.fechaHoraInicio() : ahoraFormateado());
        nuevo.setOdometroInicial(req.odometroInicial());
        nuevo.setGpsInicio(req.gpsInicio() != null && !req.gpsInicio().isBlank() ? req.gpsInicio() : "Sede Concepcion");
        nuevo.setFotoUri(req.fotoUri() != null ? req.fotoUri() : "");
        nuevo.setEstadoAuditoria(EstadoAuditoria.EN_RUTA);
        nuevo.setSincronizado(true);

        return trasladoRepo.save(nuevo);
    }

    public TrasladoEntity cerrarTrasladoTerreno(UsuarioAutenticado sesion, String idTraslado, FinalizarViajeRequest req) {
        if (sesion.rol() != RolUsuario.TECNICO) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Solo el tecnico asignado puede finalizar el traslado.");
        }

        TrasladoEntity enCurso = trasladoRepo.findById(idTraslado)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "No se encontro el traslado indicado."));

        if (!enCurso.getTecnicoCorreo().equalsIgnoreCase(sesion.correo())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "No esta autorizado para modificar el traslado de otro tecnico.");
        }
        if (enCurso.getEstadoAuditoria() != EstadoAuditoria.EN_RUTA) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Este traslado ya fue cerrado anteriormente.");
        }

        String horaFin = (req.fechaHoraFin() != null && !req.fechaHoraFin().isBlank()) ? req.fechaHoraFin() : ahoraFormateado();
        calculoService.aplicarCierreYCalculo(
                enCurso,
                req.odometroFinal(),
                req.peajesClp(),
                req.gpsFin(),
                req.fotoUri(),
                req.justificacionTecnico(),
                horaFin
        );
        return trasladoRepo.save(enCurso);
    }

    public TrasladoEntity registrarAuditoriaJefe(UsuarioAutenticado sesion, String idTraslado, AuditarTrasladoRequest req) {
        if (sesion.rol() != RolUsuario.JEFE_SERVICIO) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Solo el Jefe de Servicio Tecnico esta autorizado para aprobar o rechazar traslados.");
        }

        TrasladoEntity viaje = trasladoRepo.findById(idTraslado)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Traslado no encontrado."));

        if (viaje.getEstadoAuditoria() == EstadoAuditoria.EN_RUTA) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "No se puede auditar un viaje que aun sigue en ruta.");
        }

        String comentario = req.comentarioAuditoria() != null ? req.comentarioAuditoria().trim() : "";
        if (comentario.length() < 5) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Ingrese un comentario de auditoria de al menos 5 caracteres.");
        }

        viaje.setEstadoAuditoria(req.aprobar() ? EstadoAuditoria.APROBADO : EstadoAuditoria.RECHAZADO);
        viaje.setComentarioAuditoria(comentario);
        viaje.setAuditadoPor(sesion.nombre());
        viaje.setSincronizado(true);
        return trasladoRepo.save(viaje);
    }

    public List<TrasladoEntity> sincronizarLoteOffline(UsuarioAutenticado sesion, List<TrasladoEntity> recibidos) {
        if (recibidos != null) {
            for (TrasladoEntity item : recibidos) {
                if (item.getId() == null || item.getId().isBlank()) continue;

                // Un tecnico solo puede sincronizar sus propios viajes registrados offline
                if (sesion.rol() == RolUsuario.TECNICO && !sesion.correo().equalsIgnoreCase(item.getTecnicoCorreo())) {
                    continue;
                }

                TrasladoEntity existente = trasladoRepo.findById(item.getId()).orElse(null);
                if (existente == null) {
                    item.setSincronizado(true);
                    trasladoRepo.save(item);
                } else if (existente.getEstadoAuditoria() == EstadoAuditoria.EN_RUTA
                        && item.getEstadoAuditoria() != EstadoAuditoria.EN_RUTA) {
                    // El tecnico cerro el viaje estando sin senal: recalculamos de forma auditable en servidor
                    calculoService.aplicarCierreYCalculo(
                            existente,
                            item.getOdometroFinal(),
                            item.getPeajesClp(),
                            item.getGpsFin(),
                            item.getFotoUri(),
                            item.getJustificacionTecnico(),
                            item.getFechaHoraFin().isBlank() ? ahoraFormateado() : item.getFechaHoraFin()
                    );
                    trasladoRepo.save(existente);
                }
            }
        }
        return listarPorRol(sesion);
    }

    public ResumenFinanzasResponse construirResumenRentabilidad(UsuarioAutenticado sesion) {
        if (!sesion.tieneAlgunRol(RolUsuario.FINANZAS, RolUsuario.JEFE_SERVICIO, RolUsuario.ADMIN)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Perfil sin acceso a indicadores financieros de contratos.");
        }

        List<TrasladoEntity> todos = trasladoRepo.findAllByOrderByIdDesc();
        int cerrados = 0;
        int enRuta = 0;
        int desviaciones = 0;
        int gastoVigente = 0;
        int gastoRechazado = 0;

        Map<String, Integer> porCliente = new LinkedHashMap<>();
        Map<String, Integer> porTecnico = new LinkedHashMap<>();
        Map<String, Integer> porVehiculo = new LinkedHashMap<>();

        for (TrasladoEntity t : todos) {
            if (t.getEstadoAuditoria() == EstadoAuditoria.EN_RUTA) {
                enRuta++;
                continue;
            }
            cerrados++;
            if (t.isTieneDesviacion()) {
                desviaciones++;
            }
            if (t.getEstadoAuditoria() == EstadoAuditoria.RECHAZADO) {
                gastoRechazado += t.getCostoTotalClp();
            } else {
                gastoVigente += t.getCostoTotalClp();
                porCliente.merge(t.getDestinoNombre(), t.getCostoTotalClp(), Integer::sum);
                porTecnico.merge(t.getTecnicoNombre(), t.getCostoTotalClp(), Integer::sum);
                porVehiculo.merge(t.getVehiculoPatente() + " (" + t.getVehiculoTipo() + ")", t.getCostoTotalClp(), Integer::sum);
            }
        }

        return new ResumenFinanzasResponse(
                cerrados,
                enRuta,
                desviaciones,
                gastoVigente,
                gastoRechazado,
                porCliente,
                porTecnico,
                porVehiculo
        );
    }

    private int obtenerMaximoOdometroVehiculo(String patente) {
        return trasladoRepo.findByVehiculoPatenteIgnoreCase(patente).stream()
                .mapToInt(t -> Math.max(t.getOdometroInicial(), t.getOdometroFinal()))
                .max()
                .orElse(0);
    }

    private String ahoraFormateado() {
        return LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm"));
    }
}
