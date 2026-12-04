package com.svir.jee.bean.tienda;

import com.svir.jee.dao.ClienteDAO;
import com.svir.jee.dao.InvitadoDAO;
import com.svir.jee.model.Cliente;
import com.svir.jee.model.Invitado;
import com.svir.jee.util.Auditor;
import com.svir.jee.util.Documentos;
import com.svir.jee.util.LimiteIntentos;
import com.svir.jee.util.PasswordUtil;
import com.svir.jee.util.Textos;

import jakarta.enterprise.context.RequestScoped;
import jakarta.faces.application.FacesMessage;
import jakarta.faces.context.ExternalContext;
import jakarta.faces.context.FacesContext;
import jakarta.inject.Inject;
import jakarta.inject.Named;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.Iterator;
import java.util.Optional;

/**
 * Login y registro de clientes en la tienda publica (modal del encabezado). El documento (DNI, carne de
 * extranjeria o pasaporte) es el usuario y es unico. Si quien se registra ya compro como invitado con ese
 * documento, debe demostrar que esas compras son suyas (numero y total de uno de sus pedidos) y entonces sus
 * pedidos pasan a su cuenta. Los intentos fallidos se limitan con {@link LimiteIntentos}.
 */
@Named
@RequestScoped
public class TiendaAuthBean {

    private static final Logger LOG = LoggerFactory.getLogger(TiendaAuthBean.class);
    private static final ClienteDAO DAO_CLIENTE = new ClienteDAO();
    private static final InvitadoDAO DAO_INVITADO = new InvitadoDAO();

    static final String FORM_LOGIN = "formLogin";
    static final String FORM_REGISTRO = "formRegistro";

    @Inject
    private ClienteSesionBean sesion;

    // --- ingreso ---
    private String loginDocumento;
    private String loginPassword;

    // --- registro ---
    private String regNombre;
    private String regTipoDocumento = "DNI";
    private String regDocumento;
    private String regTelefono;
    private String regDireccion;
    private String regEmail;
    private String regPassword;
    private String regPedidoRef;
    private String regTotalRef;

    // ---------- ingreso ----------

    public void ingresar() throws IOException {
        FacesContext fc = FacesContext.getCurrentInstance();
        String documento = Documentos.normalizar(loginDocumento);
        String clave = "cliente-login:" + documento;
        try {
            if (LimiteIntentos.bloqueado(clave)) {
                LOG.warn("Login de cliente bloqueado por exceso de intentos: {}", documento);
                error(FORM_LOGIN, "Demasiados intentos. Espera 15 minutos e intenta de nuevo.");
                return;
            }
            Optional<Cliente> encontrado = DAO_CLIENTE.buscarPorDni(documento);
            if (encontrado.isEmpty() || encontrado.get().getPasswordHash() == null
                    || !PasswordUtil.verificar(loginPassword, encontrado.get().getPasswordHash())
                    || !encontrado.get().isActivo()) {
                Auditor.registrar(documento, Auditor.LOGIN_FALLIDO, "Tienda");
                LimiteIntentos.fallo(clave);
                error(FORM_LOGIN, "Documento o contraseña incorrectos.");
                return;
            }
            LimiteIntentos.limpiar(clave);
            iniciarSesion(fc, encontrado.get());
            volver(fc);
        } catch (SQLException e) {
            LOG.error("Error de base de datos en el login de cliente", e);
            error(FORM_LOGIN, "No se pudo conectar con la base de datos. Intenta de nuevo.");
        }
    }

    // ---------- registro ----------

