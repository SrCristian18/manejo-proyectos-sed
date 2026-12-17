package com.sed.gestor.proyectos.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.sed.gestor.proyectos.model.Rp;

@Repository 
public interface RpRepository extends JpaRepository<Rp, Long>{
    List<Rp> findByCdpIdOrderByFechaRpDescIdDesc(Long cdpId);
    boolean existsByNumeroRpAndCdpVigencia(String numeroRp, Integer vigencia);
}
