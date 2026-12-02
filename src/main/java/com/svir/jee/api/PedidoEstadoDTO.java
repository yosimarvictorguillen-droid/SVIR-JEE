package com.svir.jee.api;

import com.svir.jee.model.Pedido;

import java.math.BigDecimal;

/** Estado publico de un pedido: no incluye nombre, documento, telefono ni direccion. */
public class PedidoEstadoDTO {

    private Integer id;
    private String estado;
    private String canal;
    private BigDecimal total;
    private String fecha;

    public static PedidoEstadoDTO desde(Pedido p) {
        PedidoEstadoDTO dto = new PedidoEstadoDTO();
        dto.id = p.getId();
        dto.estado = p.getEstado() == null ? null : p.getEstado().name();
        dto.canal = p.getTipoOrigen() == null ? null : p.getTipoOrigen().name();
        dto.total = p.getTotal();
        dto.fecha = p.getCreatedAt() == null ? null : p.getCreatedAt().toString();
        return dto;
    }

    public Integer getId() { return id; }
    public String getEstado() { return estado; }
    public String getCanal() { return canal; }
    public BigDecimal getTotal() { return total; }
    public String getFecha() { return fecha; }
}
