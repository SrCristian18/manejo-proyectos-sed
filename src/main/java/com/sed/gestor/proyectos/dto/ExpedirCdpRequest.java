package com.sed.gestor.proyectos.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import com.sed.gestor.proyectos.model.enums.FuenteFinanciacion;

public class ExpedirCdpRequest {
    private Long actividadId;
    private Integer vigencia;
    private String numeroCdp;
    private LocalDate fechaExpedicion;
    private String objeto;
    private List<LineaCdpDTO> lineas = new ArrayList<>();

    public static class LineaCdpDTO{
        private Long rubroId;
        private FuenteFinanciacion fuente;
        private BigDecimal valor;

        public Long getRubroId() { return rubroId; }
        public void setRubroId(Long rubroId) { this.rubroId = rubroId; }

        public FuenteFinanciacion getFuente() { return fuente; }
        public void setFuente(FuenteFinanciacion fuente) { this.fuente = fuente; }

        public BigDecimal getValor() { return valor; }
        public void setValor(BigDecimal valor) { this.valor = valor; }
    }

    public Long getActividadId() { return actividadId; }
    public void setActividadId(Long actividadId) { this.actividadId = actividadId; }

    public Integer getVigencia() { return vigencia; }
    public void setVigencia(Integer vigencia) { this.vigencia = vigencia; }

    public String getNumeroCdp() { return numeroCdp; }
    public void setNumeroCdp(String numeroCdp) { this.numeroCdp = numeroCdp; }

    public LocalDate getFechaExpedicion() { return fechaExpedicion; }
    public void setFechaExpedicion(LocalDate fechaExpedicion) { this.fechaExpedicion = fechaExpedicion; }

    public String getObjeto() { return objeto; }
    public void setObjeto(String objeto) { this.objeto = objeto; }

    public List<LineaCdpDTO> getLineas() { return lineas; }
    public void setLineas(List<LineaCdpDTO> lineas) { this.lineas = lineas; }

}
