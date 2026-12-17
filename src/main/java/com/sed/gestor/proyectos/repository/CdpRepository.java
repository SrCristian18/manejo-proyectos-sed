package com.sed.gestor.proyectos.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.sed.gestor.proyectos.model.Cdp;

@Repository 
public interface CdpRepository extends JpaRepository<Cdp, Long>{
    List<Cdp> findByActividadIdOrderByFechaExpedicionDescIdDesc(Long actividadId);
    Optional<Cdp> findByNumeroCdpAndVigencia(String numeroCdp, Integer vigencia);
    boolean existsByNumeroCdpAndVigencia(String numeroCdp, Integer vigencia);
    
}
