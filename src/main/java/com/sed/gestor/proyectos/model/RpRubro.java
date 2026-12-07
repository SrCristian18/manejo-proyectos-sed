package com.sed.gestor.proyectos.model;

import java.math.BigDecimal;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity 
@Table (name = "rp_rubros")
public class RpRubro {
    
    @Id 
    @GeneratedValue (strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne (fetch = FetchType.LAZY)
    @JoinColumn (name = "rp_id", nullable = false)
    @JsonIgnoreProperties ("detallesRubro")
    private Rp rp;

    @ManyToOne (fetch = FetchType.LAZY)
    @JoinColumn (name = "cdp_rubro_id", nullable = false)
    @JsonIgnoreProperties ({"consumosRp", "cpd"})
    private CdpRubro cdpRubro;

    @Column (name = "valor_comprometido", precision = 19, scale = 2, nullable = false)
    private BigDecimal valorComprometido = BigDecimal.ZERO;

    @Column (name = "valor_liberado", precision = 19, scale = 2, nullable = false)
    private BigDecimal valorLiberado = BigDecimal.ZERO;

    public RpRubro(){
    }

    public BigDecimal getValorNetoVigente(){
        return valorComprometido.subtract(valorLiberado).max(BigDecimal.ZERO);
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Rp getRp() {
        return rp;
    }

    public void setRp(Rp rp) {
        this.rp = rp;
    }

    public CdpRubro getCdpRubro() {
        return cdpRubro;
    }

    public void setCdpRubro(CdpRubro cdpRubro) {
        this.cdpRubro = cdpRubro;
    }

    public BigDecimal getValorComprometido() {
        return valorComprometido;
    }

    public void setValorComprometido(BigDecimal valorComprometido) {
        this.valorComprometido = valorComprometido;
    }

    public BigDecimal getValorLiberado() {
        return valorLiberado;
    }

    public void setValorLiberado(BigDecimal valorLiberado) {
        this.valorLiberado = valorLiberado;
    }
}
