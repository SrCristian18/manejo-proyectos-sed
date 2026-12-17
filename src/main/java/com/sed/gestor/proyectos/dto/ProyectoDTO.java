package com.sed.gestor.proyectos.dto;

import java.util.ArrayList;
import java.util.List;

public class ProyectoDTO {

    private Long id;
    private String codigoBpin;
    private String nombre;
    private Integer vigencia;
    private Integer vigenciaFin;
    private List<Long> metaProductoIds = new ArrayList<>(); // ID de la MetaProducto a relacionar

    public ProyectoDTO() {
    }

    public ProyectoDTO(Long id, String codigoBpin, String nombre, Integer vigencia, Integer vigenciaFin,
            Long metaProductoId) {
        this.id = id;
        this.codigoBpin = codigoBpin;
        this.nombre = nombre;
        this.vigencia = vigencia;
        this.vigenciaFin = vigenciaFin;
        this.metaProductoIds = metaProductoId != null ? metaProductoIds : new ArrayList<>();
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getCodigoBpin() {
        return codigoBpin;
    }

    public void setCodigoBpin(String codigoBpin) {
        this.codigoBpin = codigoBpin;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public Integer getVigencia() {
        return vigencia;
    }

    public void setVigencia(Integer vigencia) {
        this.vigencia = vigencia;
    }

    public Integer getVigenciaFin() {
        return vigenciaFin;
    }

    public void setVigenciaFin(Integer vigenciaFin) {
        this.vigenciaFin = vigenciaFin;
    }

    public List<Long> getMetaProductoIds() {
        return metaProductoIds;
    }

    public void setMetaProductoIds(List<Long> metaProductoIds) {
        this.metaProductoIds = metaProductoIds != null ? metaProductoIds : new ArrayList<>();
    }
}