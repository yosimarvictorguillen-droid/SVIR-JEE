package com.svir.jee.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * Evento de la bitacora de auditoria (quien hizo que y cuando): inicios de sesion, accesos denegados, registros de
 * clientes, pedidos de la tienda, exportaciones de reportes y cambios de estado hechos por la API REST.
 * Es la entidad JPA del proyecto (unidad de persistencia "svirPU").
 */
@Entity
@Table(name = "auditoria", indexes = {
        @Index(name = "idx_auditoria_fecha", columnList = "fecha"),
        @Index(name = "idx_auditoria_accion", columnList = "accion")
})
public class Auditoria implements Serializable {

    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private LocalDateTime fecha;

    /** Correo o documento de quien hizo la accion; "anonimo" si no habia sesion. */
    @Column(nullable = false, length = 150)
    private String usuario;

    /** Tipo de evento, por ejemplo LOGIN_OK, LOGIN_FALLIDO, ACCESO_DENEGADO, PEDIDO_TIENDA. */
    @Column(nullable = false, length = 40)
    private String accion;

    @Column(length = 500)
    private String detalle;

    public Auditoria() {
    }

    public Auditoria(String usuario, String accion, String detalle) {
        this.usuario = usuario;
        this.accion = accion;
        this.detalle = detalle;
    }

    @PrePersist
    void antesDeGuardar() {
        if (fecha == null) {
            fecha = LocalDateTime.now();
        }
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public LocalDateTime getFecha() { return fecha; }
    public void setFecha(LocalDateTime fecha) { this.fecha = fecha; }
    public String getUsuario() { return usuario; }
    public void setUsuario(String usuario) { this.usuario = usuario; }
    public String getAccion() { return accion; }
    public void setAccion(String accion) { this.accion = accion; }
    public String getDetalle() { return detalle; }
    public void setDetalle(String detalle) { this.detalle = detalle; }
}
