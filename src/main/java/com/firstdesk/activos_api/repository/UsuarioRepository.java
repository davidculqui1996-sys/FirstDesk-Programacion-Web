package com.firstdesk.activos_api.repository;

import com.firstdesk.activos_api.model.Usuario;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * Repositorio JPA para gestión y autenticación de usuarios.
 */
@Repository
public interface UsuarioRepository extends JpaRepository<Usuario, Long> {

    Optional<Usuario> findByUsernameIgnoreCase(String username);

    boolean existsByUsernameIgnoreCase(String username);

    boolean existsByEmailIgnoreCase(String email);

    long countByRol(String rol);

    long countByRolAndActivoTrue(String rol);

    List<Usuario> findAllByOrderByActivoAscIdDesc();

    List<Usuario> findByActivoOrderByIdDesc(Boolean activo);
}
