package com.sed.gestor.proyectos.model;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.sed.gestor.proyectos.model.politicapublica.Producto;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.OneToMany;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

@Entity
@Table(name = "proyectos")
public class Proyecto {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "codigo_bpin", nullable = false, unique = true, length = 50)
    private String codigoBpin;

    @Column(name = "nombre", nullable = false, length = 255)
    private String nombre;

    @Column(name = "vigencia", nullable = false)
    private Integer vigencia;

    @Column(name = "vigencia_fin", nullable = false)
    private Integer vigenciaFin;

    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(
        name = "proyecto_meta_producto",
        joinColumns = @JoinColumn(name = "proyecto_id"),
        inverseJoinColumns = @JoinColumn(name = "meta_producto_id")
    )
    @JsonIgnoreProperties("proyectos")
    private Set<MetaProducto> metasProducto = new LinkedHashSet<>();

    @OneToMany(mappedBy = "proyecto", cascade = CascadeType.ALL, orphanRemoval = true)
    @JsonIgnoreProperties("proyecto")
    private List<Actividad> actividades = new ArrayList<>();

    @ManyToMany(mappedBy = "proyectos", fetch = FetchType.LAZY)
    private Set<Producto> productos = new HashSet<>();

    public Proyecto() {
    }

    public Proyecto(String codigoBpin, String nombre, Integer vigencia, Integer vigenciaFin) {
        this.codigoBpin = codigoBpin;
        this.nombre = nombre;
        this.vigencia = vigencia;
        this.vigenciaFin = (vigenciaFin != null) ? vigenciaFin : calcularVigenciaFinPorDefecto(vigencia);
    }

    @PrePersist
    @PreUpdate
    public void asegurarHorizonteVigencias() {
        if (this.vigencia != null && this.vigenciaFin == null) {
            this.vigenciaFin = resolverVigenciaFin(this.vigencia, this.metasProducto);
        }
    }

    public static Integer resolverVigenciaFin(Integer vigenciaInicio, Set<MetaProducto> metas) {
        if (vigenciaInicio == null) {
            return null;
        }
        if (metas != null) {
            for (MetaProducto mp : metas) {
                if (mp != null
                        && mp.getPrograma() != null
                        && mp.getPrograma().getMetaResultado() != null
                        && mp.getPrograma().getMetaResultado().getImpulsorAvance() != null
                        && mp.getPrograma().getMetaResultado().getImpulsorAvance().getLineaEstrategica() != null
                        && mp.getPrograma().getMetaResultado().getImpulsorAvance().getLineaEstrategica().getPlanDesarrollo() != null) {
                    Integer anoFinPdd = mp.getPrograma().getMetaResultado()
                            .getImpulsorAvance().getLineaEstrategica().getPlanDesarrollo().getAnoFin();
                    if (anoFinPdd != null && anoFinPdd >= vigenciaInicio) {
                        return anoFinPdd;
                    }
                }
            }
        }
        return calcularVigenciaFinPorDefecto(vigenciaInicio);
    }

    public static Integer calcularVigenciaFinPorDefecto(Integer vigenciaInicio) {
        if (vigenciaInicio == null) {
            return null;
        }
        int offsetDentroDelCuatrienio = Math.floorMod(vigenciaInicio, 4);
        return vigenciaInicio - offsetDentroDelCuatrienio + 3;
    }

    public boolean estaActivoEnVigencia(Integer anioConsulta) {
        if (anioConsulta == null || this.vigencia == null) {
            return true;
        }
        int fin = (this.vigenciaFin != null) ? this.vigenciaFin : resolverVigenciaFin(this.vigencia, this.metasProducto);
        return anioConsulta >= this.vigencia && anioConsulta <= fin;
    }

    public List<Integer> getVigenciasActivas() {
        List<Integer> anios = new ArrayList<>();
        if (this.vigencia == null) {
            return anios;
        }
        int fin = (this.vigenciaFin != null) ? this.vigenciaFin : resolverVigenciaFin(this.vigencia, this.metasProducto);
        for (int a = this.vigencia; a <= fin; a++) {
            anios.add(a);
        }
        return anios;
    }

    public String getEtiquetaHorizonte() {
        if (this.vigencia == null) {
            return "";
        }
        int fin = (this.vigenciaFin != null) ? this.vigenciaFin : resolverVigenciaFin(this.vigencia, this.metasProducto);
        return this.vigencia.equals(fin) ? String.valueOf(this.vigencia) : (this.vigencia + " - " + fin);
    }

    // Métodos auxiliares para gestionar múltiples Metas de Producto y derivar Metas de Resultado
    public void addMetaProducto(MetaProducto metaProducto) {
        if (metaProducto != null) {
            this.metasProducto.add(metaProducto);
            if (!metaProducto.getProyectos().contains(this)) {
                metaProducto.getProyectos().add(this);
            }
        }
    }

    public void clearMetasProducto() {
        for (MetaProducto mp : new ArrayList<>(this.metasProducto)) {
            mp.getProyectos().remove(this);
        }
        this.metasProducto.clear();
    }

    public Set<MetaResultado> getMetasResultadoAsociadas() {
        Set<MetaResultado> resultados = new LinkedHashSet<>();
        if (this.metasProducto != null) {
            for (MetaProducto mp : this.metasProducto) {
                if (mp.getPrograma() != null && mp.getPrograma().getMetaResultado() != null) {
                    resultados.add(mp.getPrograma().getMetaResultado());
                }
            }
        }
        return resultados;
    }

    public List<Long> getMetaProductoIds() {
        return this.metasProducto.stream()
                .map(MetaProducto::getId)
                .collect(Collectors.toList());
    }

    public void addActividad(Actividad actividad) {
        actividades.add(actividad);
        actividad.setProyecto(this);
    }

    public void removeActividad(Actividad actividad) {
        actividades.remove(actividad);
        actividad.setProyecto(null);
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

    public Set<MetaProducto> getMetasProducto() {
        return metasProducto;
    }

    public void setMetasProducto(Set<MetaProducto> metasProducto) {
        this.metasProducto = metasProducto;
    }

    public List<Actividad> getActividades() {
        return actividades;
    }

    public void setActividades(List<Actividad> actividades) {
        this.actividades = actividades;
    }

    public Set<Producto> getProductos() {
        return productos;
    }

    public void setProductos(Set<Producto> productos) {
        this.productos = productos;
    }
}