    public void registrar() throws IOException {
        FacesContext fc = FacesContext.getCurrentInstance();
        // Texto libre de la persona: se limpia para que no pueda inyectar HTML en las pantallas del personal.
        String nombre = Textos.limpiar(regNombre, 150);
        String tipo = Documentos.tipoValido(regTipoDocumento);
        String documento = Documentos.normalizar(Textos.limpiar(regDocumento, 20));

        if (nombre.isEmpty()) {
            error(FORM_REGISTRO, "El nombre es obligatorio.");
            return;
        }
        String errorDocumento = Documentos.validar(tipo, documento);
        if (errorDocumento != null) {
            error(FORM_REGISTRO, errorDocumento);
            return;
        }
        if (regPassword == null || regPassword.length() < 6) {
            error(FORM_REGISTRO, "La contraseña debe tener al menos 6 caracteres.");
            return;
        }

        try {
            if (DAO_CLIENTE.existeDni(documento)) {
                error(FORM_REGISTRO, "Ya existe una cuenta con ese documento. Intenta iniciar sesión.");
                return;
            }

            // Si ya compro como invitado, debe demostrar que esas compras son suyas antes de vincularlas.
            String validacion = "SIN_HISTORIAL";
            Optional<Invitado> invitado = DAO_INVITADO.buscarPorDocumento(documento);
            if (invitado.isPresent() && !invitado.get().isConvertido()) {
                int pedidosPrevios = DAO_INVITADO.contarPedidos(invitado.get().getId());
                if (pedidosPrevios > 0) {
                    String clave = "registro:" + documento;
                    if (LimiteIntentos.bloqueado(clave)) {
                        error(FORM_REGISTRO, "Demasiados intentos. Espera unos minutos o comunícate con la tienda.");
                        return;
                    }
                    Integer pedidoRef = parsearEntero(regPedidoRef);
                    BigDecimal totalRef = parsearMonto(regTotalRef);
                    if (pedidoRef == null || totalRef == null
                            || !DAO_INVITADO.verificarPedido(invitado.get().getId(), pedidoRef, totalRef)) {
                        LimiteIntentos.fallo(clave);
                        error(FORM_REGISTRO, "Ya compraste como invitado con este documento (" + pedidosPrevios
                                + " pedido(s)). Para vincularlos a tu cuenta escribe el número y el total de uno de "
                                + "tus pedidos, tal como figuran en tu comprobante.");
                        return;
                    }
                    LimiteIntentos.limpiar(clave);
                    validacion = "PEDIDO_ANTERIOR";
                }
            }

            Cliente c = new Cliente();
            c.setNombre(nombre);
            c.setTipoDocumento(tipo);
            c.setDni(documento);
            c.setTelefono(Textos.limpiar(regTelefono, 30));
            c.setDireccion(Textos.limpiar(regDireccion, 255));
            c.setEmail(Textos.limpiar(regEmail, 150));
            c.setPasswordHash(PasswordUtil.hash(regPassword));
            int vinculados = DAO_CLIENTE.altaConVinculo(c, true, validacion);
            LOG.info("Cliente registrado en la tienda (documento {}, {} pedido(s) vinculados)", documento, vinculados);
            Auditor.registrar(documento, Auditor.CLIENTE_REGISTRADO, "Tienda, " + vinculados + " pedido(s) vinculados");

            iniciarSesion(fc, c);
            fc.addMessage(null, new FacesMessage(FacesMessage.SEVERITY_INFO, "Cuenta creada correctamente."
                    + (vinculados > 0 ? " Vinculamos " + vinculados
                    + " pedido(s) de cuando comprabas como invitado a tu cuenta." : ""), null));
            volver(fc);
        } catch (SQLException e) {
            LOG.error("Error de base de datos al registrar un cliente", e);
            error(FORM_REGISTRO, "No se pudo crear la cuenta. Intenta de nuevo.");
        }
    }

    /**
     * Que pestana del modal debe mostrarse abierta al cargar la pagina: la del formulario que acaba de fallar
     * ("login" o "registro"). Vacio si el modal debe permanecer cerrado.
     */
    public String getAbrirModal() {
        FacesContext fc = FacesContext.getCurrentInstance();
        for (Iterator<String> it = fc.getClientIdsWithMessages(); it.hasNext(); ) {
            String id = it.next();
            if (id != null && id.startsWith(FORM_LOGIN)) {
                return "login";
            }
            if (id != null && id.startsWith(FORM_REGISTRO)) {
                return "registro";
            }
        }
        return "";
    }

    // ---------- apoyo ----------

    private void iniciarSesion(FacesContext fc, Cliente cliente) {
        ExternalContext ec = fc.getExternalContext();
        if (ec.getSession(false) != null) {
            ((HttpServletRequest) ec.getRequest()).changeSessionId(); // evita la fijacion de sesion
        }
        sesion.setCliente(cliente);
        sesion.setInvitadoReciente(null);
    }

    /** Vuelve a la pagina desde la que se abrio el modal (redireccion, para no reenviar el formulario). */
    private void volver(FacesContext fc) throws IOException {
        ExternalContext ec = fc.getExternalContext();
        ec.getFlash().setKeepMessages(true);
        ec.redirect(ec.getRequestContextPath() + fc.getViewRoot().getViewId());
    }

    private static void error(String idFormulario, String texto) {
        FacesContext.getCurrentInstance().addMessage(idFormulario,
                new FacesMessage(FacesMessage.SEVERITY_ERROR, texto, null));
    }

    private static Integer parsearEntero(String valor) {
        try {
            return valor == null ? null : Integer.valueOf(valor.trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static BigDecimal parsearMonto(String valor) {
        try {
            return valor == null || valor.isBlank() ? null : new BigDecimal(valor.trim().replace(',', '.'));
        } catch (NumberFormatException e) {
            return null;
        }
    }

    // ---------- getters / setters ----------

    public String getLoginDocumento() { return loginDocumento; }
    public void setLoginDocumento(String v) { this.loginDocumento = v; }
    public String getLoginPassword() { return loginPassword; }
    public void setLoginPassword(String v) { this.loginPassword = v; }
    public String getRegNombre() { return regNombre; }
    public void setRegNombre(String v) { this.regNombre = v; }
    public String getRegTipoDocumento() { return regTipoDocumento; }
    public void setRegTipoDocumento(String v) { this.regTipoDocumento = v; }
    public String getRegDocumento() { return regDocumento; }
    public void setRegDocumento(String v) { this.regDocumento = v; }
    public String getRegTelefono() { return regTelefono; }
    public void setRegTelefono(String v) { this.regTelefono = v; }
    public String getRegDireccion() { return regDireccion; }
    public void setRegDireccion(String v) { this.regDireccion = v; }
    public String getRegEmail() { return regEmail; }
    public void setRegEmail(String v) { this.regEmail = v; }
    public String getRegPassword() { return regPassword; }
    public void setRegPassword(String v) { this.regPassword = v; }
    public String getRegPedidoRef() { return regPedidoRef; }
    public void setRegPedidoRef(String v) { this.regPedidoRef = v; }
    public String getRegTotalRef() { return regTotalRef; }
    public void setRegTotalRef(String v) { this.regTotalRef = v; }
}
