package com.svir.jee.bean;

import com.svir.jee.dao.UsuarioDAO;
import com.svir.jee.model.Usuario;
import com.svir.jee.util.Auditor;
import com.svir.jee.util.LimiteIntentos;
import com.svir.jee.util.PasswordUtil;
import com.svir.jee.util.Textos;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import jakarta.enterprise.context.RequestScoped;
import jakarta.faces.application.FacesMessage;
import jakarta.faces.context.FacesContext;
import jakarta.inject.Named;
import jakarta.servlet.http.HttpSession;

import java.sql.SQLException;
import java.util.Optional;

/**
 * Managed Bean del login JSF. Guarda al usuario en la misma sesion HTTP
 * ("usuario") que usa el login JSP, asi AuthFilter protege ambos paneles.
 */
@Named
@RequestScoped
public class LoginBean {

    private static final Logger LOG = LoggerFactory.getLogger(LoginBean.class);

    private final UsuarioDAO usuarioDAO = new UsuarioDAO();

    private String email;
    private String password;

    /** Devuelve un "outcome" resuelto por las reglas de navegacion de faces-config.xml. */
    public String ingresar() {
        FacesContext fc = FacesContext.getCurrentInstance();
        String correo = Textos.limpiar(email, 100);
        String clave = "login:" + correo.toLowerCase(java.util.Locale.ROOT);
        try {
            if (LimiteIntentos.bloqueado(clave)) {
                LOG.warn("Inicio de sesion JSF bloqueado por exceso de intentos: {}", correo);
                Auditor.registrar(correo, Auditor.LOGIN_BLOQUEADO, "Panel JSF");
                fc.addMessage(null, new FacesMessage(FacesMessage.SEVERITY_ERROR,
                        "Demasiados intentos fallidos. Espera 15 minutos e intenta de nuevo.", null));
                return null;
            }
            Optional<Usuario> encontrado = usuarioDAO.buscarPorEmail(correo);
            if (encontrado.isEmpty()
                    || !encontrado.get().isActivo()
                    || !PasswordUtil.verificar(password, encontrado.get().getPasswordHash())) {
                LimiteIntentos.fallo(clave);
                LOG.warn("Inicio de sesion JSF fallido: {}", correo);
                Auditor.registrar(correo, Auditor.LOGIN_FALLIDO, "Panel JSF");
                fc.addMessage(null, new FacesMessage(FacesMessage.SEVERITY_ERROR,
                        "Correo o contraseña incorrectos.", null));
                return null;
            }
            LimiteIntentos.limpiar(clave);
            // Evita la fijacion de sesion: se cambia el identificador de una sesion previa al autenticar
            if (fc.getExternalContext().getSession(false) != null) {
                ((jakarta.servlet.http.HttpServletRequest) fc.getExternalContext().getRequest()).changeSessionId();
            }
            HttpSession session = (HttpSession) fc.getExternalContext().getSession(true);
            session.setAttribute("usuario", encontrado.get());
            session.setMaxInactiveInterval(60 * 60);
            LOG.info("Inicio de sesion JSF: {} ({})", encontrado.get().getEmail(), encontrado.get().getRol());
            Auditor.registrar(encontrado.get().getEmail(), Auditor.LOGIN_OK, "Panel JSF, rol " + encontrado.get().getRol());
            return "dashboard";
        } catch (SQLException e) {
            LOG.error("Error de base de datos en el inicio de sesion JSF", e);
            fc.addMessage(null, new FacesMessage(FacesMessage.SEVERITY_ERROR,
                    "Error de conexión con la base de datos.", null));
            return null;
        }
    }

    public String salir() {
        FacesContext.getCurrentInstance().getExternalContext().invalidateSession();
        return "login";
    }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }
}
