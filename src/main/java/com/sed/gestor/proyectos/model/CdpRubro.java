package com.sed.gestor.proyectos.model;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.sed.gestor.proyectos.model.enums.FuenteFinanciacion;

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
@Table (name = "cdp_rubros")
public class CdpRubro {
    
    @Id 
    @GeneratedValue (strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne (fetch = FetchType.LAZY)
    @JoinColumn (name = "cdp_id", nullable = false)
    @JsonIgnoreProperties ("detallesRubro")
    private Cdp cdp;

    @ManyToOne (fetch = FetchType.LAZY)
    @JoinColumn (name = "rubro_id", nullable = true)
    @JsonIgnoreProperties ("actividad")
    private RubroGasto rubro;

    @Enumerated (EnumType.STRING)
    @Column (name = "fuente", nullable = false, length = 50)
    private FuenteFinanciacion fuente;

    @Column (name = "valor_inicial", precision = 19, scale = 2, nullable = false)
    private BigDecimal valorInicial = BigDecimal.ZERO;

    @Column (name = "valor_liberado", precision = 19, scale = 2, nullable = false)
    private BigDecimal valorLiberado = BigDecimal.ZERO;

    @OneToMany (mappedBy = "cdpRubro")
    @JsonIgnoreProperties ("cdpRubro")
    private List<RpRubro> consumosRp = new ArrayList<>();

    public CdpRubro(){
    }

    //Metodos auxiliares
    public BigDecimal getValorNetoVigente() {
        return valorInicial.subtract(valorLiberado).max(BigDecimal.ZERO);
    }

    public BigDecimal getValorComprometidoEnRp() {
        return consumosRp.stream()
                .map(RpRubro::getValorNetoVigente)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public BigDecimal getSaldoDisponibleParaRp() {
        return getValorNetoVigente().subtract(getValorComprometidoEnRp()).max(BigDecimal.ZERO);
    }

    //getters y setters
    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Cdp getCdp() {
        return cdp;
    }

    public void setCdp(Cdp cdp) {
        this.cdp = cdp;
    }

    public RubroGasto getRubro() {
        return rubro;
    }

    public void setRubro(RubroGasto rubro) {
        this.rubro = rubro;
    }

    public FuenteFinanciacion getFuente() {
        return fuente;
    }

    public void setFuente(FuenteFinanciacion fuente) {
        this.fuente = fuente;
    }

    public BigDecimal getValorInicial() {
        return valorInicial;
    }

    public void setValorInicial(BigDecimal valorInicial) {
        this.valorInicial = valorInicial;
    }

    public BigDecimal getValorLiberado() {
        return valorLiberado;
    }

    public void setValorLiberado(BigDecimal valorLiberado) {
        this.valorLiberado = valorLiberado;
    }

    public List<RpRubro> getConsumosRp() {
        return consumosRp;
    }

    public void setConsumosRp(List<RpRubro> consumosRp) {
        this.consumosRp = consumosRp;
    }
}
