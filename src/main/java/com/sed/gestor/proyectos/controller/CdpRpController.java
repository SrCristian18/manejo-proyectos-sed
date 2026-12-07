package com.sed.gestor.proyectos.controller;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;

import com.sed.gestor.proyectos.dto.ExpedirCdpRequest;
import com.sed.gestor.proyectos.dto.LiberarCdpRequest;
import com.sed.gestor.proyectos.dto.RegistrarRpRequest;
import com.sed.gestor.proyectos.model.Actividad;
import com.sed.gestor.proyectos.model.Cdp;
import com.sed.gestor.proyectos.model.enums.FuenteFinanciacion;
import com.sed.gestor.proyectos.repository.ActividadRepository;
import com.sed.gestor.proyectos.service.CdpRpService;
import com.sed.gestor.proyectos.service.PresupuestoService;

@Controller
public class CdpRpController {

    private final CdpRpService cdpRpService;
    private final ActividadRepository actividadRepository;
    private final PresupuestoService presupuestoService;

    public CdpRpController(CdpRpService cdpRpService,
                           ActividadRepository actividadRepository,
                           PresupuestoService presupuestoService) {
        this.cdpRpService = cdpRpService;
        this.actividadRepository = actividadRepository;
        this.presupuestoService = presupuestoService;
    }

    @GetMapping("/presupuesto/actividad/{id}/cdps")
    public String verDetalleCdpsActividad(@PathVariable("id") Long actividadId,
                                          @RequestParam(value = "proyectoId", required = false) Long proyectoId,
                                          @RequestParam(value = "vigencia", defaultValue = "2026") Integer vigencia,
                                          Model model) {
        Actividad actividad = actividadRepository.findById(actividadId)
                .orElseThrow(() -> new IllegalArgumentException("Actividad no encontrada"));

        List<Cdp> cdps = cdpRpService.listarCdpsPorActividad(actividadId);

        BigDecimal totalExpedido = cdps.stream().map(Cdp::getValorExpedido).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal totalLiberado = cdps.stream().map(Cdp::getValorLiberado).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal totalVigenteCdp = cdps.stream().map(Cdp::getValorNetoVigente).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal totalComprometidoRp = cdps.stream().map(Cdp::getValorComprometidoEnRp).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal saldoPorComprometer = cdps.stream().map(Cdp::getSaldoDisponibleParaRp).reduce(BigDecimal.ZERO, BigDecimal::add);

        model.addAttribute("actividad", actividad);
        model.addAttribute("proyectoId", proyectoId != null ? proyectoId : actividad.getProyecto().getId());
        model.addAttribute("vigencia", vigencia);
        model.addAttribute("cdps", cdps);
        model.addAttribute("rubrosActividad", presupuestoService.obtenerDetalleRubrosActividad(actividadId));
        model.addAttribute("fuentes", FuenteFinanciacion.values());

        model.addAttribute("totalExpedido", totalExpedido);
        model.addAttribute("totalLiberado", totalLiberado);
        model.addAttribute("totalVigenteCdp", totalVigenteCdp);
        model.addAttribute("totalComprometidoRp", totalComprometidoRp);
        model.addAttribute("saldoPorComprometer", saldoPorComprometer);

        return "detalle-cdps";
    }

    @PostMapping("/api/presupuesto/cdps")
    @ResponseBody
    public ResponseEntity<?> crearCdp(@RequestBody ExpedirCdpRequest request) {
        try {
            LocalDate fechaExpedicion = request.getFechaExpedicion() != null
                    ? request.getFechaExpedicion() : LocalDate.now();

            Cdp creado = cdpRpService.expedirCdp(
                    request.getActividadId(),
                    request.getVigencia(),
                    request.getNumeroCdp(),
                    fechaExpedicion,
                    request.getObjeto(),
                    request.getLineas()
            );
            return ResponseEntity.status(HttpStatus.CREATED)
                    .body(Map.of("mensaje", "CDP " + creado.getNumeroCdp() + " expedido correctamente.", "id", creado.getId()));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("mensaje", e.getMessage()));
        }
    }

    @PostMapping("/api/presupuesto/cdps/{cdpId}/rps")
    @ResponseBody
    public ResponseEntity<?> crearRp(@PathVariable Long cdpId, @RequestBody RegistrarRpRequest request) {
        try {
            LocalDate fechaRp = request.getFechaRp() != null
                    ? request.getFechaRp() : LocalDate.now();

            cdpRpService.registrarRp(
                    cdpId,
                    request.getNumeroRp(),
                    fechaRp,
                    request.getNumeroContrato(),
                    request.getNitTercero(),
                    request.getNombreTercero(),
                    request.getObjeto(),
                    request.getLineas()
            );
            return ResponseEntity.status(HttpStatus.CREATED)
                    .body(Map.of("mensaje", "RP " + request.getNumeroRp() + " registrado correctamente."));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("mensaje", e.getMessage()));
        }
    }

    @PostMapping("/api/presupuesto/cdps/{cdpId}/liberar")
    @ResponseBody
    public ResponseEntity<?> liberarSaldo(@PathVariable Long cdpId, @RequestBody LiberarCdpRequest request) {
        try {
            cdpRpService.liberarSaldoCdp(
                    cdpId,
                    request.getCdpRubroId(),
                    request.getValor(),
                    request.getMotivo()
            );
            return ResponseEntity.ok(Map.of("mensaje", "Saldo liberado y reintegrado al rubro correctamente."));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("mensaje", e.getMessage()));
        }
    }
}