package com.firstdesk.activos_api.repository;

import com.firstdesk.activos_api.dto.ActivoDTO;
import com.firstdesk.activos_api.dto.EstadisticasDTO.ResumenGrupoDTO;
import com.firstdesk.activos_api.model.Activo;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

@Repository
public interface ActivoRepository extends JpaRepository<Activo, Long> {

    boolean existsByCodigoPatrimonialIgnoreCase(String codigoPatrimonial);

    boolean existsByCodigoPatrimonialIgnoreCaseAndIdNot(String codigoPatrimonial, Long id);

    long countByCategoriaId(Long categoriaId);

    long countByAreaId(Long areaId);

    long countByEstado(String estado);

    /**
     * Consulta optimizada con Proyección DTO + INNER JOIN + Filtros indexados + Paginación.
     * Evita SELECT *, evita el problema N+1 y limita las filas devueltas mediante Pageable.
     */
    @Query(
        value = """
            SELECT new com.firstdesk.activos_api.dto.ActivoDTO(
                a.id, a.codigoPatrimonial, a.equipo, a.marca, a.numeroSerie,
                a.estado, a.costoUsd, a.fechaAdquisicion,
                c.id, c.nombre, ar.id, ar.nombre, a.observaciones,
                CASE WHEN EXISTS (
                    SELECT 1 FROM SolicitudPrestamo s
                    WHERE s.activo.id = a.id AND s.estado = 'Pendiente'
                ) THEN true ELSE false END
            )
            FROM Activo a
            INNER JOIN a.categoria c
            INNER JOIN a.area ar
            WHERE (:estado IS NULL OR a.estado = :estado)
              AND (:categoriaId IS NULL OR c.id = :categoriaId)
              AND (:areaId IS NULL OR ar.id = :areaId)
              AND (:patron IS NULL OR LOWER(a.equipo) LIKE :patron OR LOWER(a.codigoPatrimonial) LIKE :patron)
              AND (:soloLibres = false OR (
                    a.estado = 'Disponible'
                    AND NOT EXISTS (
                        SELECT 1 FROM SolicitudPrestamo s2
                        WHERE s2.activo.id = a.id AND s2.estado IN ('Pendiente', 'Aprobada')
                    )
              ))
            """,
        countQuery = """
            SELECT COUNT(a.id)
            FROM Activo a
            WHERE (:estado IS NULL OR a.estado = :estado)
              AND (:categoriaId IS NULL OR a.categoria.id = :categoriaId)
              AND (:areaId IS NULL OR a.area.id = :areaId)
              AND (:patron IS NULL OR LOWER(a.equipo) LIKE :patron OR LOWER(a.codigoPatrimonial) LIKE :patron)
              AND (:soloLibres = false OR (
                    a.estado = 'Disponible'
                    AND NOT EXISTS (
                        SELECT 1 FROM SolicitudPrestamo s2
                        WHERE s2.activo.id = a.id AND s2.estado IN ('Pendiente', 'Aprobada')
                    )
              ))
            """
    )
    Page<ActivoDTO> buscarOptimizado(
        @Param("estado") String estado,
        @Param("categoriaId") Long categoriaId,
        @Param("areaId") Long areaId,
        @Param("patron") String patron,
        @Param("soloLibres") boolean soloLibres,
        Pageable pageable
    );

    @EntityGraph(attributePaths = {"categoria", "area"})
    Optional<Activo> findDetalleById(Long id);

    @Query("""
        SELECT new com.firstdesk.activos_api.dto.ActivoDTO(
            a.id, a.codigoPatrimonial, a.equipo, a.marca, a.numeroSerie,
            a.estado, a.costoUsd, a.fechaAdquisicion,
            c.id, c.nombre, ar.id, ar.nombre, a.observaciones,
            CASE WHEN EXISTS (
                SELECT 1 FROM SolicitudPrestamo s
                WHERE s.activo.id = a.id AND s.estado = 'Pendiente'
            ) THEN true ELSE false END
        )
        FROM Activo a
        INNER JOIN a.categoria c
        INNER JOIN a.area ar
        WHERE a.id = :id
        """)
    Optional<ActivoDTO> findDtoById(@Param("id") Long id);

    @Query("SELECT COALESCE(SUM(a.costoUsd), 0) FROM Activo a")
    BigDecimal sumarInversionTotal();

    @Query("""
        SELECT new com.firstdesk.activos_api.dto.EstadisticasDTO$ResumenGrupoDTO(
            c.nombre, COUNT(a.id), COALESCE(SUM(a.costoUsd), 0)
        )
        FROM Activo a
        INNER JOIN a.categoria c
        GROUP BY c.nombre
        ORDER BY COUNT(a.id) DESC
        """)
    List<ResumenGrupoDTO> resumenPorCategoria();

    @Query("""
        SELECT new com.firstdesk.activos_api.dto.EstadisticasDTO$ResumenGrupoDTO(
            ar.nombre, COUNT(a.id), COALESCE(SUM(a.costoUsd), 0)
        )
        FROM Activo a
        INNER JOIN a.area ar
        GROUP BY ar.nombre
        ORDER BY COUNT(a.id) DESC
        """)
    List<ResumenGrupoDTO> resumenPorArea();

    @Query("SELECT DISTINCT a.marca FROM Activo a ORDER BY a.marca ASC")
    List<String> listarMarcasDistintas();

    @Query("SELECT a.codigoPatrimonial FROM Activo a")
    List<String> listarCodigosPatrimoniales();

    @Query("""
        SELECT new com.firstdesk.activos_api.dto.SugerenciasCatalogoDTO$PlantillaEquipoDTO(
            a.equipo, a.marca, c.id, ar.id, a.costoUsd, a.observaciones
        )
        FROM Activo a
        INNER JOIN a.categoria c
        INNER JOIN a.area ar
        ORDER BY a.id DESC
        """)
    List<com.firstdesk.activos_api.dto.SugerenciasCatalogoDTO.PlantillaEquipoDTO> listarPlantillasEquipos();
}
