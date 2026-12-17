package com.sed.gestor.proyectos.service;

import com.sed.gestor.proyectos.dto.ActividadResumenDTO;
import com.sed.gestor.proyectos.dto.DashboardProyectoDTO;
import com.sed.gestor.proyectos.dto.DashboardProyectoDTO.MetaResumenDTO;
import com.sed.gestor.proyectos.dto.MetaEstrategicoResumenDTO;
import com.sed.gestor.proyectos.dto.MetaProductoDTO;
import com.sed.gestor.proyectos.model.Actividad;
import com.sed.gestor.proyectos.model.ActividadMetaAnual;
import com.sed.gestor.proyectos.model.AvanceActividad;
import com.sed.gestor.proyectos.model.AvanceMeta;
import com.sed.gestor.proyectos.model.MetaAnual;
import com.sed.gestor.proyectos.model.MetaProducto;
import com.sed.gestor.proyectos.model.Programa;
import com.sed.gestor.proyectos.model.Proyecto;
import com.sed.gestor.proyectos.repository.ActividadMetaAnualRepository;
import com.sed.gestor.proyectos.repository.ActividadRepository;
import com.sed.gestor.proyectos.repository.AvanceActividadRepository;
import com.sed.gestor.proyectos.repository.AvanceMetaRepository;
import com.sed.gestor.proyectos.repository.MetaAnualRepository;
import com.sed.gestor.proyectos.repository.MetaProductoRepository;
import com.sed.gestor.proyectos.repository.ProgramaRepository;
import com.sed.gestor.proyectos.repository.ProyectoRepository;

import jakarta.persistence.EntityNotFoundException;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
public class MetaService {

    private final MetaProductoRepository metaProductoRepository;
    private final ProgramaRepository programaRepository;
    private final AvanceMetaRepository avanceMetaRepository;
    private final ProyectoRepository proyectoRepository;
    private final ActividadRepository actividadRepository;
    private final AvanceActividadRepository avanceActividadRepository;

    @Autowired 
    private MetaAnualRepository metaAnualRepository;

    @Autowired
    private ActividadMetaAnualRepository actividadMetaAnualRepository;

    @Autowired 
    public MetaService(MetaProductoRepository metaProductoRepository, ProgramaRepository programaRepository,
        AvanceMetaRepository avanceMetaRepository, ProyectoRepository proyectoRepository, ActividadRepository actividadRepository,
        AvanceActividadRepository avanceActividadRepository) {
        this.metaProductoRepository = metaProductoRepository;
        this.programaRepository = programaRepository;
        this.avanceMetaRepository = avanceMetaRepository;
        this.proyectoRepository = proyectoRepository;
        this.actividadRepository = actividadRepository;
        this.avanceActividadRepository = avanceActividadRepository;
    }

    //Dashboard
    @Transactional(readOnly = true)
    public DashboardProyectoDTO obtenerResumenDashboard(Long proyectoId, Integer vigencia) {
        Proyecto proyecto = proyectoRepository.findById(proyectoId).orElse(null);

        if (proyecto == null || proyecto.getMetasProducto() == null || proyecto.getMetasProducto().isEmpty()) {
            return new DashboardProyectoDTO();
        }

        List<MetaResumenDTO> resumenLista = new ArrayList<>();
        BigDecimal sumaPorcentajes = BigDecimal.ZERO;

        for (MetaProducto metaProducto : proyecto.getMetasProducto()) {
            List<AvanceMeta> avances = metaProducto.getAvances();

            BigDecimal acumulado = BigDecimal.ZERO;
            if (avances != null && !avances.isEmpty()) {
                for (AvanceMeta avance : avances) {
                    if (vigencia == null || avance.getVigencia().equals(vigencia)) {
                        acumulado = acumulado.add(avance.getValorLogrado());
                    }
                }
            }

            BigDecimal metaCuatrienio = metaProducto.getMetaCuatrienio() != null
                    ? BigDecimal.valueOf(metaProducto.getMetaCuatrienio())
                    : BigDecimal.ZERO;

            BigDecimal porcentajeAvance = BigDecimal.ZERO;
            if (metaCuatrienio.compareTo(BigDecimal.ZERO) > 0) {
                porcentajeAvance = acumulado.multiply(BigDecimal.valueOf(100))
                        .divide(metaCuatrienio, 2, RoundingMode.HALF_UP);
            }

            resumenLista.add(new MetaResumenDTO(metaProducto.getCodigo() + " - " + metaProducto.getDescripcion(), porcentajeAvance));
            sumaPorcentajes = sumaPorcentajes.add(porcentajeAvance);
        }

        BigDecimal promedioGeneral = sumaPorcentajes.divide(
                BigDecimal.valueOf(proyecto.getMetasProducto().size()), 2, RoundingMode.HALF_UP);

        return new DashboardProyectoDTO(promedioGeneral, resumenLista);
    }

