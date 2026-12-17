package com.sed.gestor.proyectos.service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.sed.gestor.proyectos.dto.ExpedirCdpRequest;
import com.sed.gestor.proyectos.dto.RegistrarRpRequest;
import com.sed.gestor.proyectos.exception.PresupuestoInsuficienteException;
import com.sed.gestor.proyectos.model.Actividad;
import com.sed.gestor.proyectos.model.Cdp;
import com.sed.gestor.proyectos.model.CdpRubro;
import com.sed.gestor.proyectos.model.DetalleMovimiento;
import com.sed.gestor.proyectos.model.MovimientoPresupuestal;
import com.sed.gestor.proyectos.model.Rp;
import com.sed.gestor.proyectos.model.RpRubro;
import com.sed.gestor.proyectos.model.RubroGasto;
import com.sed.gestor.proyectos.model.enums.EstadoCdp;
import com.sed.gestor.proyectos.model.enums.EstadoRp;
import com.sed.gestor.proyectos.model.enums.FuenteFinanciacion;
import com.sed.gestor.proyectos.model.enums.TipoMovimiento;
import com.sed.gestor.proyectos.repository.ActividadRepository;
import com.sed.gestor.proyectos.repository.CdpRepository;
import com.sed.gestor.proyectos.repository.DetalleMovimientoRepository;
import com.sed.gestor.proyectos.repository.MovimientoPresupuestalRepository;
import com.sed.gestor.proyectos.repository.RpRepository;
import com.sed.gestor.proyectos.repository.RubroGastoRepository;

@Service
public class CdpRpService {

    private final CdpRepository cdpRepository;
    private final RpRepository rpRepository;
    private final ActividadRepository actividadRepository;
    private final RubroGastoRepository rubroGastoRepository;
    private final MovimientoPresupuestalRepository movimientoRepository;
    private final DetalleMovimientoRepository detalleRepository;
    private final PresupuestoService presupuestoService;

    public CdpRpService(CdpRepository cdpRepository,
                        RpRepository rpRepository,
                        ActividadRepository actividadRepository,
                        RubroGastoRepository rubroGastoRepository,
                        MovimientoPresupuestalRepository movimientoRepository,
                        DetalleMovimientoRepository detalleRepository,
                        PresupuestoService presupuestoService) {
        this.cdpRepository = cdpRepository;
        this.rpRepository = rpRepository;
        this.actividadRepository = actividadRepository;
        this.rubroGastoRepository = rubroGastoRepository;
        this.movimientoRepository = movimientoRepository;
        this.detalleRepository = detalleRepository;
        this.presupuestoService = presupuestoService;
    }

    @Transactional(readOnly = true)
    public List<Cdp> listarCdpsPorActividad(Long actividadId) {
        return cdpRepository.findByActividadIdOrderByFechaExpedicionDescIdDesc(actividadId);
    }

