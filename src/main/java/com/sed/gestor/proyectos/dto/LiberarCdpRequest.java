package com.sed.gestor.proyectos.dto;

import java.math.BigDecimal;

public class LiberarCdpRequest {
    private Long cdpRubroId;
    private BigDecimal valor;
    private String motivo;

    public Long getCdpRubroId() { return cdpRubroId; }
    public void setCdpRubroId(Long cdpRubroId) { this.cdpRubroId = cdpRubroId; }

    public BigDecimal getValor() { return valor; }
    public void setValor(BigDecimal valor) { this.valor = valor; }

    public String getMotivo() { return motivo; }
    public void setMotivo(String motivo) { this.motivo = motivo; }
}
