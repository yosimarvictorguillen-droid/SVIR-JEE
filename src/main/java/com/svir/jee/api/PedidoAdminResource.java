package com.svir.jee.api;

import com.svir.jee.dao.PedidoDAO;
import com.svir.jee.model.EstadoPedido;
import com.svir.jee.model.Pedido;
import com.svir.jee.model.RolUsuario;
import com.svir.jee.model.Usuario;
import com.svir.jee.util.Auditor;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.sql.SQLException;
import java.util.Optional;

/**
 * Cambio de estado de un pedido por API: {@code PUT /api/pedidos/{id}/estado} con cuerpo
 * {@code {"estado":"LISTO"}}. Solo para personal con sesion iniciada (la misma sesion del panel):
 * ADMIN y VENTAS pueden usar cualquier estado de avance; el REPARTIDOR solo EN_CAMINO y ENTREGADO.
 * Cancelar no se hace por aqui porque devuelve stock: se usa la pantalla Pedidos.
 */
@Path("/pedidos")
@Consumes(MediaType.APPLICATION_JSON)
@Produces(MediaType.APPLICATION_JSON)
public class PedidoAdminResource {

    private static final Logger LOG = LoggerFactory.getLogger(PedidoAdminResource.class);

    private final PedidoDAO dao = new PedidoDAO();

    /** Cuerpo de la peticion. */
    public static class EstadoRequest {
        private String estado;

        public String getEstado() { return estado; }
        public void setEstado(String estado) { this.estado = estado; }
    }

    @PUT
    @Path("/{id}/estado")
    public Response cambiarEstado(@PathParam("id") int id, EstadoRequest cuerpo, @Context HttpServletRequest req) {
        HttpSession sesion = req.getSession(false);
        Usuario usuario = sesion == null ? null : (Usuario) sesion.getAttribute("usuario");
        if (usuario == null) {
            return error(Response.Status.UNAUTHORIZED, "Inicia sesion como personal para cambiar pedidos.");
        }

        EstadoPedido nuevo = parsear(cuerpo == null ? null : cuerpo.getEstado());
        if (nuevo == null) {
            return error(Response.Status.BAD_REQUEST, "Estado no valido. Usa PENDIENTE, PREPARACION, LISTO, EN_CAMINO o ENTREGADO.");
        }
        String denegado = autorizar(usuario.getRol(), nuevo);
        if (denegado != null) {
            Auditor.registrar(usuario.getEmail(), Auditor.ACCESO_DENEGADO, "API: " + denegado + " (pedido " + id + ")");
            return error(Response.Status.FORBIDDEN, denegado);
        }

        try {
            Optional<Pedido> pedido = dao.buscarPorId(id);
            if (pedido.isEmpty()) {
                return error(Response.Status.NOT_FOUND, "No existe el pedido " + id + ".");
            }
            EstadoPedido actual = pedido.get().getEstado();
            if (actual == EstadoPedido.CANCELADO || actual == EstadoPedido.ENTREGADO) {
                return error(Response.Status.CONFLICT, "El pedido ya esta " + actual + " y no se puede modificar.");
            }
            dao.cambiarEstado(id, nuevo);
            LOG.info("API: pedido #{} de {} a {} por {}", id, actual, nuevo, usuario.getEmail());
            Auditor.registrar(usuario.getEmail(), Auditor.API_ESTADO_PEDIDO, "Pedido #" + id + ": de " + actual + " a " + nuevo);
            return dao.buscarPorId(id)
                    .map(p -> Response.ok(PedidoEstadoDTO.desde(p)).build())
                    .orElseGet(() -> error(Response.Status.NOT_FOUND, "No existe el pedido " + id + "."));
        } catch (SQLException e) {
            LOG.error("API: no se pudo cambiar el estado del pedido {}", id, e);
            return error(Response.Status.INTERNAL_SERVER_ERROR, "No se pudo cambiar el estado del pedido.");
        }
    }

    /** Estado pedido por el cliente de la API, o null si no es uno de los permitidos (CANCELADO no se acepta). */
    static EstadoPedido parsear(String texto) {
        if (texto == null) {
            return null;
        }
        try {
            EstadoPedido e = EstadoPedido.valueOf(texto.trim().toUpperCase(java.util.Locale.ROOT));
            return e == EstadoPedido.CANCELADO || e == EstadoPedido.PARCIAL ? null : e;
        } catch (IllegalArgumentException ex) {
            return null;
        }
    }

    /** Mensaje de rechazo si el rol no puede dejar el pedido en ese estado; null si esta permitido. */
    static String autorizar(RolUsuario rol, EstadoPedido nuevo) {
        if (rol == RolUsuario.ADMIN || rol == RolUsuario.VENTAS) {
            return null;
        }
        if (rol == RolUsuario.REPARTIDOR && (nuevo == EstadoPedido.EN_CAMINO || nuevo == EstadoPedido.ENTREGADO)) {
            return null;
        }
        return "Tu rol (" + rol + ") no puede dejar un pedido en " + nuevo + ".";
    }

    private static Response error(Response.Status codigo, String mensaje) {
        return Response.status(codigo).entity(new ErrorDTO(mensaje)).build();
    }
}
