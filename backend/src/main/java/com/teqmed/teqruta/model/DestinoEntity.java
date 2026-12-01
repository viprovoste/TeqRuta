package com.teqmed.teqruta.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "destinos")
public class DestinoEntity {

    @Id
    @Column(length = 36)
    private String id;

    @Column(nullable = false, length = 150)
    private String nombre;

    @Column(nullable = false, length = 80)
    private String ciudad;

    @Column(nullable = false, length = 180)
    private String direccion;

    @Column(nullable = false)
    private double distanciaOficialKm;

    @Column(nullable = false)
    private int peajeBaseClp;

    @Column(nullable = false)
    private double latitudRef;

    @Column(nullable = false)
    private double longitudRef;

    public DestinoEntity() {
    }

    public DestinoEntity(String id, String nombre, String ciudad, String direccion, double distanciaOficialKm, int peajeBaseClp, double latitudRef, double longitudRef) {
        this.id = id;
        this.nombre = nombre;
        this.ciudad = ciudad;
        this.direccion = direccion;
        this.distanciaOficialKm = distanciaOficialKm;
        this.peajeBaseClp = peajeBaseClp;
        this.latitudRef = latitudRef;
        this.longitudRef = longitudRef;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public String getCiudad() {
        return ciudad;
    }

    public void setCiudad(String ciudad) {
        this.ciudad = ciudad;
    }

    public String getDireccion() {
        return direccion;
    }

    public void setDireccion(String direccion) {
        this.direccion = direccion;
    }

    public double getDistanciaOficialKm() {
        return distanciaOficialKm;
    }

    public void setDistanciaOficialKm(double distanciaOficialKm) {
        this.distanciaOficialKm = distanciaOficialKm;
    }

    public int getPeajeBaseClp() {
        return peajeBaseClp;
    }

    public void setPeajeBaseClp(int peajeBaseClp) {
        this.peajeBaseClp = peajeBaseClp;
    }

    public double getLatitudRef() {
        return latitudRef;
    }

    public void setLatitudRef(double latitudRef) {
        this.latitudRef = latitudRef;
    }

    public double getLongitudRef() {
        return longitudRef;
    }

    public void setLongitudRef(double longitudRef) {
        this.longitudRef = longitudRef;
    }
}
