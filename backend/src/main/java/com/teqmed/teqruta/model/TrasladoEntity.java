package com.teqmed.teqruta.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "traslados")
public class TrasladoEntity {

    @Id
    @Column(length = 36)
    private String id;

    @Column(nullable = false, length = 120)
    private String tecnicoNombre;

    @Column(nullable = false, length = 120)
    private String tecnicoCorreo;

    @Column(nullable = false, length = 36)
    private String destinoId;

    @Column(nullable = false, length = 150)
    private String destinoNombre;

    @Column(nullable = false, length = 80)
    private String destinoCiudad;

    @Column(nullable = false)
    private double distanciaOficialKm;

    @Column(nullable = false, length = 20)
    private String vehiculoPatente;

    @Column(nullable = false, length = 120)
    private String vehiculoMarca;

    @Column(nullable = false, length = 30)
    private String vehiculoTipo;

    @Column(nullable = false)
    private double rendimientoAplicado;

    @Column(nullable = false)
    private int tarifaCombustibleAplicada;

    @Column(nullable = false)
    private int reembolsoKmAplicado;

    @Column(nullable = false, length = 40)
    private String fechaHoraInicio;

    @Column(nullable = false, length = 40)
    private String fechaHoraFin = "";

    @Column(nullable = false)
    private int odometroInicial;

    @Column(nullable = false)
    private int odometroFinal = 0;

    @Column(nullable = false)
    private int peajesClp = 0;

    @Column(nullable = false, length = 180)
    private String gpsInicio;

    @Column(nullable = false, length = 180)
    private String gpsFin = "";

    @Column(nullable = false, length = 4000)
    private String fotoUri = "";

    @Column(nullable = false)
    private int kmDeclarados = 0;

    @Column(nullable = false)
    private double porcentajeDesviacion = 0.0;

    @Column(nullable = false)
    private boolean tieneDesviacion = false;

    @Column(nullable = false, length = 1000)
    private String justificacionTecnico = "";

    @Column(nullable = false)
    private int costoCombustibleClp = 0;

    @Column(nullable = false)
    private int costoDesgasteParticularClp = 0;

    @Column(nullable = false)
    private int costoTotalClp = 0;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private EstadoAuditoria estadoAuditoria = EstadoAuditoria.EN_RUTA;

    @Column(nullable = false, length = 1000)
    private String comentarioAuditoria = "";

    @Column(nullable = false, length = 120)
    private String auditadoPor = "";

    @Column(nullable = false)
    private boolean sincronizado = true;