    /**
     * Expide un CDP que puede afectar uno o varios rubros (o fuentes generales) de la actividad
     * y registra automáticamente la reserva en el libro mayor presupuestal.
     */
@Transactional
    public Cdp expedirCdp(Long actividadId,
                          Integer vigencia,
                          String numeroCdp,
                          LocalDate fechaExpedicion,
                          String objeto,
                          List<ExpedirCdpRequest.LineaCdpDTO> lineasRubro) {

        if (numeroCdp == null || numeroCdp.isBlank()) {
            throw new IllegalArgumentException("El número de CDP es obligatorio.");
        }
        if (cdpRepository.existsByNumeroCdpAndVigencia(numeroCdp.trim(), vigencia)) {
            throw new IllegalArgumentException("Ya existe el CDP " + numeroCdp + " en la vigencia " + vigencia + ".");
        }
        if (lineasRubro == null || lineasRubro.isEmpty()) {
            throw new IllegalArgumentException("Debe incluir al menos un rubro o fuente con valor mayor a cero.");
        }

        Actividad actividad = actividadRepository.findById(actividadId)
                .orElseThrow(() -> new IllegalArgumentException("Actividad no encontrada."));

        Cdp cdp = new Cdp();
        cdp.setNumeroCdp(numeroCdp.trim());
        cdp.setVigencia(vigencia);
        cdp.setFechaExpedicion(fechaExpedicion != null ? fechaExpedicion : LocalDate.now());
        cdp.setFechaRegistro(LocalDateTime.now());
        cdp.setObjeto(objeto != null && !objeto.isBlank() ? objeto.trim() : "Reserva presupuestal " + numeroCdp);
        cdp.setEstado(EstadoCdp.EXPEDIDO);
        cdp.setActividad(actividad);

        MovimientoPresupuestal movimiento = new MovimientoPresupuestal();
        movimiento.setProyecto(actividad.getProyecto());
        movimiento.setTipoMovimiento(TipoMovimiento.EJECUCION_CDP_RP);
        movimiento.setNumeroDecreto(cdp.getNumeroCdp());
        movimiento.setFechaDecreto(cdp.getFechaExpedicion());
        movimiento.setFechaRegistro(LocalDateTime.now());
        movimiento.setObservaciones("[EXPEDICIÓN CDP] " + cdp.getObjeto());

        for (ExpedirCdpRequest.LineaCdpDTO item : lineasRubro) {
            BigDecimal valor = item.getValor();
            if (valor == null || valor.compareTo(BigDecimal.ZERO) <= 0) {
                continue;
            }

            Long rubroId = item.getRubroId();

            CdpRubro cdpRubro = new CdpRubro();
            cdpRubro.setValorInicial(valor);
            cdpRubro.setValorLiberado(BigDecimal.ZERO);

            DetalleMovimiento asiento = new DetalleMovimiento();
            asiento.setActividad(actividad);
            asiento.setMonto(valor.negate());
            asiento.setNumeroCdp(cdp.getNumeroCdp());

            if (rubroId != null) {
                RubroGasto rubro = rubroGastoRepository.findById(rubroId)
                        .orElseThrow(() -> new IllegalArgumentException("Rubro no encontrado."));

                BigDecimal ejecutadoRubro = detalleRepository
                        .sumarMontoPorRubroYTipo(rubro.getId(), TipoMovimiento.EJECUCION_CDP_RP).abs();
                BigDecimal disponibleRubro = rubro.getMontoAsignado().subtract(ejecutadoRubro);

                if (disponibleRubro.compareTo(valor) < 0) {
                    throw new PresupuestoInsuficienteException(
                            String.format("Saldo insuficiente en el rubro '%s'. Disponible: $%,.2f, Solicitado: $%,.2f",
                                    rubro.getConcepto(), disponibleRubro, valor));
                }

                cdpRubro.setRubro(rubro);
                cdpRubro.setFuente(rubro.getFuente());
                asiento.setRubro(rubro);
                asiento.setFuente(rubro.getFuente());
            } else {
                FuenteFinanciacion fuente = item.getFuente();
                BigDecimal disponibleFuente = presupuestoService.obtenerSaldoDisponible(actividadId, fuente);

                if (disponibleFuente.compareTo(valor) < 0) {
                    throw new PresupuestoInsuficienteException(
                            String.format("Saldo insuficiente en fuente %s. Disponible: $%,.2f, Solicitado: $%,.2f",
                                    fuente.getEtiqueta(), disponibleFuente, valor));
                }

                cdpRubro.setFuente(fuente);
                asiento.setFuente(fuente);
            }

            cdp.addDetalleRubro(cdpRubro);
            movimiento.addDetalle(asiento);
        }

        if (cdp.getDetallesRubro().isEmpty()) {
            throw new IllegalArgumentException("Debe ingresar al menos un monto mayor a cero.");
        }

        Cdp cdpGuardado = cdpRepository.save(cdp);
        movimiento.getDetalles().forEach(d -> d.setCdp(cdpGuardado));
        movimientoRepository.save(movimiento);

        return cdpGuardado;
    }

