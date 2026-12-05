package com.svir.jee.bean.tienda;

import com.svir.jee.bean.Mensajes;
import com.svir.jee.dao.PedidoDAO;
import com.svir.jee.model.Cliente;
import com.svir.jee.model.DetallePedido;
import com.svir.jee.model.Pedido;
import com.svir.jee.model.TipoOrigenPedido;
import com.svir.jee.util.Compradores;
import com.svir.jee.util.Auditor;
import com.svir.jee.util.Documentos;

import jakarta.faces.view.ViewScoped;
import jakarta.inject.Inject;
import jakarta.inject.Named;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.Serializable;
import java.sql.SQLException;

import static com.svir.jee.util.Textos.limpiar;

/**
 * Checkout de la tienda publica: recojo en tienda o delivery con direccion y GPS. Quien no tiene cuenta compra como
 * invitado identificado por su documento (unico). Los precios se toman del carrito, que los lee de la base de datos.
 */
@Named
@ViewScoped
public class CheckoutBean implements Serializable {

    private static final long serialVersionUID = 1L;
    private static final Logger LOG = LoggerFactory.getLogger(CheckoutBean.class);
    private static final PedidoDAO DAO_PEDIDO = new PedidoDAO();

    @Inject
    private CarritoBean carrito;
    @Inject
    private ClienteSesionBean sesion;

    private String nombre;
    private String tipoDocumento = "DNI";
    private String documento;
    private String modoEntrega = "tienda";
    private String direccion;
    private String telefono;
    private String referencia;
    private String gps;
    /** true cuando el documento ya tiene cuenta: la vista muestra el boton para iniciar sesion. */
    private boolean pedirLogin;

    /** viewAction: sin productos en el carrito no hay nada que confirmar. */
    public String verificarCarrito() {
        if (carrito.getLineas().isEmpty()) {
            return "/tienda/carrito?faces-redirect=true";
        }
        if (sesion.isLogueado() && telefono == null) {
            telefono = sesion.getCliente().getTelefono();
        }
        return null;
    }

    public String confirmar() {
        pedirLogin = false;
        if (carrito.getLineas().isEmpty()) {
            return "/tienda/carrito?faces-redirect=true";
        }
        Cliente cliente = sesion.getCliente();
        boolean delivery = "delivery".equals(modoEntrega);
        try {
            Pedido pedido = new Pedido();
            String nombreInvitado = cliente == null ? limpiar(nombre, 150) : "";
            if (cliente != null) {
                pedido.setClienteId(cliente.getId());
            } else {
                if (nombreInvitado.isEmpty()) {
                    Mensajes.error("Escribe tu nombre para poder registrar el pedido.");
                    return null;
                }
                // Documento unico: si ya tiene cuenta debe iniciar sesion; si ya compro como invitado se reutiliza su registro.
                try {
                    Compradores.Comprador comprador = Compradores.resolver(tipoDocumento, documento, nombreInvitado,
                            delivery ? telefono : null, false);
                    pedido.setInvitadoId(comprador.invitadoId);
                    pedido.setNombreInvitado(comprador.nombre);
                } catch (Compradores.ClienteExistenteException e) {
                    pedirLogin = true;
                    Mensajes.aviso("Ese documento ya tiene una cuenta. Inicia sesión para continuar con tu compra.");
                    return null;
                } catch (Compradores.ValidacionException e) {
                    Mensajes.error(e.getMessage());
                    return null;
                }
            }

            if (delivery) {
                pedido.setTipoOrigen(TipoOrigenPedido.DELIVERY);
                if (limpiar(direccion, 255).isEmpty()) {
                    Mensajes.error("La dirección es obligatoria para el delivery.");
                    return null;
                }
                StringBuilder obs = new StringBuilder();
                obs.append("Dir: ").append(limpiar(direccion, 255));
                obs.append(" | Tel: ").append(limpiar(telefono, 30));
                String ref = limpiar(referencia, 255);
                if (!ref.isEmpty()) {
                    obs.append(" | Ref: ").append(ref);
                }
                String coordenadas = limpiar(gps, 60);
                if (!coordenadas.isEmpty()) {
                    obs.append(" | GPS: ").append(coordenadas);
                }
                obs.append(" | ").append(cliente != null ? limpiar(cliente.getNombre(), 150)
                        : (nombreInvitado.isEmpty() ? "Invitado" : nombreInvitado));
                pedido.setObservacion(obs.toString());
            } else {
                pedido.setTipoOrigen(TipoOrigenPedido.TIENDA);
                pedido.setObservacion(cliente == null ? "Recojo en tienda | " + nombreInvitado : "Recojo en tienda");
            }

            for (CarritoBean.Linea l : carrito.getLineas()) {
                DetallePedido d = new DetallePedido();
                d.setProductoId(l.getProductoId());
                d.setCantidad(l.getCantidad());
                d.setPrecioUnitario(l.getPrecio());
                pedido.getDetalles().add(d);
            }

            Pedido creado = DAO_PEDIDO.crear(pedido, null);
            LOG.info("Pedido #{} creado en la tienda ({}, total S/ {})", creado.getId(), pedido.getTipoOrigen(),
                    creado.getTotal());
            Auditor.registrar(cliente != null ? cliente.getDni() : Documentos.normalizar(documento), Auditor.PEDIDO_TIENDA,
                    "Pedido #" + creado.getId() + " (" + pedido.getTipoOrigen() + ") total S/ " + creado.getTotal().toPlainString());
            if (cliente == null) {
                // Para invitar a registrarse tras la primera compra (solo se guarda en la sesion de quien compro).
                sesion.setInvitadoReciente(new String[]{Documentos.tipoValido(tipoDocumento),
                        Documentos.normalizar(documento), nombreInvitado,
                        String.valueOf(creado.getId()), creado.getTotal().toPlainString()});
            }
            carrito.vaciar();
            return "/tienda/mis-pedidos?faces-redirect=true&id=" + creado.getId();
        } catch (SQLException e) {
            LOG.error("Error registrando el pedido de la tienda", e);
            Mensajes.error("No se pudo registrar el pedido. Revisa el stock e intenta de nuevo.");
            return null;
        }
    }

    public boolean isDelivery() {
        return "delivery".equals(modoEntrega);
    }

    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }
    public String getTipoDocumento() { return tipoDocumento; }
    public void setTipoDocumento(String tipoDocumento) { this.tipoDocumento = tipoDocumento; }
    public String getDocumento() { return documento; }
    public void setDocumento(String documento) { this.documento = documento; }
    public String getModoEntrega() { return modoEntrega; }
    public void setModoEntrega(String modoEntrega) { this.modoEntrega = modoEntrega; }
    public String getDireccion() { return direccion; }
    public void setDireccion(String direccion) { this.direccion = direccion; }
    public String getTelefono() { return telefono; }
    public void setTelefono(String telefono) { this.telefono = telefono; }
    public String getReferencia() { return referencia; }
    public void setReferencia(String referencia) { this.referencia = referencia; }
    public String getGps() { return gps; }
    public void setGps(String gps) { this.gps = gps; }
    public boolean isPedirLogin() { return pedirLogin; }
}
