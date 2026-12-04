package com.svir.jee.facade;

import com.svir.jee.dao.PedidoDAO;
import com.svir.jee.model.Pedido;
import com.svir.jee.util.Compradores;

import java.sql.SQLException;

/**
 * Patron Facade: una sola operacion para la venta presencial, que por dentro coordina la identificacion del
 * comprador ({@link Compradores}), el registro del pedido y la emision del comprobante ({@link PedidoDAO}).
 */
public class VentaFacade {

    private final PedidoDAO pedidos;

    public VentaFacade() {
        this(new PedidoDAO());
    }

    VentaFacade(PedidoDAO pedidos) {
        this.pedidos = pedidos;
    }

    /**
     * Registra la venta. Si el pedido no tiene cliente, el comprador se identifica como invitado con su documento.
     *
     * @return el pedido guardado, con su comprobante
     * @throws Compradores.ValidacionException si los datos del comprador no son validos (no se crea el pedido)
     * @throws SQLException si el comprobante no es valido o falla la base de datos
     */
    public Pedido registrarVenta(Pedido pedido, String tipoDocumentoComprador, String documentoComprador,
                                 String nombreComprador, String tipoComprobante, String documentoComprobante,
                                 int usuarioId) throws SQLException, Compradores.ValidacionException {
        // Se valida antes de crear el pedido para no dejar una venta sin comprobante
        String error = PedidoDAO.validarComprobante(tipoComprobante, documentoComprobante);
        if (error != null) {
            throw new SQLException(error);
        }

        if (pedido.getClienteId() == null) {
            Compradores.Comprador comprador = Compradores.resolver(tipoDocumentoComprador, documentoComprador,
                    nombreComprador, null, true);
            pedido.setClienteId(comprador.clienteId);
            pedido.setInvitadoId(comprador.invitadoId);
            if (comprador.clienteId == null) {
                pedido.setNombreInvitado(comprador.nombre);
            }
        }

        Pedido creado = pedidos.crear(pedido, usuarioId);
        pedidos.emitirComprobante(creado.getId(), tipoComprobante, documentoComprobante);
        return pedidos.buscarPorId(creado.getId()).orElse(creado);
    }
}
