package com.teqmed.teqruta.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "vehiculos")
public class VehiculoEntity {

    @Id
    @Column(length = 36)
    private String id;

    @Column(nullable = false, unique = true, length = 20)
    private String patente;

    @Column(nullable = false, length = 120)
    private String marcaModelo;

    @Column(nullable = false, length = 30)
    private String tipo; // "Empresa" o "Particular"

    @Column(nullable = false)
    private double rendimientoKmL;

    @Column(nullable = false, length = 120)
    private String trabajadorAsignado;

    public VehiculoEntity() {
    }

    public VehiculoEntity(String id, String patente, String marcaModelo, String tipo, double rendimientoKmL, String trabajadorAsignado) {
        this.id = id;
        this.patente = patente;
        this.marcaModelo = marcaModelo;
        this.tipo = tipo;
        this.rendimientoKmL = rendimientoKmL;
        this.trabajadorAsignado = trabajadorAsignado;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getPatente() {
        return patente;
    }

    public void setPatente(String patente) {
        this.patente = patente;
    }

    public String getMarcaModelo() {
        return marcaModelo;
    }

    public void setMarcaModelo(String marcaModelo) {
        this.marcaModelo = marcaModelo;
    }

    public String getTipo() {
        return tipo;
    }

    public void setTipo(String tipo) {
        this.tipo = tipo;
    }

    public double getRendimientoKmL() {
        return rendimientoKmL;
    }

    public void setRendimientoKmL(double rendimientoKmL) {
        this.rendimientoKmL = rendimientoKmL;
    }

    public String getTrabajadorAsignado() {
        return trabajadorAsignado;
    }

    public void setTrabajadorAsignado(String trabajadorAsignado) {
        this.trabajadorAsignado = trabajadorAsignado;
    }
}
