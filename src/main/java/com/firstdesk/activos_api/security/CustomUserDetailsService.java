package com.firstdesk.activos_api.security;

import com.firstdesk.activos_api.model.Usuario;
import com.firstdesk.activos_api.repository.UsuarioRepository;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Servicio de carga de usuarios para Spring Security conectado a PostgreSQL.
 * Verifica estado activo de la cuenta y asigna la autoridad RBAC correspondiente.
 */
@Service
public class CustomUserDetailsService implements UserDetailsService {

    private final UsuarioRepository usuarioRepository;

    public CustomUserDetailsService(UsuarioRepository usuarioRepository) {
        this.usuarioRepository = usuarioRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        Usuario usuario = usuarioRepository.findByUsernameIgnoreCase(username)
            .orElseThrow(() -> new UsernameNotFoundException("Usuario no encontrado: " + username));

        boolean activo = Boolean.TRUE.equals(usuario.getActivo());
        return User.builder()
            .username(usuario.getUsername())
            .password(usuario.getPasswordHash())
            .authorities(List.of(new SimpleGrantedAuthority(usuario.getRol())))
            .disabled(!activo)
            .accountExpired(false)
            .accountLocked(false)
            .credentialsExpired(false)
            .build();
    }
}
