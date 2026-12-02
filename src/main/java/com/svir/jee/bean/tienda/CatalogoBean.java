package com.svir.jee.bean.tienda;

import com.svir.jee.dao.ProductoDAO;
import com.svir.jee.model.Producto;
import com.svir.jee.util.Textos;

import jakarta.faces.view.ViewScoped;
import jakarta.inject.Named;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.Serializable;
import java.sql.SQLException;
import java.util.List;
import java.util.Locale;

/**
 * Productos que ve el publico: el catalogo (con buscador por nombre o descripcion, que se actualiza con Ajax)
 * y los destacados de la pagina de inicio. Solo se listan productos activos.
 */
@Named
@ViewScoped
public class CatalogoBean implements Serializable {

    private static final long serialVersionUID = 1L;
    private static final Logger LOG = LoggerFactory.getLogger(CatalogoBean.class);
    private static final ProductoDAO DAO = new ProductoDAO();

    private String filtro = "";
    private transient List<Producto> activos;

    private List<Producto> activos() {
        if (activos == null) {
            try {
                activos = DAO.listarActivos();
            } catch (SQLException e) {
                LOG.error("No se pudo leer el catalogo", e);
                activos = List.of();
            }
        }
        return activos;
    }

    /** Catalogo completo o filtrado por el texto escrito (sin importar tildes ni mayusculas). */
    public List<Producto> getProductos() {
        String f = StringUtils.stripAccents(Textos.limpiar(filtro, 60)).toLowerCase(Locale.ROOT);
        if (f.isEmpty()) {
            return activos();
        }
        return activos().stream()
                .filter(p -> StringUtils.stripAccents(p.getNombre() + " " + StringUtils.defaultString(p.getDescripcion()))
                        .toLowerCase(Locale.ROOT).contains(f))
                .toList();
    }

    /** Primeros productos activos para la pagina de inicio. */
    public List<Producto> getDestacados() {
        List<Producto> todos = activos();
        return todos.size() > 4 ? todos.subList(0, 4) : todos;
    }

    public String getFiltro() { return filtro; }
    public void setFiltro(String filtro) { this.filtro = filtro; }
}
