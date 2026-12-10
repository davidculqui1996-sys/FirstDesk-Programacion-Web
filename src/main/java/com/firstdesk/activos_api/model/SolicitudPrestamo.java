package com.firstdesk.activos_api.model;

import jakarta.persistence.*;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Entidad JPA que registra las solicitudes de préstamo solidario de equipos TI
 * y recursos educativos por parte de estudiantes y docentes beneficiarios de Huancayo.
 * Permite trazabilidad del impacto social y validación de propiedad contra ataques IDOR.
 */
@Entity
@Table(
    name = "solicitudes_prestamo",
    indexes = {
        @Index(name = "idx_solicitudes_activo_id", columnList = "activo_id"),
        @Index(name = "idx_solicitudes_usuario_id", columnList = "usuario_id"),
        @Index(name = "idx_solicitudes_estado", columnList = "estado")
    }
)
public class SolicitudPrestamo {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "activo_id", nullable = false)
    private Activo activo;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "usuario_id", nullable = false)
    private Usuario usuario;

    @Column(name = "institucion_educativa", nullable = false, length = 120)
    private String institucionEducativa;

    @Column(nullable = false, length = 80)
    private String distrito;

    @Column(nullable = false, length = 300)
    private String motivo;

    @Column(nullable = false, length = 30)
    private String estado = "Pendiente";

    @Column(name = "fecha_solicitud", nullable = false)
    private LocalDate fechaSolicitud;

    @Column(name = "fecha_devolucion_estimada", nullable = false)
    private LocalDate fechaDevolucionEstimada;

    @Column(name = "observacion_gestion", length = 300)
    private String observacionGestion;

    @Column(name = "creado_en", nullable = false, updatable = false)
    private LocalDateTime creadoEn;

    @Column(name = "actualizado_en", nullable = false)
    private LocalDateTime actualizadoEn;

    public SolicitudPrestamo() {
    }

    @PrePersist
    protected void onCreate() {
        LocalDateTime now = LocalDateTime.now();
        if (this.creadoEn == null) {
            this.creadoEn = now;
        }
        this.actualizadoEn = now;
        if (this.fechaSolicitud == null) {
            this.fechaSolicitud = LocalDate.now();
        }
        if (this.estado == null) {
            this.estado = "Pendiente";
        }
    }

    @PreUpdate
    protected void onUpdate() {
        this.actualizadoEn = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Activo getActivo() { return activo; }
    public void setActivo(Activo activo) { this.activo = activo; }
    public Usuario getUsuario() { return usuario; }
    public void setUsuario(Usuario usuario) { this.usuario = usuario; }
    public String getInstitucionEducativa() { return institucionEducativa; }
    public void setInstitucionEducativa(String institucionEducativa) { this.institucionEducativa = institucionEducativa; }
    public String getDistrito() { return distrito; }
    public void setDistrito(String distrito) { this.distrito = distrito; }
    public String getMotivo() { return motivo; }
    public void setMotivo(String motivo) { this.motivo = motivo; }
    public String getEstado() { return estado; }
    public void setEstado(String estado) { this.estado = estado; }
    public LocalDate getFechaSolicitud() { return fechaSolicitud; }
    public void setFechaSolicitud(LocalDate fechaSolicitud) { this.fechaSolicitud = fechaSolicitud; }
    public LocalDate getFechaDevolucionEstimada() { return fechaDevolucionEstimada; }
    public void setFechaDevolucionEstimada(LocalDate fechaDevolucionEstimada) { this.fechaDevolucionEstimada = fechaDevolucionEstimada; }
    public String getObservacionGestion() { return observacionGestion; }
    public void setObservacionGestion(String observacionGestion) { this.observacionGestion = observacionGestion; }
    public LocalDateTime getCreadoEn() { return creadoEn; }
    public void setCreadoEn(LocalDateTime creadoEn) { this.creadoEn = creadoEn; }
    public LocalDateTime getActualizadoEn() { return actualizadoEn; }
    public void setActualizadoEn(LocalDateTime actualizadoEn) { this.actualizadoEn = actualizadoEn; }
}