    //Manejo de Metas
    @Transactional (readOnly = true)
    public List<MetaProducto> obtenerTodasLasMetasProducto(){
        return metaProductoRepository.findAll();
    }

    public MetaProducto obtenerMetaProductoPorId(Long id){
        return metaProductoRepository.findById(id)
            .orElseThrow(() -> new IllegalArgumentException("Meta de producto no encontrada con ID: "+ id));
    }

    @Transactional 
    public MetaProducto guardarMetaProducto(MetaProductoDTO dto){
        MetaProducto metaProducto;
        if(dto.getId() != null){
            metaProducto = obtenerMetaProductoPorId(dto.getId());
        }else{
            metaProducto = new MetaProducto();
        }

        metaProducto.setCodigo(dto.getCodigo());
        metaProducto.setDescripcion(dto.getDescripcion());
        metaProducto.setLineaBase(dto.getLineaBase());
        metaProducto.setMetaCuatrienio(dto.getMetaCuatrienio());
        metaProducto.setUnidadMedida(dto.getUnidadMedida());

        if(dto.getProgramaId() != null){
            Programa programa = programaRepository.findById(dto.getProgramaId())
                .orElseThrow(() -> new EntityNotFoundException("Programa no encontrado con ID: "+ dto.getProgramaId()));
            metaProducto.setPrograma(programa);
        }
        return metaProductoRepository.save(metaProducto);
    }

    @Transactional
    public void eliminarMetaProducto(Long id) {
        if (!metaProductoRepository.existsById(id)) {
            throw new EntityNotFoundException("Meta Producto no encontrada con ID: " + id);
        }
        metaProductoRepository.deleteById(id);
    }

    //Avances e informacion de Estratégico
    /* 
    public AvanceMeta registrarAvance(Long metaProductoId, Integer mes, Integer vigencia, BigDecimal valorLogrado, String observaciones){
        MetaProducto metaProducto = obtenerMetaProductoPorId(metaProductoId);
        
        AvanceMeta avance = avanceMetaRepository.findByMetaProductoIdAndVigenciaAndMes(metaProductoId, vigencia, mes)
            .orElseGet(() -> new AvanceMeta());

        avance.setMetaProducto(metaProducto);
        avance.setVigencia(vigencia);
        avance.setMes(mes);
        avance.setValorLogrado(valorLogrado);
        avance.setObservaciones(observaciones);
        avance.setFechaReporte(LocalDateTime.now());

        return avanceMetaRepository.save(avance);
    }
    */

    @Transactional
    public void registrarAvanceEstrategico(Long metaProductoId, Integer vigencia, Integer mes,
                                           BigDecimal valorLogrado, String observaciones) {
        MetaProducto meta = metaProductoRepository.findById(metaProductoId)
                .orElseThrow(() -> new EntityNotFoundException("Meta Producto no encontrada"));

        AvanceMeta avance = new AvanceMeta();
        avance.setMetaProducto(meta);
        avance.setVigencia(vigencia);
        avance.setMes(mes);
        avance.setValorLogrado(valorLogrado);
        avance.setObservaciones(observaciones);
        avance.setFechaReporte(LocalDateTime.now());

        avanceMetaRepository.save(avance);
    }

