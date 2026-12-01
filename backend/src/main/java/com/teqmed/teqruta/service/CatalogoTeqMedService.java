package com.teqmed.teqruta.service;

import com.teqmed.teqruta.dto.OperacionDtos.DestinoRequest;
import com.teqmed.teqruta.dto.OperacionDtos.TarifaRequest;
import com.teqmed.teqruta.dto.OperacionDtos.VehiculoRequest;
import com.teqmed.teqruta.model.DestinoEntity;
import com.teqmed.teqruta.model.EstadoAuditoria;
import com.teqmed.teqruta.model.ParametrosTarifaEntity;
import com.teqmed.teqruta.model.VehiculoEntity;
import com.teqmed.teqruta.repository.DestinoRepository;
import com.teqmed.teqruta.repository.ParametrosTarifaRepository;
import com.teqmed.teqruta.repository.TrasladoRepository;
import com.teqmed.teqruta.repository.VehiculoRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Service
public class CatalogoTeqMedService {

    private final VehiculoRepository flotaRepo;
    private final DestinoRepository destinoRepo;
    private final ParametrosTarifaRepository tarifaRepo;
    private final TrasladoRepository trasladoRepo;

    public CatalogoTeqMedService(
            VehiculoRepository flotaRepo,
            DestinoRepository destinoRepo,
            ParametrosTarifaRepository tarifaRepo,
            TrasladoRepository trasladoRepo
    ) {
        this.flotaRepo = flotaRepo;
        this.destinoRepo = destinoRepo;
        this.tarifaRepo = tarifaRepo;
        this.trasladoRepo = trasladoRepo;
    }

    public List<VehiculoEntity> obtenerFlota() {
        return flotaRepo.findAll();
    }

