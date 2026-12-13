package com.firstdesk.activos_api.repository;

import com.firstdesk.activos_api.dto.SolicitudDTO;
import com.firstdesk.activos_api.model.SolicitudPrestamo;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

/**
 * Repositorio JPA para solicitudes de préstamo solidario con proyecciones DTO
 * que evitan el problema N+1 y nunca exponen credenciales de usuario.
 */
@Repository
public interface SolicitudPrestamoRepository extends JpaRepository<SolicitudPrestamo, Long> {

    long countByEstado(String estado);

    boolean existsByActivoId(Long activoId);

    boolean existsByActivoIdAndEstadoIn(Long activoId, Collection<String> estados);

    boolean existsByUsuarioIdAndActivoCategoriaIdAndEstadoIn(
        Long usuarioId,
        Long categoriaId,
        Collection<String> estados
    );

    long countByUsuarioIdAndEstadoIn(Long usuarioId, Collection<String> estados);

    @EntityGraph(attributePaths = {"activo", "activo.area", "activo.categoria", "usuario"})
    Optional<SolicitudPrestamo> findDetalleById(Long id);

    @Query("""
        SELECT new com.firstdesk.activos_api.dto.SolicitudDTO(
            s.id, a.id, a.codigoPatrimonial, a.equipo, ar.nombre,
            u.id, u.username, u.nombreCompleto,
            s.institucionEducativa, s.distrito, s.motivo,
            s.estado, s.fechaSolicitud, s.fechaDevolucionEstimada,
            s.observacionGestion, s.creadoEn
        )
        FROM SolicitudPrestamo s
        INNER JOIN s.activo a
        INNER JOIN a.area ar
        INNER JOIN s.usuario u
        WHERE (:estado IS NULL OR s.estado = :estado)
        ORDER BY s.id DESC
        """)
    List<SolicitudDTO> listarTodasDto(@Param("estado") String estado);

    @Query("""
        SELECT new com.firstdesk.activos_api.dto.SolicitudDTO(
            s.id, a.id, a.codigoPatrimonial, a.equipo, ar.nombre,
            u.id, u.username, u.nombreCompleto,
            s.institucionEducativa, s.distrito, s.motivo,
            s.estado, s.fechaSolicitud, s.fechaDevolucionEstimada,
            s.observacionGestion, s.creadoEn
        )
        FROM SolicitudPrestamo s
        INNER JOIN s.activo a
        INNER JOIN a.area ar
        INNER JOIN s.usuario u
        WHERE u.id = :usuarioId
          AND (:estado IS NULL OR s.estado = :estado)
        ORDER BY s.id DESC
        """)
    List<SolicitudDTO> listarPorUsuarioDto(@Param("usuarioId") Long usuarioId, @Param("estado") String estado);

    @Query("""
        SELECT new com.firstdesk.activos_api.dto.SolicitudDTO(
            s.id, a.id, a.codigoPatrimonial, a.equipo, ar.nombre,
            u.id, u.username, u.nombreCompleto,
            s.institucionEducativa, s.distrito, s.motivo,
            s.estado, s.fechaSolicitud, s.fechaDevolucionEstimada,
            s.observacionGestion, s.creadoEn
        )
        FROM SolicitudPrestamo s
        INNER JOIN s.activo a
        INNER JOIN a.area ar
        INNER JOIN s.usuario u
        WHERE s.id = :id
        """)
    Optional<SolicitudDTO> findDtoById(@Param("id") Long id);

    @Query("SELECT DISTINCT s.institucionEducativa FROM SolicitudPrestamo s ORDER BY s.institucionEducativa ASC")
    List<String> listarInstitucionesRegistradas();
}
