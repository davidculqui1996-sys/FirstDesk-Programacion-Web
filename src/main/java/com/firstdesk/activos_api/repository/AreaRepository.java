package com.firstdesk.activos_api.repository;

import com.firstdesk.activos_api.dto.AreaDTO;
import com.firstdesk.activos_api.model.Area;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface AreaRepository extends JpaRepository<Area, Long> {

    boolean existsByNombreIgnoreCase(String nombre);

    boolean existsByNombreIgnoreCaseAndIdNot(String nombre, Long id);

    @Query("""
        SELECT new com.firstdesk.activos_api.dto.AreaDTO(
            ar.id, ar.nombre, ar.ubicacion, ar.responsable, ar.creadoEn, COUNT(a.id)
        )
        FROM Area ar
        LEFT JOIN Activo a ON a.area.id = ar.id
        GROUP BY ar.id, ar.nombre, ar.ubicacion, ar.responsable, ar.creadoEn
        ORDER BY ar.nombre ASC
        """)
    List<AreaDTO> listarConConteoActivos();
}