    @Transactional
    public void registrarAvancesActividades(Integer vigencia, Integer mes,
                                            List<Long> actividadIds,
                                            List<BigDecimal> avancesFisicos,
                                            List<String> observacionesActividades) {
        if (actividadIds == null || avancesFisicos == null) return;

        LocalDateTime ahora = LocalDateTime.now();

        for (int i = 0; i < actividadIds.size(); i++) {
            BigDecimal valor = avancesFisicos.get(i);
            if (valor != null && valor.compareTo(BigDecimal.ZERO) > 0) {
                Long actId = actividadIds.get(i);
                Actividad actividad = actividadRepository.findById(actId)
                        .orElseThrow(() -> new EntityNotFoundException("Actividad no encontrada: " + actId));

                AvanceActividad avanceAct = new AvanceActividad();
                avanceAct.setActividad(actividad);
                avanceAct.setVigencia(vigencia);
                avanceAct.setMes(mes); // Calcula automáticamente el trimestre
                avanceAct.setAvanceFisico(valor);
                avanceAct.setObservaciones(
                        (observacionesActividades != null && i < observacionesActividades.size())
                                ? observacionesActividades.get(i) : null
                );
                avanceAct.setFechaReporte(ahora);

                avanceActividadRepository.save(avanceAct);
            }
        }
    }