    public TrasladoEntity() {
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getTecnicoNombre() {
        return tecnicoNombre;
    }

    public void setTecnicoNombre(String tecnicoNombre) {
        this.tecnicoNombre = tecnicoNombre;
    }

    public String getTecnicoCorreo() {
        return tecnicoCorreo;
    }

    public void setTecnicoCorreo(String tecnicoCorreo) {
        this.tecnicoCorreo = tecnicoCorreo;
    }

    public String getDestinoId() {
        return destinoId;
    }

    public void setDestinoId(String destinoId) {
        this.destinoId = destinoId;
    }

    public String getDestinoNombre() {
        return destinoNombre;
    }

    public void setDestinoNombre(String destinoNombre) {
        this.destinoNombre = destinoNombre;
    }

    public String getDestinoCiudad() {
        return destinoCiudad;
    }

    public void setDestinoCiudad(String destinoCiudad) {
        this.destinoCiudad = destinoCiudad;
    }

    public double getDistanciaOficialKm() {
        return distanciaOficialKm;
    }

    public void setDistanciaOficialKm(double distanciaOficialKm) {
        this.distanciaOficialKm = distanciaOficialKm;
    }

    public String getVehiculoPatente() {
        return vehiculoPatente;
    }

    public void setVehiculoPatente(String vehiculoPatente) {
        this.vehiculoPatente = vehiculoPatente;
    }

    public String getVehiculoMarca() {
        return vehiculoMarca;
    }

    public void setVehiculoMarca(String vehiculoMarca) {
        this.vehiculoMarca = vehiculoMarca;
    }

    public String getVehiculoTipo() {
        return vehiculoTipo;
    }

    public void setVehiculoTipo(String vehiculoTipo) {
        this.vehiculoTipo = vehiculoTipo;
    }

    public double getRendimientoAplicado() {
        return rendimientoAplicado;
    }

    public void setRendimientoAplicado(double rendimientoAplicado) {
        this.rendimientoAplicado = rendimientoAplicado;
    }

    public int getTarifaCombustibleAplicada() {
        return tarifaCombustibleAplicada;
    }

    public void setTarifaCombustibleAplicada(int tarifaCombustibleAplicada) {
        this.tarifaCombustibleAplicada = tarifaCombustibleAplicada;
    }

    public int getReembolsoKmAplicado() {
        return reembolsoKmAplicado;
    }

    public void setReembolsoKmAplicado(int reembolsoKmAplicado) {
        this.reembolsoKmAplicado = reembolsoKmAplicado;
    }

    public String getFechaHoraInicio() {
        return fechaHoraInicio;
    }

    public void setFechaHoraInicio(String fechaHoraInicio) {
        this.fechaHoraInicio = fechaHoraInicio;
    }

    public String getFechaHoraFin() {
        return fechaHoraFin;
    }

    public void setFechaHoraFin(String fechaHoraFin) {
        this.fechaHoraFin = fechaHoraFin;
    }

    public int getOdometroInicial() {
        return odometroInicial;
    }

    public void setOdometroInicial(int odometroInicial) {
        this.odometroInicial = odometroInicial;
    }

    public int getOdometroFinal() {
        return odometroFinal;
    }

    public void setOdometroFinal(int odometroFinal) {
        this.odometroFinal = odometroFinal;
    }

    public int getPeajesClp() {
        return peajesClp;
    }

    public void setPeajesClp(int peajesClp) {
        this.peajesClp = peajesClp;
    }

    public String getGpsInicio() {
        return gpsInicio;
    }

    public void setGpsInicio(String gpsInicio) {
        this.gpsInicio = gpsInicio;
    }

    public String getGpsFin() {
        return gpsFin;
    }

    public void setGpsFin(String gpsFin) {
        this.gpsFin = gpsFin;
    }

    public String getFotoUri() {
        return fotoUri;
    }

    public void setFotoUri(String fotoUri) {
        this.fotoUri = fotoUri;
    }

    public int getKmDeclarados() {
        return kmDeclarados;
    }

    public void setKmDeclarados(int kmDeclarados) {
        this.kmDeclarados = kmDeclarados;
    }

    public double getPorcentajeDesviacion() {
        return porcentajeDesviacion;
    }

    public void setPorcentajeDesviacion(double porcentajeDesviacion) {
        this.porcentajeDesviacion = porcentajeDesviacion;
    }

    public boolean isTieneDesviacion() {
        return tieneDesviacion;
    }

    public void setTieneDesviacion(boolean tieneDesviacion) {
        this.tieneDesviacion = tieneDesviacion;
    }

    public String getJustificacionTecnico() {
        return justificacionTecnico;
    }

    public void setJustificacionTecnico(String justificacionTecnico) {
        this.justificacionTecnico = justificacionTecnico;
    }

    public int getCostoCombustibleClp() {
        return costoCombustibleClp;
    }

    public void setCostoCombustibleClp(int costoCombustibleClp) {
        this.costoCombustibleClp = costoCombustibleClp;
    }

    public int getCostoDesgasteParticularClp() {
        return costoDesgasteParticularClp;
    }

    public void setCostoDesgasteParticularClp(int costoDesgasteParticularClp) {
        this.costoDesgasteParticularClp = costoDesgasteParticularClp;
    }

    public int getCostoTotalClp() {
        return costoTotalClp;
    }

    public void setCostoTotalClp(int costoTotalClp) {
        this.costoTotalClp = costoTotalClp;
    }

    public EstadoAuditoria getEstadoAuditoria() {
        return estadoAuditoria;
    }

    public void setEstadoAuditoria(EstadoAuditoria estadoAuditoria) {
        this.estadoAuditoria = estadoAuditoria;
    }

    public String getComentarioAuditoria() {
        return comentarioAuditoria;
    }

    public void setComentarioAuditoria(String comentarioAuditoria) {
        this.comentarioAuditoria = comentarioAuditoria;
    }

    public String getAuditadoPor() {
        return auditadoPor;
    }

    public void setAuditadoPor(String auditadoPor) {
        this.auditadoPor = auditadoPor;
    }

    public boolean isSincronizado() {
        return sincronizado;
    }

    public void setSincronizado(boolean sincronizado) {
        this.sincronizado = sincronizado;
    }
}
