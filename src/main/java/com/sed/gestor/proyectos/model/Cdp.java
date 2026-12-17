package com.sed.gestor.proyectos.model;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.sed.gestor.proyectos.model.enums.EstadoCdp;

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
@Table (name = "cdps")
public class Cdp {
    
    @Id 
    @GeneratedValue (strategy = GenerationType.IDENTITY)
    private Long id;

    @Column (name = "numero_cdp", nullable = false, length = 60)
    private String numeroCdp;

    @Column (name = "vigencia", nullable = false)
    private Integer vigencia;

    @Column (name = "fecha_expedicion", nullable = false)
    private LocalDate fechaExpedicion;

    @Column (name = "fecha_registro", nullable = false)
    private LocalDateTime fechaRegistro;

    @Column (name = "objeto", nullable = false, length = 600)
    private String objeto;

    @Enumerated (EnumType.STRING)
    @Column (name = "estado", nullable = false, length = 35)
    private EstadoCdp estado = EstadoCdp.EXPEDIDO;

    @ManyToOne (fetch = FetchType.LAZY)
    @JoinColumn (name = "actividad_id", nullable = false)
    @JsonIgnoreProperties ({"proyecto", "rubros", "avances", "metasAnuales"})
    private Actividad actividad;

    @OneToMany (mappedBy = "cdp", cascade = CascadeType.ALL, orphanRemoval = true)
    @JsonIgnoreProperties ("cdp")
    private List<CdpRubro> detallesRubro = new ArrayList<>();

    @OneToMany (mappedBy = "cdp", cascade = CascadeType.ALL)
    @JsonIgnoreProperties ("cdp")
    private List<Rp> registrosPresupuestales = new ArrayList<>();

    public Cdp(){
    }

    //Metodos Auxiliares
    public void addDetalleRubro(CdpRubro detalle){
        detallesRubro.add(detalle);
        detalle.setCdp(this);
    }

    // --- Reglas de dominio encapsuladas ---

    public BigDecimal getValorExpedido() {
        return detallesRubro.stream()
                .map(CdpRubro::getValorInicial)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public BigDecimal getValorLiberado() {
        return detallesRubro.stream()
                .map(CdpRubro::getValorLiberado)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public BigDecimal getValorNetoVigente() {
        if (estado == EstadoCdp.ANULADO) {
            return BigDecimal.ZERO;
        }
        return getValorExpedido().subtract(getValorLiberado()).max(BigDecimal.ZERO);
    }

    public BigDecimal getValorComprometidoEnRp() {
        return registrosPresupuestales.stream()
                .map(Rp::getValorNetoVigente)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public BigDecimal getSaldoDisponibleParaRp() {
        return getValorNetoVigente().subtract(getValorComprometidoEnRp()).max(BigDecimal.ZERO);
    }

    public void recalcularEstado() {
        if (this.estado == EstadoCdp.ANULADO) {
            return;
        }
        BigDecimal neto = getValorNetoVigente();
        BigDecimal comprometido = getValorComprometidoEnRp();

        if (neto.compareTo(BigDecimal.ZERO) == 0) {
            this.estado = EstadoCdp.LIBERADO;
        } else if (comprometido.compareTo(BigDecimal.ZERO) == 0) {
            this.estado = EstadoCdp.EXPEDIDO;
        } else if (comprometido.compareTo(neto) >= 0) {
            this.estado = EstadoCdp.COMPROMETIDO;
        } else {
            this.estado = EstadoCdp.PARCIALMENTE_COMPROMETIDO;
        }
    }

    //getters y setters
    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getNumeroCdp() {
        return numeroCdp;
    }

    public void setNumeroCdp(String numeroCdp) {
        this.numeroCdp = numeroCdp;
    }

    public Integer getVigencia() {
        return vigencia;
    }

    public void setVigencia(Integer vigencia) {
        this.vigencia = vigencia;
    }

    public LocalDate getFechaExpedicion() {
        return fechaExpedicion;
    }

    public void setFechaExpedicion(LocalDate fechaExpedicion) {
        this.fechaExpedicion = fechaExpedicion;
    }

    public LocalDateTime getFechaRegistro() {
        return fechaRegistro;
    }

    public void setFechaRegistro(LocalDateTime fechaRegistro) {
        this.fechaRegistro = fechaRegistro;
    }

    public String getObjeto() {
        return objeto;
    }

    public void setObjeto(String objeto) {
        this.objeto = objeto;
    }

    public EstadoCdp getEstado() {
        return estado;
    }

    public void setEstado(EstadoCdp estado) {
        this.estado = estado;
    }

    public Actividad getActividad() {
        return actividad;
    }

    public void setActividad(Actividad actividad) {
        this.actividad = actividad;
    }

    public List<CdpRubro> getDetallesRubro() {
        return detallesRubro;
    }

    public void setDetallesRubro(List<CdpRubro> detallesRubro) {
        this.detallesRubro = detallesRubro;
    }

    public List<Rp> getRegistrosPresupuestales() {
        return registrosPresupuestales;
    }

    public void setRegistrosPresupuestales(List<Rp> registrosPresupuestales) {
        this.registrosPresupuestales = registrosPresupuestales;
    }


}
