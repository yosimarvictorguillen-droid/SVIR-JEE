package com.svir.jee.bean.tienda;

import com.svir.jee.model.Cliente;

import jakarta.enterprise.context.SessionScoped;
import jakarta.faces.context.ExternalContext;
import jakarta.faces.context.FacesContext;
import jakarta.inject.Named;

import java.io.IOException;
import java.io.Serializable;

/**
 * Cliente que inicio sesion en la tienda publica (sesion separada de la del personal, que usa el atributo "usuario").
 * Tambien recuerda los datos de una compra reciente como invitado para invitarlo a crear su cuenta.
 */
@Named
@SessionScoped
public class ClienteSesionBean implements Serializable {

    private static final long serialVersionUID = 1L;

    private Cliente cliente;
    /** {tipoDocumento, documento, nombre, numeroPedido, total} de la ultima compra como invitado. */
    private String[] invitadoReciente;

    public boolean isLogueado() {
        return cliente != null;
    }

    public String getNombre() {
        return cliente == null ? "" : cliente.getNombre();
    }

    /** Cierra la sesion del cliente (el carrito se conserva) y vuelve al inicio de la tienda. */
    public void salir() throws IOException {
        cliente = null;
        invitadoReciente = null;
        ExternalContext ec = FacesContext.getCurrentInstance().getExternalContext();
        ec.redirect(ec.getRequestContextPath() + "/tienda/home.xhtml");
    }

    public Cliente getCliente() { return cliente; }
    public void setCliente(Cliente cliente) { this.cliente = cliente; }
    public String[] getInvitadoReciente() { return invitadoReciente; }
    public void setInvitadoReciente(String[] invitadoReciente) { this.invitadoReciente = invitadoReciente; }
}
