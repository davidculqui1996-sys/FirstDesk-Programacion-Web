package com.firstdesk.activos_api.repository;

import com.firstdesk.activos_api.model.AuditoriaSeguridad;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * Repositorio JPA para la bitácora de auditoría de seguridad (principio de No Repudio).
 */
@Repository
public interface AuditoriaSeguridadRepository extends JpaRepository<AuditoriaSeguridad, Long> {

    List<AuditoriaSeguridad> findTop50ByOrderByFechaHoraDesc();

    long countByEvento(String evento);
}
