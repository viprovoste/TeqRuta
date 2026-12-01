package com.teqmed.teqruta.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "parametros_tarifa")
public class ParametrosTarifaEntity {

    @Id
    private Long id = 1L;

    @Column(nullable = false)
    private int precioCombustibleLitro;

    @Column(nullable = false)
    private int reembolsoParticularKm;

    @Column(nullable = false, length = 100)
    private String ultimaActualizacion;

    public ParametrosTarifaEntity() {
    }

    public ParametrosTarifaEntity(Long id, int precioCombustibleLitro, int reembolsoParticularKm, String ultimaActualizacion) {
        this.id = id;
        this.precioCombustibleLitro = precioCombustibleLitro;
        this.reembolsoParticularKm = reembolsoParticularKm;
        this.ultimaActualizacion = ultimaActualizacion;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public int getPrecioCombustibleLitro() {
        return precioCombustibleLitro;
    }

    public void setPrecioCombustibleLitro(int precioCombustibleLitro) {
        this.precioCombustibleLitro = precioCombustibleLitro;
    }

    public int getReembolsoParticularKm() {
        return reembolsoParticularKm;
    }

    public void setReembolsoParticularKm(int reembolsoParticularKm) {
        this.reembolsoParticularKm = reembolsoParticularKm;
    }

    public String getUltimaActualizacion() {
        return ultimaActualizacion;
    }

    public void setUltimaActualizacion(String ultimaActualizacion) {
        this.ultimaActualizacion = ultimaActualizacion;
    }
}