    public VehiculoEntity registrarVehiculo(VehiculoRequest req) {
        String patente = normalizarPatenteChilena(req.patente());
        if (flotaRepo.existsByPatenteIgnoreCase(patente)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "La patente " + patente + " ya figura en la flota TEQMED.");
        }
        validarCamposVehiculo(req);
        String id = "V-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase(Locale.ROOT);
        String modalidad = "Particular".equalsIgnoreCase(req.tipo()) ? "Particular" : "Empresa";
        return flotaRepo.save(new VehiculoEntity(id, patente, req.marcaModelo().trim(), modalidad, req.rendimientoKmL(), req.trabajadorAsignado().trim()));
    }

    public VehiculoEntity editarVehiculo(String id, VehiculoRequest req) {
        VehiculoEntity actual = flotaRepo.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Vehiculo no registrado."));
        String patente = normalizarPatenteChilena(req.patente());
        flotaRepo.findByPatenteIgnoreCase(patente).ifPresent(otro -> {
            if (!otro.getId().equals(id)) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Otra unidad ya ocupa la patente " + patente);
            }
        });
        validarCamposVehiculo(req);
        actual.setPatente(patente);
        actual.setMarcaModelo(req.marcaModelo().trim());
        actual.setTipo("Particular".equalsIgnoreCase(req.tipo()) ? "Particular" : "Empresa");
        actual.setRendimientoKmL(req.rendimientoKmL());
        actual.setTrabajadorAsignado(req.trabajadorAsignado().trim());
        return flotaRepo.save(actual);
    }

    public void darBajaVehiculo(String id) {
        VehiculoEntity actual = flotaRepo.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Vehiculo no registrado."));
        if (trasladoRepo.existsByVehiculoPatenteIgnoreCaseAndEstadoAuditoria(actual.getPatente(), EstadoAuditoria.EN_RUTA)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "No se puede dar de baja un vehiculo que esta actualmente en ruta.");
        }
        flotaRepo.delete(actual);
    }

    public List<DestinoEntity> obtenerCatastroClinicas() {
        return destinoRepo.findAll();
    }

    public DestinoEntity registrarClinica(DestinoRequest req) {
        validarCamposClinica(req);
        if (destinoRepo.existsByNombreIgnoreCaseAndCiudadIgnoreCase(req.nombre().trim(), req.ciudad().trim())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Ese centro clinico ya existe en el catastro de " + req.ciudad().trim());
        }
        String id = "D-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase(Locale.ROOT);
        double lat = req.latitudRef() != null ? req.latitudRef() : -36.8269;
        double lon = req.longitudRef() != null ? req.longitudRef() : -73.0497;
        return destinoRepo.save(new DestinoEntity(id, req.nombre().trim(), req.ciudad().trim(), req.direccion().trim(), req.distanciaOficialKm(), req.peajeBaseClp(), lat, lon));
    }

    public DestinoEntity editarClinica(String id, DestinoRequest req) {
        DestinoEntity actual = destinoRepo.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Clinica no encontrada."));
        validarCamposClinica(req);
        actual.setNombre(req.nombre().trim());
        actual.setCiudad(req.ciudad().trim());
        actual.setDireccion(req.direccion().trim());
        actual.setDistanciaOficialKm(req.distanciaOficialKm());
        actual.setPeajeBaseClp(req.peajeBaseClp());
        if (req.latitudRef() != null) actual.setLatitudRef(req.latitudRef());
        if (req.longitudRef() != null) actual.setLongitudRef(req.longitudRef());
        return destinoRepo.save(actual);
    }

    public void eliminarClinica(String id) {
        if (!destinoRepo.existsById(id)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Clinica no encontrada.");
        }
        if (trasladoRepo.existsByDestinoIdAndEstadoAuditoria(id, EstadoAuditoria.EN_RUTA)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Hay un traslado en curso hacia esta clinica; cierrelo antes de eliminarla.");
        }
        destinoRepo.deleteById(id);
    }

    public ParametrosTarifaEntity obtenerTarifaVigente() {
        return tarifaRepo.findById(1L)
                .orElseGet(() -> tarifaRepo.save(new ParametrosTarifaEntity(1L, 1320, 150, "Tarifa Base CNE Biobio")));
    }

    public ParametrosTarifaEntity actualizarTarifaVigente(TarifaRequest req, String autorNombre) {
        if (req.precioCombustibleLitro() < 500 || req.precioCombustibleLitro() > 3500) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El valor por litro debe ubicarse entre $500 y $3.500 CLP.");
        }
        if (req.reembolsoParticularKm() < 50 || req.reembolsoParticularKm() > 1000) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El reembolso particular por km debe ubicarse entre $50 y $1.000 CLP.");
        }
        String estampa = LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm")) + " por " + autorNombre;
        return tarifaRepo.save(new ParametrosTarifaEntity(1L, req.precioCombustibleLitro(), req.reembolsoParticularKm(), estampa));
    }

    private String normalizarPatenteChilena(String valor) {
        String limpio = (valor == null ? "" : valor).toUpperCase(Locale.ROOT).replaceAll("[^A-Z0-9]", "");
        if (limpio.length() != 6) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Patente invalida. Ingrese 6 caracteres alfanumericos (ejemplo KXYZ-89).");
        }
        return limpio.substring(0, 4) + "-" + limpio.substring(4);
    }

    private void validarCamposVehiculo(VehiculoRequest req) {
        if (req.marcaModelo() == null || req.marcaModelo().trim().length() < 3) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Indique marca y modelo del vehiculo.");
        }
        if (req.rendimientoKmL() < 1.0 || req.rendimientoKmL() > 40.0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Rendimiento en km/L fuera de rango (1 a 40).");
        }
        if (req.trabajadorAsignado() == null || req.trabajadorAsignado().trim().length() < 3) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Indique el tecnico responsable del vehiculo.");
        }
    }

    private void validarCamposClinica(DestinoRequest req) {
        if (req.nombre() == null || req.nombre().trim().length() < 3) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Nombre de clinica u hospital obligatorio.");
        }
        if (req.ciudad() == null || req.ciudad().trim().length() < 3) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Ciudad del destino obligatoria.");
        }
        if (req.direccion() == null || req.direccion().trim().length() < 4) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Direccion del recinto obligatoria.");
        }
        if (req.distanciaOficialKm() <= 0.0 || req.distanciaOficialKm() > 1500.0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Distancia oficial debe estar entre 0.5 y 1.500 km.");
        }
        if (req.peajeBaseClp() < 0 || req.peajeBaseClp() > 150000) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Peaje referencial fuera de rango permitido.");
        }
    }
}
