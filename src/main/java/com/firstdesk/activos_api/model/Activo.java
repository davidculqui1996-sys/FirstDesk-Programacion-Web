package com.firstdesk.activos_api.model;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(
    name = "activos",
    indexes = {
        @Index(name = "idx_activos_categoria_id", columnList = "categoria_id"),
        @Index(name = "idx_activos_area_id", columnList = "area_id"),
        @Index(name = "idx_activos_estado_categoria_area", columnList = "estado, categoria_id, area_id"),
        @Index(name = "idx_activos_fecha_adquisicion", columnList = "fecha_adquisicion")
    }
)
public class Activo {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "codigo_patrimonial", nullable = false, unique = true, length = 30)
    private String codigoPatrimonial;

    @Column(nullable = false, length = 150)
    private String equipo;

    @Column(nullable = false, length = 80)
    private String marca;

    @Column(name = "numero_serie", length = 80)
    private String numeroSerie;

    @Column(nullable = false, length = 30)
    private String estado;

    @Column(name = "costo_usd", nullable = false, precision = 10, scale = 2)
    private BigDecimal costoUsd = BigDecimal.ZERO;

    @Column(name = "fecha_adquisicion", nullable = false)
    private LocalDate fechaAdquisicion;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "categoria_id", nullable = false)
    private Categoria categoria;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "area_id", nullable = false)
    private Area area;

    @Column(length = 300)
    private String observaciones;

    @Column(name = "creado_en", nullable = false, updatable = false)
    private LocalDateTime creadoEn;

    @Column(name = "actualizado_en", nullable = false)
    private LocalDateTime actualizadoEn;

    public Activo() {
    }

    @PrePersist
    protected void onCreate() {
        LocalDateTime now = LocalDateTime.now();
        if (this.creadoEn == null) {
            this.creadoEn = now;
        }
        this.actualizadoEn = now;
        if (this.fechaAdquisicion == null) {
            this.fechaAdquisicion = LocalDate.now();
        }
        if (this.costoUsd == null) {
            this.costoUsd = BigDecimal.ZERO;
        }
    }

    @PreUpdate
    protected void onUpdate() {
        this.actualizadoEn = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getCodigoPatrimonial() { return codigoPatrimonial; }
    public void setCodigoPatrimonial(String codigoPatrimonial) { this.codigoPatrimonial = codigoPatrimonial; }
    public String getEquipo() { return equipo; }
    public void setEquipo(String equipo) { this.equipo = equipo; }
    public String getMarca() { return marca; }
    public void setMarca(String marca) { this.marca = marca; }
    public String getNumeroSerie() { return numeroSerie; }
    public void setNumeroSerie(String numeroSerie) { this.numeroSerie = numeroSerie; }
    public String getEstado() { return estado; }
    public void setEstado(String estado) { this.estado = estado; }
    public BigDecimal getCostoUsd() { return costoUsd; }
    public void setCostoUsd(BigDecimal costoUsd) { this.costoUsd = costoUsd; }
    public LocalDate getFechaAdquisicion() { return fechaAdquisicion; }
    public void setFechaAdquisicion(LocalDate fechaAdquisicion) { this.fechaAdquisicion = fechaAdquisicion; }
    public Categoria getCategoria() { return categoria; }
    public void setCategoria(Categoria categoria) { this.categoria = categoria; }
    public Area getArea() { return area; }
    public void setArea(Area area) { this.area = area; }
    public String getObservaciones() { return observaciones; }
    public void setObservaciones(String observaciones) { this.observaciones = observaciones; }
    public LocalDateTime getCreadoEn() { return creadoEn; }
    public void setCreadoEn(LocalDateTime creadoEn) { this.creadoEn = creadoEn; }
    public LocalDateTime getActualizadoEn() { return actualizadoEn; }
    public void setActualizadoEn(LocalDateTime actualizadoEn) { this.actualizadoEn = actualizadoEn; }
}
