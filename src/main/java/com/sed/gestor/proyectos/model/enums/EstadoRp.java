package com.sed.gestor.proyectos.model.enums;

public enum EstadoRp {
    VIGENTE("Vigente"),
    PARCIALMENTE_LIBERADO("Parcialmente Liberado"),
    LIBERADO("Liberado"),
    ANULADO("Anulado");

    private final String etiqueta;

    EstadoRp(String etiqueta){
        this.etiqueta = etiqueta;
    }

    public String getEtiqueta(){
        return etiqueta;
    }
}