    @Transactional(readOnly = true)
    public MetaEstrategicoResumenDTO obtenerResumenEstrategico(MetaProducto metaProducto, Integer vigenciaSeleccionada) {
        List<AvanceMeta> allAvances = metaProducto.getAvances();
        if (allAvances == null) {
            allAvances = new ArrayList<>();
        }

        BigDecimal lineaBase = metaProducto.getLineaBase() != null ? BigDecimal.valueOf(metaProducto.getLineaBase()) : BigDecimal.ZERO;
        BigDecimal metaCuatrienio = metaProducto.getMetaCuatrienio() != null ? BigDecimal.valueOf(metaProducto.getMetaCuatrienio()) : BigDecimal.ZERO;

        Optional<MetaAnual> metaAnualOpt = metaAnualRepository
            .findByMetaProductoIdAndVigencia(metaProducto.getId(), vigenciaSeleccionada);

        boolean esNoProgramada = metaAnualOpt.map(MetaAnual::isNoProgramada).orElse(false);
            BigDecimal metaAnualProg = (!esNoProgramada && metaAnualOpt.isPresent())
                ? metaAnualOpt.get().getValorProgramado()
                : BigDecimal.ZERO;
        
        /*BigDecimal metaAnualProg = metaAnualRepository.findByMetaProductoIdAndVigencia(metaProducto.getId(), vigenciaSeleccionada)
                .map(MetaAnual::getValorProgramado)
                .orElse(BigDecimal.ZERO);
        */

        BigDecimal acumuladoAnterior = BigDecimal.ZERO;
        BigDecimal avanceAnual = BigDecimal.ZERO;
        
        BigDecimal t1 = BigDecimal.ZERO;
        BigDecimal t2 = BigDecimal.ZERO;
        BigDecimal t3 = BigDecimal.ZERO;
        BigDecimal t4 = BigDecimal.ZERO;

        List<BigDecimal> valoresMensualesAnual = new ArrayList<>();
        List<BigDecimal> valoresMensualesCuatrienio = new ArrayList<>();

        for (AvanceMeta av : allAvances) {
            BigDecimal val = av.getValorLogrado() != null ? av.getValorLogrado() : BigDecimal.ZERO;
            
            // Recolectar para promedios de cuatrienio
            if (val.compareTo(BigDecimal.ZERO) > 0) {
                valoresMensualesCuatrienio.add(val);
            }

            if (av.getVigencia() < vigenciaSeleccionada) {
                acumuladoAnterior = acumuladoAnterior.add(val);
            } else if (av.getVigencia().equals(vigenciaSeleccionada)) {
                avanceAnual = avanceAnual.add(val);
                
                Integer mes = av.getMes();
                if (mes != null) {
                    if (mes >= 1 && mes <= 3) t1 = t1.add(val);
                    else if (mes >= 4 && mes <= 6) t2 = t2.add(val);
                    else if (mes >= 7 && mes <= 9) t3 = t3.add(val);
                    else if (mes >= 10 && mes <= 12) t4 = t4.add(val);
                }
                valoresMensualesAnual.add(val);
            }
        }

        BigDecimal puntoPartidaAnual = lineaBase.add(acumuladoAnterior);
        BigDecimal acumuladoAnual = puntoPartidaAnual.add(avanceAnual);

        BigDecimal totalAvancesCuatrienio = allAvances.stream()
                .map(a -> a.getValorLogrado() != null ? a.getValorLogrado() : BigDecimal.ZERO)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal acumuladoGeneral = lineaBase.add(totalAvancesCuatrienio);

        BigDecimal porcentajeCuatrienio = BigDecimal.ZERO;
        if (metaCuatrienio.compareTo(BigDecimal.ZERO) > 0) {
            porcentajeCuatrienio = acumuladoGeneral.multiply(BigDecimal.valueOf(100))
                    .divide(metaCuatrienio, 2, RoundingMode.HALF_UP);
        }

        BigDecimal porcentajeAnual = BigDecimal.ZERO;
        if (metaAnualProg.compareTo(BigDecimal.ZERO) > 0) {
            porcentajeAnual = avanceAnual.multiply(BigDecimal.valueOf(100))
                    .divide(metaAnualProg, 2, RoundingMode.HALF_UP);
        }

        // Promedios Anuales
        BigDecimal promedioSimpleAnual = BigDecimal.ZERO;
        if (!valoresMensualesAnual.isEmpty()) {
            BigDecimal sumaMeses = valoresMensualesAnual.stream().reduce(BigDecimal.ZERO, BigDecimal::add);
            promedioSimpleAnual = sumaMeses.divide(BigDecimal.valueOf(valoresMensualesAnual.size()), 2, RoundingMode.HALF_UP);
        }
        BigDecimal promedioPonderadoAnual = avanceAnual.divide(BigDecimal.valueOf(12), 2, RoundingMode.HALF_UP);

        // Promedios por Cuatrienio
        BigDecimal promedioSimpleCuatrienio = BigDecimal.ZERO;
        if (!valoresMensualesCuatrienio.isEmpty()) {
            BigDecimal sumaCuatrienio = valoresMensualesCuatrienio.stream().reduce(BigDecimal.ZERO, BigDecimal::add);
            promedioSimpleCuatrienio = sumaCuatrienio.divide(BigDecimal.valueOf(valoresMensualesCuatrienio.size()), 2, RoundingMode.HALF_UP);
        }
        // Ponderado cuatrienio (dividido entre los 4 años del periodo PDD)
        BigDecimal promedioPonderadoCuatrienio = totalAvancesCuatrienio.divide(BigDecimal.valueOf(4), 2, RoundingMode.HALF_UP);

        MetaEstrategicoResumenDTO dto = new MetaEstrategicoResumenDTO();
        dto.setMetaCuatrienio(metaCuatrienio);
        dto.setMetaAnualProgramada(metaAnualProg);
        dto.setLineaBaseOriginal(lineaBase);
        dto.setAcumuladoAnterior(acumuladoAnterior);
        dto.setPuntoPartidaAnual(puntoPartidaAnual);
        dto.setAvanceAnual(avanceAnual);
        dto.setAcumuladoAnual(acumuladoAnual);
        dto.setAcumuladoGeneral(acumuladoGeneral);
        dto.setPorcentajeCuatrienio(porcentajeCuatrienio);
        dto.setPorcentajeAnual(porcentajeAnual);
        dto.setPromedioSimpleAnual(promedioSimpleAnual);
        dto.setPromedioPonderadoAnual(promedioPonderadoAnual);
        dto.setPromedioSimpleCuatrienio(promedioSimpleCuatrienio);
        dto.setPromedioPonderadoCuatrienio(promedioPonderadoCuatrienio);
        dto.setTrimestre1(t1);
        dto.setTrimestre2(t2);
        dto.setTrimestre3(t3);
        dto.setTrimestre4(t4);
        dto.setNoProgramada(esNoProgramada);

        List<AvanceMeta> avancesDelAnio = allAvances.stream()
            .filter(av -> vigenciaSeleccionada.equals(av.getVigencia()))
            .sorted(Comparator.comparing(AvanceMeta::getMes, Comparator.nullsLast(Comparator.naturalOrder())))
            .collect(Collectors.toList());
        dto.setAvancesVigencia(avancesDelAnio);

        return dto;
    }

