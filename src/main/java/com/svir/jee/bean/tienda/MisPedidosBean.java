package com.svir.jee.bean.tienda;

import com.svir.jee.dao.PedidoDAO;
import com.svir.jee.model.EstadoPedido;
import com.svir.jee.model.Pedido;
import com.svir.jee.model.TipoOrigenPedido;
import com.svir.jee.util.Textos;

import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;
import jakarta.inject.Named;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Seguimiento de pedidos en la tienda. Si hay un cliente con sesion muestra su historial. Para todos (clientes e
 * invitados) hay una busqueda por numero de pedido, por nombre o, si son 7 o mas digitos, por telefono. El detalle de
 * un pedido no muestra direccion ni telefono. Los parametros {@code id} y {@code q} llegan por la URL (GET).
 */
@Named
@RequestScoped
public class MisPedidosBean {

    private static final Logger LOG = LoggerFactory.getLogger(MisPedidosBean.class);
    private static final int MIN_CARACTERES_NOMBRE = 3;
    private static final PedidoDAO DAO = new PedidoDAO();

    @Inject
    private ClienteSesionBean sesion;

    private String id;
    private String q;

    private List<Pedido> historial = List.of();
    private Pedido pedidoBuscado;
    private List<Pedido> resultados = List.of();
    private String mensajeBusqueda;

    /** Paso de la linea de tiempo del estado del pedido. */
    public static final class Paso {
        private final EstadoPedido estado;
        private final boolean hecho;

        Paso(EstadoPedido estado, boolean hecho) {
            this.estado = estado;
            this.hecho = hecho;
        }

        public EstadoPedido getEstado() { return estado; }
        public boolean isHecho() { return hecho; }
    }

    /** viewAction: consulta lo que corresponda segun los parametros de la URL. */
    public void buscar() {
        try {
            if (sesion.isLogueado()) {
                historial = DAO.listarPorCliente(sesion.getCliente().getId());
            }
            if (id != null && !id.isBlank()) {
                buscarPorNumero(id.trim());
            } else if (q != null && !q.isBlank()) {
                q = Textos.limpiar(q, 100);
                buscarLibre(q);
            }
        } catch (SQLException e) {
            LOG.error("Error consultando los pedidos de la tienda", e);
            mensajeBusqueda = "No se pudieron consultar los pedidos. Intenta de nuevo.";
        }
    }

    private void buscarLibre(String texto) throws SQLException {
        String limpio = texto.startsWith("#") ? texto.substring(1).trim() : texto;
        if (limpio.matches("\\d{1,6}")) {
            buscarPorNumero(limpio);
            return;
        }
        if (limpio.length() < MIN_CARACTERES_NOMBRE) {
            mensajeBusqueda = "Escribe al menos " + MIN_CARACTERES_NOMBRE
                    + " letras de tu nombre, tu teléfono o el número de pedido.";
            return;
        }
        resultados = DAO.buscarPorTexto(limpio);
        if (resultados.isEmpty()) {
            mensajeBusqueda = "No encontramos pedidos con ese dato.";
        }
    }

    private void buscarPorNumero(String numero) throws SQLException {
        if (!numero.matches("\\d{1,9}")) {
            mensajeBusqueda = "El numero de pedido no es valido.";
            return;
        }
        Optional<Pedido> encontrado = DAO.buscarPorId(Integer.parseInt(numero));
        if (encontrado.isPresent()) {
            pedidoBuscado = encontrado.get();
        } else {
            mensajeBusqueda = "No existe el pedido #" + numero + ".";
        }
    }

    /** Pasos de la linea de tiempo del pedido buscado (delivery agrega "en camino"); vacio si esta cancelado. */
    public List<Paso> getPasos() {
        List<Paso> pasos = new ArrayList<>();
        if (pedidoBuscado == null || pedidoBuscado.getEstado() == EstadoPedido.CANCELADO) {
            return pasos;
        }
        EstadoPedido[] secuencia = pedidoBuscado.getTipoOrigen() == TipoOrigenPedido.DELIVERY
                ? new EstadoPedido[]{EstadoPedido.PENDIENTE, EstadoPedido.PREPARACION, EstadoPedido.LISTO,
                EstadoPedido.EN_CAMINO, EstadoPedido.ENTREGADO}
                : new EstadoPedido[]{EstadoPedido.PENDIENTE, EstadoPedido.PREPARACION, EstadoPedido.LISTO,
                EstadoPedido.ENTREGADO};
        boolean hecho = true;
        for (EstadoPedido paso : secuencia) {
            pasos.add(new Paso(paso, hecho));
            if (paso == pedidoBuscado.getEstado()) {
                hecho = false;
            }
        }
        return pasos;
    }

    /** true si quien acaba de comprar como invitado esta viendo justo ese pedido: se le invita a crear su cuenta. */
    public boolean isSugerirRegistro() {
        String[] reciente = sesion.getInvitadoReciente();
        return !sesion.isLogueado() && reciente != null && pedidoBuscado != null
                && reciente[3].equals(String.valueOf(pedidoBuscado.getId()));
    }

    /** El pedido buscado todavia no termino (ni entregado ni cancelado): la pagina consulta la API para refrescarlo. */
    public boolean isEnCurso() {
        return pedidoBuscado != null && pedidoBuscado.getEstado() != EstadoPedido.ENTREGADO
                && pedidoBuscado.getEstado() != EstadoPedido.CANCELADO;
    }

    public boolean isCancelado() {
        return pedidoBuscado != null && pedidoBuscado.getEstado() == EstadoPedido.CANCELADO;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getQ() { return q; }
    public void setQ(String q) { this.q = q; }
    public List<Pedido> getHistorial() { return historial; }
    public Pedido getPedidoBuscado() { return pedidoBuscado; }
    public List<Pedido> getResultados() { return resultados; }
    public String getMensajeBusqueda() { return mensajeBusqueda; }
}
