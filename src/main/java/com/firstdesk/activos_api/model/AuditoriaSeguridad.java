package com.firstdesk.activos_api.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

/**
 * Entidad JPA para la bitácora de auditoría de seguridad (principio de No Repudio).
 * Registra accesos exitosos, intentos fallidos, denegaciones 403/IDOR y cambios críticos
 * sobre el inventario solidario y las solicitudes de préstamo.
 */
@Entity
@Table(
    name = "auditoria_seguridad",
    indexes = {
        @Index(name = "idx_auditoria_fecha_hora", columnList = "fecha_hora"),
        @Index(name = "idx_auditoria_evento", columnList = "evento")
    }
)
public class AuditoriaSeguridad {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 60)
    private String usuario;

    @Column(length = 40)
    private String rol;

    @Column(nullable = false, length = 60)
    private String evento;

    @Column(length = 160)
    private String recurso;

    @Column(length = 300)
    private String detalle;

    @Column(name = "ip_origen", length = 60)
    private String ipOrigen;

    @Column(name = "fecha_hora", nullable = false, updatable = false)
    private LocalDateTime fechaHora;

    public AuditoriaSeguridad() {
    }

    public AuditoriaSeguridad(String usuario, String rol, String evento, String recurso, String detalle, String ipOrigen) {
        this.usuario = usuario;
        this.rol = rol;
        this.evento = evento;
        this.recurso = recurso;
        this.detalle = detalle;
        this.ipOrigen = ipOrigen;
        this.fechaHora = LocalDateTime.now();
    }

    @PrePersist
    protected void onCreate() {
        if (this.fechaHora == null) {
            this.fechaHora = LocalDateTime.now();
        }
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getUsuario() { return usuario; }
    public void setUsuario(String usuario) { this.usuario = usuario; }
    public String getRol() { return rol; }
    public void setRol(String rol) { this.rol = rol; }
    public String getEvento() { return evento; }
    public void setEvento(String evento) { this.evento = evento; }
    public String getRecurso() { return recurso; }
    public void setRecurso(String recurso) { this.recurso = recurso; }
    public String getDetalle() { return detalle; }
    public void setDetalle(String detalle) { this.detalle = detalle; }
    public String getIpOrigen() { return ipOrigen; }
    public void setIpOrigen(String ipOrigen) { this.ipOrigen = ipOrigen; }
    public LocalDateTime getFechaHora() { return fechaHora; }
    public void setFechaHora(LocalDateTime fechaHora) { this.fechaHora = fechaHora; }
}