    @Transactional
    public void guardarMetaAnual(Long metaProductoId, Integer vigencia, BigDecimal valorProgramado, boolean noProgramada) {
        MetaProducto meta = obtenerMetaProductoPorId(metaProductoId);
        MetaAnual metaAnual = metaAnualRepository.findByMetaProductoIdAndVigencia(metaProductoId, vigencia)
                .orElseGet(() -> new MetaAnual(meta, vigencia, BigDecimal.ZERO));

        metaAnual.setNoProgramada(noProgramada);
        if (!noProgramada) {
            metaAnual.setValorProgramado(valorProgramado != null ? valorProgramado : BigDecimal.ZERO);
        }
        metaAnualRepository.save(metaAnual);
    }

    @Transactional
    public AvanceActividad registrarAvanceActividad(Long actividadId, Integer mes, Integer vigencia, BigDecimal avanceFisico, String observaciones) {
        Actividad actividad = actividadRepository.findById(actividadId)
                .orElseThrow(() -> new EntityNotFoundException("Actividad no encontrada con ID: " + actividadId));

        AvanceActividad avance = avanceActividadRepository.findByActividadIdAndVigenciaAndMes(actividadId, vigencia, mes)
                .orElseGet(() -> {
                    AvanceActividad nuevo = new AvanceActividad();
                    nuevo.setActividad(actividad);
                    return nuevo;
                });

        avance.setVigencia(vigencia);
        avance.setMes(mes);
        avance.setAvanceFisico(avanceFisico);
        avance.setObservaciones(observaciones);
        avance.setFechaReporte(LocalDateTime.now());

        return avanceActividadRepository.save(avance);
    }

