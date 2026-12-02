package com.svir.jee.api;

import com.svir.jee.dao.ProductoDAO;
import com.svir.jee.model.Producto;

import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.sql.SQLException;
import java.util.List;

/** Catalogo publico de productos activos (solo lectura): {@code GET /api/productos}. */
@Path("/productos")
@Produces(MediaType.APPLICATION_JSON)
public class ProductoResource {

    private static final Logger LOG = LoggerFactory.getLogger(ProductoResource.class);

    private final ProductoDAO dao = new ProductoDAO();

    @GET
    public Response listar() {
        try {
            List<ProductoDTO> productos = dao.listarActivos().stream().map(ProductoDTO::desde).toList();
            return Response.ok(productos).build();
        } catch (SQLException e) {
            LOG.error("API: no se pudo listar los productos", e);
            return Response.serverError().entity(new ErrorDTO("No se pudo leer el catalogo.")).build();
        }
    }

    @GET
    @Path("/{id}")
    public Response obtener(@PathParam("id") int id) {
        try {
            return dao.buscarPorId(id)
                    .filter(Producto::isActivo)
                    .map(p -> Response.ok(ProductoDTO.desde(p)).build())
                    .orElseGet(() -> Response.status(Response.Status.NOT_FOUND)
                            .entity(new ErrorDTO("No existe el producto " + id + ".")).build());
        } catch (SQLException e) {
            LOG.error("API: no se pudo leer el producto {}", id, e);
            return Response.serverError().entity(new ErrorDTO("No se pudo leer el producto.")).build();
        }
    }
}
