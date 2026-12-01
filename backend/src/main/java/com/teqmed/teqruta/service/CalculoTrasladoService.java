package com.teqmed.teqruta.service;

import com.teqmed.teqruta.model.EstadoAuditoria;
import com.teqmed.teqruta.model.TrasladoEntity;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class CalculoTrasladoService {

    public static final int MAX_KM_POR_TRASLADO = 2000;
    public static final int MAX_PEAJES_CLP = 150000;
    public static final double UMBRAL_DESVIACION = 15.0;

    public void aplicarCierreYCalculo(
            TrasladoEntity traslado,
            int odometroFinal,
            int peajesClp,
            String gpsFin,
            String fotoUri,
            String justificacion,
            String fechaHoraFin
    ) {
        if (odometroFinal <= traslado.getOdometroInicial()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "El odometro final (" + odometroFinal + " km) debe ser mayor al inicial (" + traslado.getOdometroInicial() + " km)."
            );
        }

        int kmRecorridos = odometroFinal - traslado.getOdometroInicial();
        if (kmRecorridos > MAX_KM_POR_TRASLADO) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Distancia irreal (" + kmRecorridos + " km en un solo viaje). Verifique que no haya escrito un digito de mas."
            );
        }

        if (peajesClp < 0 || peajesClp > MAX_PEAJES_CLP) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "El monto de peajes debe estar entre $0 y $" + MAX_PEAJES_CLP + " CLP."
            );
        }

        double distOficial = traslado.getDistanciaOficialKm();
        double desvRaw = distOficial > 0 ? ((kmRecorridos - distOficial) / distOficial) * 100.0 : 0.0;
        double desvRedondeada = Math.round(desvRaw * 10.0) / 10.0;
        boolean superaUmbral = desvRaw > UMBRAL_DESVIACION;

        String justificacionLimpia = justificacion != null ? justificacion.trim() : "";
        if (superaUmbral && justificacionLimpia.length() < 8) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Desviacion detectada (+" + desvRedondeada + "%). Debe ingresar una justificacion de al menos 8 caracteres."
            );
        }

        String fotoFinal = (fotoUri != null && !fotoUri.isBlank()) ? fotoUri.trim() : traslado.getFotoUri();
        if (fotoFinal == null || fotoFinal.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Debe adjuntar fotografia de respaldo del odometro o peaje."
            );
        }

        double litros = kmRecorridos / traslado.getRendimientoAplicado();
        int costoCombustible = (int) Math.round(litros * traslado.getTarifaCombustibleAplicada());
        int costoDesgaste = "Particular".equalsIgnoreCase(traslado.getVehiculoTipo())
                ? kmRecorridos * traslado.getReembolsoKmAplicado()
                : 0;
        int costoTotal = costoCombustible + costoDesgaste + peajesClp;

        traslado.setFechaHoraFin(fechaHoraFin);
        traslado.setOdometroFinal(odometroFinal);
        traslado.setPeajesClp(peajesClp);
        traslado.setGpsFin(gpsFin != null && !gpsFin.isBlank() ? gpsFin : traslado.getGpsInicio());
        traslado.setFotoUri(fotoFinal);
        traslado.setKmDeclarados(kmRecorridos);
        traslado.setPorcentajeDesviacion(desvRedondeada);
        traslado.setTieneDesviacion(superaUmbral);
        traslado.setJustificacionTecnico(!justificacionLimpia.isEmpty() ? justificacionLimpia : "Recorrido dentro del rango oficial.");
        traslado.setCostoCombustibleClp(costoCombustible);
        traslado.setCostoDesgasteParticularClp(costoDesgaste);
        traslado.setCostoTotalClp(costoTotal);
        traslado.setEstadoAuditoria(superaUmbral ? EstadoAuditoria.CON_DESVIACION : EstadoAuditoria.VALIDADO);
        traslado.setSincronizado(true);
    }
}
