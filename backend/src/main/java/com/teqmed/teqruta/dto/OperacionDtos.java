package com.teqmed.teqruta.dto;

import java.util.Map;

public class OperacionDtos {

    public record IniciarViajeRequest(
            String id,
            String destinoId,
            String vehiculoPatente,
            int odometroInicial,
            String gpsInicio,
            String fotoUri,
            String fechaHoraInicio
    ) {}

    public record FinalizarViajeRequest(
            int odometroFinal,
            int peajesClp,
            String gpsFin,
            String fotoUri,
            String justificacionTecnico,
            String fechaHoraFin
    ) {}

    public record AuditarTrasladoRequest(
            boolean aprobar,
            String comentarioAuditoria
    ) {}

    public record VehiculoRequest(
            String patente,
            String marcaModelo,
            String tipo,
            double rendimientoKmL,
            String trabajadorAsignado
    ) {}

    public record DestinoRequest(
            String nombre,
            String ciudad,
            String direccion,
            double distanciaOficialKm,
            int peajeBaseClp,
            Double latitudRef,
            Double longitudRef
    ) {}

    public record TarifaRequest(
            int precioCombustibleLitro,
            int reembolsoParticularKm
    ) {}

    public record ResumenFinanzasResponse(
            int totalTrasladosCerrados,
            int totalEnRuta,
            int totalDesviaciones,
            int gastoVigenteClp,
            int gastoRechazadoClp,
            Map<String, Integer> gastoPorCliente,
            Map<String, Integer> gastoPorTecnico,
            Map<String, Integer> gastoPorVehiculo
    ) {}
}
