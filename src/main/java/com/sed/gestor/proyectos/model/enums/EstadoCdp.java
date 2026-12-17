package com.sed.gestor.proyectos.model.enums;

public enum EstadoCdp {
    EXPEDIDO("Expedido (Sin RP)"),
    PARCIALMENTE_COMPROMETIDO("Parcialmente Comprometido"),
    COMPROMETIDO("Totalmente comprometido"),
    LIBERADO("Liberado / Cerrado"),
    ANULADO("Anulado");

    private final String etiqueta;

    EstadoCdp(String etiqueta){
        this.etiqueta = etiqueta;
    }

    public String getEtiqueta(){
        return etiqueta;
    }
}