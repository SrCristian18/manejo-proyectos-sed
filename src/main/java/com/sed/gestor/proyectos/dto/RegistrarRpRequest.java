package com.sed.gestor.proyectos.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class RegistrarRpRequest {
    private String numeroRp;
    private LocalDate fechaRp;
    private String numeroContrato;
    private String nitTercero;
    private String nombreTercero;
    private String objeto;
    private List<LineaRpDTO> lineas = new ArrayList<>();

    public static class LineaRpDTO {
        private Long cdpRubroId;
        private BigDecimal valor;

        public Long getCdpRubroId() { return cdpRubroId; }
        public void setCdpRubroId(Long cdpRubroId) { this.cdpRubroId = cdpRubroId; }

        public BigDecimal getValor() { return valor; }
        public void setValor(BigDecimal valor) { this.valor = valor; }
    }

    public String getNumeroRp() { return numeroRp; }
    public void setNumeroRp(String numeroRp) { this.numeroRp = numeroRp; }

    public LocalDate getFechaRp() { return fechaRp; }
    public void setFechaRp(LocalDate fechaRp) { this.fechaRp = fechaRp; }

    public String getNumeroContrato() { return numeroContrato; }
    public void setNumeroContrato(String numeroContrato) { this.numeroContrato = numeroContrato; }

    public String getNitTercero() { return nitTercero; }
    public void setNitTercero(String nitTercero) { this.nitTercero = nitTercero; }

    public String getNombreTercero() { return nombreTercero; }
    public void setNombreTercero(String nombreTercero) { this.nombreTercero = nombreTercero; }

    public String getObjeto() { return objeto; }
    public void setObjeto(String objeto) { this.objeto = objeto; }

    public List<LineaRpDTO> getLineas() { return lineas; }
    public void setLineas(List<LineaRpDTO> lineas) { this.lineas = lineas; }
}
