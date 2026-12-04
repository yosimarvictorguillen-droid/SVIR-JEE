package com.svir.jee.filter;

import com.svir.jee.model.RolUsuario;
import com.svir.jee.model.Usuario;
import com.svir.jee.util.Auditor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.annotation.WebFilter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

/**
 * Controla acceso a los modulos internos (/app/*): exige sesion iniciada y,
 * ademas, valida que el rol del usuario tenga permiso sobre el modulo
 * solicitado (misma logica de roles que el SVIR original: ADMIN, VENTAS,
 * COCINA, REPARTIDOR).
 */
@WebFilter("/app/*")
public class AuthFilter implements Filter {

    private static final Logger LOG = LoggerFactory.getLogger(AuthFilter.class);

    private static final Map<String, Set<RolUsuario>> PERMISOS = new java.util.HashMap<>();

    static {
        PERMISOS.put("/app/dashboard", EnumSet.of(RolUsuario.ADMIN, RolUsuario.VENTAS, RolUsuario.COCINA, RolUsuario.REPARTIDOR));
        PERMISOS.put("/app/productos", EnumSet.of(RolUsuario.ADMIN, RolUsuario.VENTAS));
        PERMISOS.put("/app/ingredientes", EnumSet.of(RolUsuario.ADMIN, RolUsuario.COCINA));
        PERMISOS.put("/app/recetas", EnumSet.of(RolUsuario.ADMIN, RolUsuario.COCINA));
        PERMISOS.put("/app/producciones", EnumSet.of(RolUsuario.ADMIN, RolUsuario.COCINA));
        PERMISOS.put("/app/clientes", EnumSet.of(RolUsuario.ADMIN, RolUsuario.VENTAS));
        PERMISOS.put("/app/invitados", EnumSet.of(RolUsuario.ADMIN, RolUsuario.VENTAS));
        PERMISOS.put("/app/pedidos", EnumSet.of(RolUsuario.ADMIN, RolUsuario.VENTAS));
        PERMISOS.put("/app/pos", EnumSet.of(RolUsuario.ADMIN, RolUsuario.VENTAS));
        PERMISOS.put("/app/repartidor", EnumSet.of(RolUsuario.ADMIN, RolUsuario.VENTAS, RolUsuario.REPARTIDOR));
        PERMISOS.put("/app/movimientos", EnumSet.of(RolUsuario.ADMIN));
        PERMISOS.put("/app/usuarios", EnumSet.of(RolUsuario.ADMIN));
        PERMISOS.put("/app/reportes", EnumSet.of(RolUsuario.ADMIN));
        // Paginas Jakarta Faces (APF2): mismos roles que sus equivalentes JSP
        PERMISOS.put("/app/jsf/dashboard.xhtml", EnumSet.of(RolUsuario.ADMIN, RolUsuario.VENTAS, RolUsuario.COCINA, RolUsuario.REPARTIDOR));
        PERMISOS.put("/app/jsf/productos.xhtml", EnumSet.of(RolUsuario.ADMIN, RolUsuario.VENTAS));
        PERMISOS.put("/app/jsf/clientes.xhtml", EnumSet.of(RolUsuario.ADMIN, RolUsuario.VENTAS));
        PERMISOS.put("/app/jsf/invitados.xhtml", EnumSet.of(RolUsuario.ADMIN, RolUsuario.VENTAS));
        PERMISOS.put("/app/jsf/pedidos.xhtml", EnumSet.of(RolUsuario.ADMIN, RolUsuario.VENTAS));
        PERMISOS.put("/app/jsf/pos.xhtml", EnumSet.of(RolUsuario.ADMIN, RolUsuario.VENTAS));
        PERMISOS.put("/app/jsf/ingredientes.xhtml", EnumSet.of(RolUsuario.ADMIN, RolUsuario.COCINA));
        PERMISOS.put("/app/jsf/recetas.xhtml", EnumSet.of(RolUsuario.ADMIN, RolUsuario.COCINA));
        PERMISOS.put("/app/jsf/producciones.xhtml", EnumSet.of(RolUsuario.ADMIN, RolUsuario.COCINA));
        PERMISOS.put("/app/jsf/repartidor.xhtml", EnumSet.of(RolUsuario.ADMIN, RolUsuario.VENTAS, RolUsuario.REPARTIDOR));
        PERMISOS.put("/app/jsf/movimientos.xhtml", EnumSet.of(RolUsuario.ADMIN));
        PERMISOS.put("/app/jsf/usuarios.xhtml", EnumSet.of(RolUsuario.ADMIN));
        PERMISOS.put("/app/jsf/reportes.xhtml", EnumSet.of(RolUsuario.ADMIN));
        PERMISOS.put("/app/jsf/auditoria.xhtml", EnumSet.of(RolUsuario.ADMIN));
        // Pagina con BootsFaces y servlet que responde a las llamadas Ajax del dashboard
        PERMISOS.put("/app/jsf/inventario.xhtml", EnumSet.of(RolUsuario.ADMIN, RolUsuario.VENTAS));
        PERMISOS.put("/app/ajax/stock-bajo", EnumSet.of(RolUsuario.ADMIN, RolUsuario.VENTAS, RolUsuario.COCINA));
    }

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest req = (HttpServletRequest) request;
        HttpServletResponse resp = (HttpServletResponse) response;
        HttpSession session = req.getSession(false);
        Usuario usuario = session != null ? (Usuario) session.getAttribute("usuario") : null;

        String path = req.getServletPath();

        if (usuario == null) {
            String login = path.startsWith("/app/jsf/") ? "/jsf/login.xhtml?expirado=1" : "/login?expirado=1";
            resp.sendRedirect(req.getContextPath() + login);
            return;
        }

        Set<RolUsuario> rolesPermitidos = PERMISOS.get(path);
        if (rolesPermitidos != null && !rolesPermitidos.contains(usuario.getRol())) {
            LOG.warn("Acceso denegado: {} ({}) intentó entrar a {}", usuario.getEmail(), usuario.getRol(), path);
            Auditor.registrar(usuario.getEmail(), Auditor.ACCESO_DENEGADO, "Rol " + usuario.getRol() + " intentó entrar a " + path);
            // Cada panel devuelve a su propio dashboard
            String inicio = path.startsWith("/app/jsf/") ? "/app/jsf/dashboard.xhtml" : "/app/dashboard";
            resp.sendRedirect(req.getContextPath() + inicio + "?error=sin_permiso");
            return;
        }

        chain.doFilter(request, response);
    }
}
