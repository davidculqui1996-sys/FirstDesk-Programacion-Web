package com.firstdesk.activos_api.model;

public class Activo {
    private Long id;
    private String equipo;
    private String estado;

    public Activo() {}

    public Activo(Long id, String equipo, String estado) {
        this.id = id;
        this.equipo = equipo;
        this.estado = estado;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getEquipo() { return equipo; }
    public void setEquipo(String equipo) { this.equipo = equipo; }
    public String getEstado() { return estado; }
    public void setEstado(String estado) { this.estado = estado; }
}