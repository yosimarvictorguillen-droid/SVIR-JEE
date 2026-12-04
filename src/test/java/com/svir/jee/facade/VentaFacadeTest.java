package com.svir.jee.facade;

import com.svir.jee.dao.PedidoDAO;
import com.svir.jee.model.Pedido;
import com.svir.jee.util.Compradores;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;

import java.sql.SQLException;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/** La fachada de venta coordina el DAO en el orden correcto y no crea pedidos con datos invalidos. */
class VentaFacadeTest {

    private final PedidoDAO dao = mock(PedidoDAO.class);
    private final VentaFacade ventas = new VentaFacade(dao);

    @Test
    void ventaAClienteCreaElPedidoYEmiteElComprobante() throws Exception {
        Pedido pedido = new Pedido();
        pedido.setClienteId(1);
        Pedido creado = new Pedido();
        creado.setId(7);
        Pedido guardado = new Pedido();
        when(dao.crear(pedido, 3)).thenReturn(creado);
        when(dao.buscarPorId(7)).thenReturn(Optional.of(guardado));

        Pedido resultado = ventas.registrarVenta(pedido, "DNI", null, null, "BOLETA_SIMPLE", "", 3);

        assertSame(guardado, resultado);
        InOrder orden = inOrder(dao);
        orden.verify(dao).crear(pedido, 3);
        orden.verify(dao).emitirComprobante(7, "BOLETA_SIMPLE", "");
        orden.verify(dao).buscarPorId(7);
    }

    @Test
    void comprobanteInvalidoNoCreaElPedido() {
        Pedido pedido = new Pedido();
        pedido.setClienteId(1);

        assertThrows(SQLException.class,
                () -> ventas.registrarVenta(pedido, "DNI", null, null, "BOLETA_DNI", "123", 3));
        verifyNoInteractions(dao);
    }

    @Test
    void invitadoConDocumentoInvalidoNoCreaElPedido() {
        assertThrows(Compradores.ValidacionException.class,
                () -> ventas.registrarVenta(new Pedido(), "DNI", "12", "Ana", "BOLETA_SIMPLE", "", 3));
        verifyNoInteractions(dao);
    }
}
