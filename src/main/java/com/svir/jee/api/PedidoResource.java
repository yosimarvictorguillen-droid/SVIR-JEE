package com.svir.jee.api;

import com.svir.jee.dao.PedidoDAO;

import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.sql.SQLException;

/**
 * Consulta publica del estado de un pedido: {@code GET /api/pedidos/{id}/estado}. Devuelve lo mismo que muestra la
 * pagina publica "Mis pedidos" (estado, canal, total y fecha) y nunca datos personales. La usa la tienda con jQuery
 * para actualizar el estado sin recargar la pagina.
 */
@Path("/pedidos")
@Produces(MediaType.APPLICATION_JSON)
public class PedidoResource {

    private static final Logger LOG = LoggerFactory.getLogger(PedidoResource.class);

    private final PedidoDAO dao = new PedidoDAO();

    @GET
    @Path("/{id}/estado")
    public Response estado(@PathParam("id") int id) {
        try {
            return dao.buscarPorId(id)
                    .map(p -> Response.ok(PedidoEstadoDTO.desde(p)).build())
                    .orElseGet(() -> Response.status(Response.Status.NOT_FOUND)
                            .entity(new ErrorDTO("No existe el pedido " + id + ".")).build());
        } catch (SQLException e) {
            LOG.error("API: no se pudo leer el pedido {}", id, e);
            return Response.serverError().entity(new ErrorDTO("No se pudo leer el pedido.")).build();
        }
    }
}
