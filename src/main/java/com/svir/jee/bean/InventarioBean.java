package com.svir.jee.bean;

import com.svir.jee.dao.ProductoDAO;
import com.svir.jee.model.Producto;

import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Named;

import java.sql.SQLException;
import java.util.List;

/** Managed Bean de la pagina de inventario hecha con componentes BootsFaces. */
@Named
@RequestScoped
public class InventarioBean {

    private static final ProductoDAO DAO_PRODUCTO = new ProductoDAO();

    private List<Producto> productos;

    public List<Producto> getProductos() {
        if (productos == null) {
            try {
                productos = DAO_PRODUCTO.listarActivos();
            } catch (SQLException e) {
                Mensajes.error("No se pudo leer el inventario.");
                productos = List.of();
            }
        }
        return productos;
    }

    public long getTotalStockBajo() {
        return getProductos().stream().filter(Producto::isStockBajo).count();
    }
}