    /**
     * Registra un RP (contrato / compromiso definitivo) respaldado en un CDP existente.
     */
@Transactional
    public Rp registrarRp(Long cdpId,
                          String numeroRp,
                          LocalDate fechaRp,
                          String numeroContrato,
                          String nitTercero,
                          String nombreTercero,
                          String objeto,
                          List<RegistrarRpRequest.LineaRpDTO> lineasConsumo) {

        Cdp cdp = cdpRepository.findById(cdpId)
                .orElseThrow(() -> new IllegalArgumentException("CDP no encontrado."));

        if (cdp.getEstado() == EstadoCdp.ANULADO || cdp.getEstado() == EstadoCdp.LIBERADO) {
            throw new IllegalArgumentException("No se pueden registrar RPs sobre un CDP anulado o liberado.");
        }
        if (numeroRp == null || numeroRp.isBlank()) {
            throw new IllegalArgumentException("El número de RP es obligatorio.");
        }
        if (nombreTercero == null || nombreTercero.isBlank()) {
            throw new IllegalArgumentException("El nombre del contratista o tercero es obligatorio.");
        }
        if (rpRepository.existsByNumeroRpAndCdpVigencia(numeroRp.trim(), cdp.getVigencia())) {
            throw new IllegalArgumentException("Ya existe el RP " + numeroRp + " en la vigencia " + cdp.getVigencia() + ".");
        }

        Rp rp = new Rp();
        rp.setNumeroRp(numeroRp.trim());
        rp.setFechaRp(fechaRp != null ? fechaRp : LocalDate.now());
        rp.setFechaRegistro(LocalDateTime.now());
        rp.setNumeroContrato(numeroContrato);
        rp.setNitTercero(nitTercero);
        rp.setNombreTercero(nombreTercero.trim());
        rp.setObjeto(objeto != null && !objeto.isBlank() ? objeto.trim() : cdp.getObjeto());
        rp.setEstado(EstadoRp.VIGENTE);
        rp.setCdp(cdp);

        for (RegistrarRpRequest.LineaRpDTO linea : lineasConsumo) {
            BigDecimal valorComprometido = linea.getValor();
            if (valorComprometido == null || valorComprometido.compareTo(BigDecimal.ZERO) <= 0) {
                continue;
            }

            Long cdpRubroId = linea.getCdpRubroId();
            CdpRubro cdpRubro = cdp.getDetallesRubro().stream()
                    .filter(cr -> cr.getId().equals(cdpRubroId))
                    .findFirst()
                    .orElseThrow(() -> new IllegalArgumentException("Línea de rubro del CDP no encontrada."));

            BigDecimal disponibleCdpRubro = cdpRubro.getSaldoDisponibleParaRp();
            if (disponibleCdpRubro.compareTo(valorComprometido) < 0) {
                String nombreRubro = cdpRubro.getRubro() != null
                        ? cdpRubro.getRubro().getConcepto()
                        : cdpRubro.getFuente().getEtiqueta();
                throw new PresupuestoInsuficienteException(
                        String.format("El RP excede el saldo disponible del CDP en '%s'. Disponible en CDP: $%,.2f, Solicitado: $%,.2f",
                                nombreRubro, disponibleCdpRubro, valorComprometido));
            }

            RpRubro rpRubro = new RpRubro();
            rpRubro.setCdpRubro(cdpRubro);
            rpRubro.setValorComprometido(valorComprometido);
            rpRubro.setValorLiberado(BigDecimal.ZERO);

            rp.addDetalleRubro(rpRubro);
            cdpRubro.getConsumosRp().add(rpRubro);
        }

        if (rp.getDetallesRubro().isEmpty()) {
            throw new IllegalArgumentException("Debe comprometer un valor mayor a cero en al menos un rubro del CDP.");
        }

        cdp.getRegistrosPresupuestales().add(rp);
        cdp.recalcularEstado();
        cdpRepository.save(cdp);

        return rp;
    }

    /**
     * Libera saldo no comprometido de un CDP y lo reintegra automáticamente al rubro y a la actividad.
     */
    @Transactional
    public Cdp liberarSaldoCdp(Long cdpId, Long cdpRubroId, BigDecimal valorALiberar, String motivo) {
        if (valorALiberar == null || valorALiberar.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("El valor a liberar debe ser mayor a cero.");
        }

        Cdp cdp = cdpRepository.findById(cdpId)
                .orElseThrow(() -> new IllegalArgumentException("CDP no encontrado."));

        CdpRubro cdpRubro = cdp.getDetallesRubro().stream()
                .filter(cr -> cr.getId().equals(cdpRubroId))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Detalle de rubro del CDP no encontrado."));

        BigDecimal maxLiberable = cdpRubro.getSaldoDisponibleParaRp();
        if (valorALiberar.compareTo(maxLiberable) > 0) {
            throw new IllegalArgumentException(
                    String.format("Solo puede liberar hasta $%,.2f (saldo libre sin RP en este CDP).", maxLiberable));
        }

        cdpRubro.setValorLiberado(cdpRubro.getValorLiberado().add(valorALiberar));
        cdp.recalcularEstado();
        cdpRepository.save(cdp);

        // Asiento positivo de reintegro en el libro mayor para restaurar saldo disponible en rubro/fuente
        MovimientoPresupuestal movReintegro = new MovimientoPresupuestal();
        movReintegro.setProyecto(cdp.getActividad().getProyecto());
        movReintegro.setTipoMovimiento(TipoMovimiento.EJECUCION_CDP_RP);
        movReintegro.setNumeroDecreto(cdp.getNumeroCdp());
        movReintegro.setFechaDecreto(LocalDate.now());
        movReintegro.setFechaRegistro(LocalDateTime.now());
        movReintegro.setObservaciones("[LIBERACIÓN SALDO CDP " + cdp.getNumeroCdp() + "] " + (motivo != null ? motivo : ""));

        DetalleMovimiento asientoReintegro = new DetalleMovimiento();
        asientoReintegro.setActividad(cdp.getActividad());
        asientoReintegro.setRubro(cdpRubro.getRubro());
        asientoReintegro.setFuente(cdpRubro.getFuente());
        asientoReintegro.setMonto(valorALiberar.abs()); // Positivo: resta del total ejecutado
        asientoReintegro.setCdp(cdp);
        asientoReintegro.setNumeroCdp(cdp.getNumeroCdp());

        movReintegro.addDetalle(asientoReintegro);
        movimientoRepository.save(movReintegro);

        return cdp;
    }
}