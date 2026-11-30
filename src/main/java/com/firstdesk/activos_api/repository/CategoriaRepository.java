package com.firstdesk.activos_api.repository;

import com.firstdesk.activos_api.dto.CategoriaDTO;
import com.firstdesk.activos_api.model.Categoria;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface CategoriaRepository extends JpaRepository<Categoria, Long> {

    boolean existsByNombreIgnoreCase(String nombre);

    boolean existsByNombreIgnoreCaseAndIdNot(String nombre, Long id);

    @Query("""
        SELECT new com.firstdesk.activos_api.dto.CategoriaDTO(
            c.id, c.nombre, c.descripcion, c.activo, c.creadoEn, COUNT(a.id)
        )
        FROM Categoria c
        LEFT JOIN Activo a ON a.categoria.id = c.id
        GROUP BY c.id, c.nombre, c.descripcion, c.activo, c.creadoEn
        ORDER BY c.nombre ASC
        """)
    List<CategoriaDTO> listarConConteoActivos();
}