    //barras de progreso
    @Transactional(readOnly = true)
    public List<ActividadResumenDTO> obtenerResumenActividadesProyecto(Long proyectoId, Integer vigenciaSeleccionada) {
        List<Actividad> actividades = actividadRepository.findByProyectoId(proyectoId);
        List<ActividadResumenDTO> resumenes = new ArrayList<>();

        for (Actividad act : actividades) {
            BigDecimal metaCuatrienio = act.getMetaCuatrienio() != null ? act.getMetaCuatrienio() : BigDecimal.ZERO;
            
            Optional<ActividadMetaAnual> actMetaAnualOpt = actividadMetaAnualRepository
                .findByActividadIdAndVigencia(act.getId(), vigenciaSeleccionada);

            boolean esNoProgramada = actMetaAnualOpt.map(ActividadMetaAnual::isNoProgramada).orElse(false);
                BigDecimal metaAnualProg = (!esNoProgramada && actMetaAnualOpt.isPresent())
                    ? actMetaAnualOpt.get().getValorProgramado()
                    : BigDecimal.ZERO;

            /*
            // Meta anual programada para la actividad en la vigencia seleccionada
            BigDecimal metaAnualProg = actividadMetaAnualRepository.findByActividadIdAndVigencia(act.getId(), vigenciaSeleccionada)
                    .map(ActividadMetaAnual::getValorProgramado)
                    .orElse(BigDecimal.ZERO);
            */
            List<AvanceActividad> allAvances = act.getAvances() != null ? act.getAvances() : new ArrayList<>();

            BigDecimal acumuladoAnterior = BigDecimal.ZERO;
            BigDecimal avanceAnual = BigDecimal.ZERO;
            
            BigDecimal t1 = BigDecimal.ZERO;
            BigDecimal t2 = BigDecimal.ZERO;
            BigDecimal t3 = BigDecimal.ZERO;
            BigDecimal t4 = BigDecimal.ZERO;

            List<BigDecimal> valoresMensualesAnual = new ArrayList<>();

            for (AvanceActividad av : allAvances) {
                BigDecimal val = av.getAvanceFisico() != null ? av.getAvanceFisico() : BigDecimal.ZERO;

                if (av.getVigencia() < vigenciaSeleccionada) {
                    acumuladoAnterior = acumuladoAnterior.add(val);
                } else if (av.getVigencia().equals(vigenciaSeleccionada)) {
                    avanceAnual = avanceAnual.add(val);
                    
                    Integer mes = av.getMes();
                    if (mes != null) {
                        if (mes >= 1 && mes <= 3) t1 = t1.add(val);
                        else if (mes >= 4 && mes <= 6) t2 = t2.add(val);
                        else if (mes >= 7 && mes <= 9) t3 = t3.add(val);
                        else if (mes >= 10 && mes <= 12) t4 = t4.add(val);
                    }
                    valoresMensualesAnual.add(val);
                }
            }

            BigDecimal puntoPartidaAnual = acumuladoAnterior;
            BigDecimal acumuladoAnual = puntoPartidaAnual.add(avanceAnual);

            BigDecimal totalAvancesCuatrienio = allAvances.stream()
                    .map(a -> a.getAvanceFisico() != null ? a.getAvanceFisico() : BigDecimal.ZERO)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            BigDecimal acumuladoGeneral = totalAvancesCuatrienio;

            // Porcentajes de cumplimiento
            BigDecimal porcentajeAnual = BigDecimal.ZERO;
            if (metaAnualProg.compareTo(BigDecimal.ZERO) > 0) {
                porcentajeAnual = avanceAnual.multiply(BigDecimal.valueOf(100))
                        .divide(metaAnualProg, 2, RoundingMode.HALF_UP);
            }

            BigDecimal porcentajeCuatrienio = BigDecimal.ZERO;
            if (metaCuatrienio.compareTo(BigDecimal.ZERO) > 0) {
                porcentajeCuatrienio = acumuladoGeneral.multiply(BigDecimal.valueOf(100))
                        .divide(metaCuatrienio, 2, RoundingMode.HALF_UP);
            }

            // Porcentaje simple de avance al año (promedio de los meses reportados)
            BigDecimal porcentajeSimpleAnual = BigDecimal.ZERO;
            if (!valoresMensualesAnual.isEmpty()) {
                BigDecimal sumaMeses = valoresMensualesAnual.stream().reduce(BigDecimal.ZERO, BigDecimal::add);
                porcentajeSimpleAnual = sumaMeses.divide(BigDecimal.valueOf(valoresMensualesAnual.size()), 2, RoundingMode.HALF_UP);
            }

            ActividadResumenDTO dto = new ActividadResumenDTO();
            dto.setId(act.getId());
            dto.setNombre(act.getNombre());
            dto.setDescripcion(act.getDescripcion());
            dto.setMetaCuatrienio(metaCuatrienio);
            dto.setMetaAnualProgramada(metaAnualProg);
            dto.setPuntoPartidaAnual(puntoPartidaAnual);
            dto.setAvanceAnual(avanceAnual);
            dto.setAcumuladoAnual(acumuladoAnual);
            dto.setAcumuladoGeneral(acumuladoGeneral);
            dto.setUnidadMedida(act.getUnidadMedida() != null ? act.getUnidadMedida() : "Unidades");
            dto.setPorcentajeAnual(porcentajeAnual);
            dto.setPorcentajeCuatrienio(porcentajeCuatrienio);
            dto.setPorcentajeSimpleAnual(porcentajeSimpleAnual);
            dto.setFechaInicio(act.getFechaInicio());
            dto.setFechaCierre(act.getFechaCierre());
            dto.setTrimestre1(t1);
            dto.setTrimestre2(t2);
            dto.setTrimestre3(t3);
            dto.setTrimestre4(t4);
            dto.setNoProgramada(esNoProgramada);
            dto.setAvances(allAvances.stream()
                .filter(a -> vigenciaSeleccionada.equals(a.getVigencia()))
                .sorted(Comparator.comparing(AvanceActividad::getMes,Comparator.nullsLast(Comparator.naturalOrder())))
                .collect(Collectors.toList()));

            resumenes.add(dto);
        }

        return resumenes;
    }

