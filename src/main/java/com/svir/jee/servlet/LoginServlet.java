package com.svir.jee.servlet;

import com.svir.jee.dao.UsuarioDAO;
import com.svir.jee.model.Usuario;
import com.svir.jee.util.Auditor;
import com.svir.jee.util.LimiteIntentos;
import com.svir.jee.util.PasswordUtil;
import com.svir.jee.util.Textos;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.sql.SQLException;
import java.util.Optional;

/** Muestra el formulario de login y valida credenciales contra la tabla usuarios. */
@WebServlet("/login")
public class LoginServlet extends HttpServlet {

    private static final Logger LOG = LoggerFactory.getLogger(LoginServlet.class);

    private final UsuarioDAO usuarioDAO = new UsuarioDAO();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        HttpSession session = req.getSession(false);
        if (session != null && session.getAttribute("usuario") != null) {
            resp.sendRedirect(req.getContextPath() + "/app/dashboard");
            return;
        }
        RequestDispatcher rd = req.getRequestDispatcher("/WEB-INF/views/login.jsp");
        rd.forward(req, resp);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        String email = Textos.limpiar(req.getParameter("email"), 100);
        String password = req.getParameter("password");
        String clave = "login:" + email.toLowerCase(java.util.Locale.ROOT);

        try {
            if (LimiteIntentos.bloqueado(clave)) {
                LOG.warn("Inicio de sesion bloqueado por exceso de intentos: {} (IP {})", email, req.getRemoteAddr());
                Auditor.registrar(email, Auditor.LOGIN_BLOQUEADO, "Panel JSP, IP " + req.getRemoteAddr());
                req.setAttribute("error", "Demasiados intentos fallidos. Espera 15 minutos e intenta de nuevo.");
                req.setAttribute("email", email);
                req.getRequestDispatcher("/WEB-INF/views/login.jsp").forward(req, resp);
                return;
            }
            Optional<Usuario> encontrado = usuarioDAO.buscarPorEmail(email);
            if (encontrado.isEmpty()
                    || !encontrado.get().isActivo()
                    || !PasswordUtil.verificar(password, encontrado.get().getPasswordHash())) {
                LimiteIntentos.fallo(clave);
                LOG.warn("Inicio de sesion fallido: {} (IP {})", email, req.getRemoteAddr());
                Auditor.registrar(email, Auditor.LOGIN_FALLIDO, "Panel JSP, IP " + req.getRemoteAddr());
                req.setAttribute("error", "Correo o contraseña incorrectos.");
                req.setAttribute("email", email);
                req.getRequestDispatcher("/WEB-INF/views/login.jsp").forward(req, resp);
                return;
            }

            Usuario usuario = encontrado.get();
            LimiteIntentos.limpiar(clave);
            // Evita la fijacion de sesion: si ya habia una sesion, se le cambia el identificador al autenticar
            if (req.getSession(false) != null) {
                req.changeSessionId();
            }
            HttpSession session = req.getSession(true);
            session.setAttribute("usuario", usuario);
            session.setMaxInactiveInterval(60 * 60); // 1 hora
            LOG.info("Inicio de sesion: {} ({})", usuario.getEmail(), usuario.getRol());
            Auditor.registrar(usuario.getEmail(), Auditor.LOGIN_OK, "Panel JSP, rol " + usuario.getRol());

            resp.sendRedirect(req.getContextPath() + "/app/dashboard");
        } catch (SQLException e) {
            LOG.error("Error de base de datos en el inicio de sesion", e);
            req.setAttribute("error", "No se pudo conectar con la base de datos. Intenta de nuevo mas tarde.");
            req.getRequestDispatcher("/WEB-INF/views/login.jsp").forward(req, resp);
        }
    }
}
