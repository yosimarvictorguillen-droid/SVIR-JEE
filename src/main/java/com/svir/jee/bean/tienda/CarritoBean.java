package com.svir.jee.bean.tienda;

import com.svir.jee.bean.Mensajes;
import com.svir.jee.dao.ProductoDAO;
import com.svir.jee.model.Producto;

import jakarta.enterprise.context.SessionScoped;
import jakarta.faces.context.FacesContext;
import jakarta.inject.Named;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.Serializable;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Carrito de compras de la tienda publica (JSF). Vive en la sesion HTTP como un mapa
 * {@code productoId -> cantidad} hasta que el comprador confirma el pedido en el checkout.
 * Los precios y el stock siempre se leen de la base de datos, nunca del navegador.
 */
@Named
@SessionScoped
public class CarritoBean implements Serializable {

    private static final long serialVersionUID = 1L;
    private static final Logger LOG = LoggerFactory.getLogger(CarritoBean.class);
    private static final ProductoDAO DAO_PRODUCTO = new ProductoDAO();
    /** Clave con la que se guardan las lineas ya armadas durante una misma peticion (evita repetir consultas). */
    private static final String CACHE = CarritoBean.class.getName() + ".lineas";

    /** productoId -> cantidad. Es editable desde la vista (campo de cantidad del carrito). */
    private final Map<Integer, Integer> items = new LinkedHashMap<>();

    /** Linea del carrito ya armada con los datos actuales del producto. */
    public static final class Linea {
        private final Producto producto;
        private final int cantidad;

        Linea(Producto producto, int cantidad) {
            this.producto = producto;
            this.cantidad = cantidad;
        }

        public Producto getProducto() { return producto; }
        public Integer getProductoId() { return producto.getId(); }
        public String getNombre() { return producto.getNombre(); }
        public BigDecimal getPrecio() { return producto.getPrecio(); }
        public int getStock() { return producto.getStock(); }
        public int getCantidad() { return cantidad; }
        public BigDecimal getSubtotal() { return producto.getPrecio().multiply(BigDecimal.valueOf(cantidad)); }
    }

    // ---------- acciones ----------

    /** Agrega una unidad del producto (respeta el stock disponible). */
    public void agregar(int productoId) {
        try {
            Producto p = DAO_PRODUCTO.buscarPorId(productoId).orElse(null);
            if (p == null || !p.isActivo()) {
                Mensajes.error("Ese producto ya no esta disponible.");
                return;
            }
            int actual = items.getOrDefault(productoId, 0);
            if (actual + 1 > p.getStock()) {
                Mensajes.aviso("Solo quedan " + p.getStock() + " unidad(es) de " + p.getNombre() + ".");
                return;
            }
            items.put(productoId, actual + 1);
            invalidar();
            Mensajes.info(p.getNombre() + " se agrego al carrito.");
        } catch (SQLException e) {
            LOG.error("No se pudo agregar el producto {} al carrito", productoId, e);
            Mensajes.error("No se pudo agregar el producto. Intenta de nuevo.");
        }
    }

    public void eliminar(int productoId) {
        items.remove(productoId);
        invalidar();
    }

    public void vaciar() {
        items.clear();
        invalidar();
    }

    /**
     * Se llama despues de que el comprador edita una cantidad: quita las lineas en cero y
     * ajusta al stock disponible las que lo superan.
     */
    public void normalizar() {
        try {
            Map<Integer, Producto> activos = new HashMap<>();
            for (Producto p : DAO_PRODUCTO.listarActivos()) {
                activos.put(p.getId(), p);
            }
            items.entrySet().removeIf(e -> {
                Producto p = activos.get(e.getKey());
                Integer cantidad = e.getValue();
                if (p == null || cantidad == null || cantidad <= 0) {
                    return true;
                }
                if (cantidad > p.getStock()) {
                    e.setValue(Math.max(p.getStock(), 0));
                    Mensajes.aviso("Ajustamos " + p.getNombre() + " al stock disponible (" + p.getStock() + ").");
                    return p.getStock() <= 0;
                }
                return false;
            });
        } catch (SQLException e) {
            LOG.error("No se pudo validar el carrito contra el stock", e);
            Mensajes.error("No se pudo actualizar el carrito. Intenta de nuevo.");
        }
        invalidar();
    }

    // ---------- consulta ----------

    /** Mapa editable por la vista: {@code #{carritoBean.items[linea.productoId]}}. */
    public Map<Integer, Integer> getItems() {
        return items;
    }

    public boolean isVacio() {
        return items.isEmpty();
    }

    /** Unidades totales (el numerito rojo sobre el icono del carrito). */
    public int getCantidadTotal() {
        int total = 0;
        for (Integer c : items.values()) {
            total += c == null ? 0 : c;
        }
        return total;
    }

    @SuppressWarnings("unchecked")
    public List<Linea> getLineas() {
        Map<Object, Object> peticion = FacesContext.getCurrentInstance().getAttributes();
        List<Linea> lineas = (List<Linea>) peticion.get(CACHE);
        if (lineas == null) {
            lineas = new ArrayList<>();
            if (!items.isEmpty()) {
                try {
                    Map<Integer, Producto> activos = new HashMap<>();
                    for (Producto p : DAO_PRODUCTO.listarActivos()) {
                        activos.put(p.getId(), p);
                    }
                    for (Map.Entry<Integer, Integer> e : items.entrySet()) {
                        Producto p = activos.get(e.getKey());
                        if (p != null && e.getValue() != null && e.getValue() > 0) {
                            lineas.add(new Linea(p, e.getValue()));
                        }
                    }
                } catch (SQLException e) {
                    LOG.error("No se pudieron leer los productos del carrito", e);
                    Mensajes.error("No se pudo leer el carrito.");
                }
            }
            peticion.put(CACHE, lineas);
        }
        return lineas;
    }

    public BigDecimal getTotal() {
        BigDecimal total = BigDecimal.ZERO;
        for (Linea l : getLineas()) {
            total = total.add(l.getSubtotal());
        }
        return total;
    }

    private void invalidar() {
        FacesContext.getCurrentInstance().getAttributes().remove(CACHE);
    }
}