    @Transactional
    public void guardarActividadMetaAnual(Long actividadId, Integer vigencia, BigDecimal valorProgramado, boolean noProgramada) {
        Actividad act = actividadRepository.findById(actividadId)
                .orElseThrow(() -> new EntityNotFoundException("Actividad no encontrada"));
        ActividadMetaAnual metaAnual = actividadMetaAnualRepository.findByActividadIdAndVigencia(actividadId, vigencia)
                .orElseGet(() -> new ActividadMetaAnual(act, vigencia, BigDecimal.ZERO));

        metaAnual.setNoProgramada(noProgramada);
        if (!noProgramada) {
            metaAnual.setValorProgramado(valorProgramado != null ? valorProgramado : BigDecimal.ZERO);
        }
        actividadMetaAnualRepository.save(metaAnual);
    }

    //nuevo
    /*
    @Transactional(readOnly = true)
    public ReporteTrimestralProyectoFormDTO obtenerFormularioReporteProyecto(Long proyectoId, Integer vigencia, Integer trimestre) {
        Proyecto proyecto = proyectoRepository.findById(proyectoId)
                .orElseThrow(() -> new EntityNotFoundException("Proyecto no encontrado con ID: " + proyectoId));

        ReporteTrimestralProyectoFormDTO form = new ReporteTrimestralProyectoFormDTO();
        form.setProyectoId(proyectoId);
        form.setVigencia(vigencia);
        form.setTrimestre(trimestre);

        if (proyecto.getMetaProducto() != null) {
            form.setMetaProductoId(proyecto.getMetaProducto().getId());
        }

        List<Actividad> actividades = actividadRepository.findByProyectoId(proyectoId);
        List<AvanceActividad> avancesExistentes = avanceActividadRepository
                .findByActividadProyectoIdAndVigenciaAndTrimestre(proyectoId, vigencia, trimestre);

        Map<Long, AvanceActividad> mapaAvances = avancesExistentes.stream()
                .collect(Collectors.toMap(a -> a.getActividad().getId(), a -> a));

        List<ActividadAvanceDTO> actividadesDTO = actividades.stream().map(act -> {
            AvanceActividad av = mapaAvances.get(act.getId());
            ActividadAvanceDTO dto = new ActividadAvanceDTO();
            dto.setActividadId(act.getId());
            dto.setNombre(act.getNombre());
            dto.setDescripcion(act.getDescripcion());
            if (av != null) {
                dto.setAvanceFisico(av.getAvanceFisico());
                dto.setObservaciones(av.getObservaciones());
            }
            return dto;
        }).collect(Collectors.toList());

        form.setActividades(actividadesDTO);
        return form;
    }
    */
    //
}