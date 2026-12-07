package com.sed.gestor.proyectos.model;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.sed.gestor.proyectos.model.enums.EstadoRp;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;

@Entity 
@Table (name = "rps")
public class Rp {

    @Id 
    @GeneratedValue (strategy = GenerationType.IDENTITY)
    private Long id;

    @Column (name = "numero_rp", nullable = false, length = 60)
    private String numeroRp;

    @Column (name = "fecha_rp", nullable = false)
    private LocalDate fechaRp;

    @Column (name = "fecha_registro", nullable = false)
    private LocalDateTime fechaRegistro;

    @Column (name = "numero_contrato", length = 100)
    private String numeroContrato;

    @Column (name = "nit_tercero", nullable = false, length = 200)
    private String nitTercero;

    @Column (name = "nombre_tercero", nullable = false, length = 200)
    private String nombreTercero;

    @Column (name = "objeto", length = 600)
    private String objeto;

    @Enumerated (EnumType.STRING)
    @Column (name = "estado", nullable = false, length = 30)
    private EstadoRp estado = EstadoRp.VIGENTE;

    @ManyToOne (fetch = FetchType.LAZY)
    @JoinColumn (name = "cdp_id", nullable = false)
    @JsonIgnoreProperties ({"registroPresupuestales", "detallesRubro"})
    private Cdp cdp;

    @OneToMany (mappedBy = "rp", cascade = CascadeType.ALL)
    private List<RpRubro> detallesRubro = new ArrayList<>();

    public Rp(){
    }

    public void addDetalleRubro(RpRubro detalle) {
        detallesRubro.add(detalle);
        detalle.setRp(this);
    }

    public BigDecimal getValorInicialComprometido() {
        return detallesRubro.stream()
                .map(RpRubro::getValorComprometido)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public BigDecimal getValorLiberado() {
        return detallesRubro.stream()
                .map(RpRubro::getValorLiberado)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public BigDecimal getValorNetoVigente() {
        if (estado == EstadoRp.ANULADO) {
            return BigDecimal.ZERO;
        }
        return getValorInicialComprometido().subtract(getValorLiberado()).max(BigDecimal.ZERO);
    }

    public void recalcularEstado() {
        if (this.estado == EstadoRp.ANULADO) {
            return;
        }
        BigDecimal inicial = getValorInicialComprometido();
        BigDecimal liberado = getValorLiberado();

        if (liberado.compareTo(BigDecimal.ZERO) == 0) {
            this.estado = EstadoRp.VIGENTE;
        } else if (liberado.compareTo(inicial) >= 0) {
            this.estado = EstadoRp.LIBERADO;
        } else {
            this.estado = EstadoRp.PARCIALMENTE_LIBERADO;
        }
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getNumeroRp() {
        return numeroRp;
    }

    public void setNumeroRp(String numeroRp) {
        this.numeroRp = numeroRp;
    }

    public LocalDate getFechaRp() {
        return fechaRp;
    }

    public void setFechaRp(LocalDate fechaRp) {
        this.fechaRp = fechaRp;
    }

    public LocalDateTime getFechaRegistro() {
        return fechaRegistro;
    }

    public void setFechaRegistro(LocalDateTime fechaRegistro) {
        this.fechaRegistro = fechaRegistro;
    }

    public String getNumeroContrato() {
        return numeroContrato;
    }

    public void setNumeroContrato(String numeroContrato) {
        this.numeroContrato = numeroContrato;
    }

    public String getNitTercero() {
        return nitTercero;
    }

    public void setNitTercero(String nitTercero) {
        this.nitTercero = nitTercero;
    }

    public String getNombreTercero() {
        return nombreTercero;
    }

    public void setNombreTercero(String nombreTercero) {
        this.nombreTercero = nombreTercero;
    }

    public String getObjeto() {
        return objeto;
    }

    public void setObjeto(String objeto) {
        this.objeto = objeto;
    }

    public EstadoRp getEstado() {
        return estado;
    }

    public void setEstado(EstadoRp estado) {
        this.estado = estado;
    }

    public Cdp getCdp() {
        return cdp;
    }

    public void setCdp(Cdp cdp) {
        this.cdp = cdp;
    }

    public List<RpRubro> getDetallesRubro() {
        return detallesRubro;
    }

    public void setDetallesRubro(List<RpRubro> detallesRubro) {
        this.detallesRubro = detallesRubro;
    }
}
