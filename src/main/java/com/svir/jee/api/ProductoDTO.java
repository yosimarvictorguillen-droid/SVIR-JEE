package com.svir.jee.api;

import com.svir.jee.model.Producto;

import java.math.BigDecimal;

/**
 * DTO (Data Transfer Object) del producto para la API: solo los datos que se publican, sin fechas internas ni el
 * stock minimo. Separa el modelo de la base de datos del contrato JSON.
 */
public class ProductoDTO {

    private Integer id;
    private String nombre;
    private String descripcion;
    private BigDecimal precio;
    private int stock;
    private boolean disponible;
    private String imagenUrl;

    public static ProductoDTO desde(Producto p) {
        ProductoDTO dto = new ProductoDTO();
        dto.id = p.getId();
        dto.nombre = p.getNombre();
        dto.descripcion = p.getDescripcion();
        dto.precio = p.getPrecio();
        dto.stock = p.getStock();
        dto.disponible = p.getStock() > 0;
        dto.imagenUrl = p.getImagenUrl();
        return dto;
    }

    public Integer getId() { return id; }
    public String getNombre() { return nombre; }
    public String getDescripcion() { return descripcion; }
    public BigDecimal getPrecio() { return precio; }
    public int getStock() { return stock; }
    public boolean isDisponible() { return disponible; }
    public String getImagenUrl() { return imagenUrl; }
}
