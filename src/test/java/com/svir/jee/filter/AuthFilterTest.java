package com.svir.jee.filter;

import com.svir.jee.model.RolUsuario;
import com.svir.jee.model.Usuario;

import jakarta.servlet.FilterChain;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Pruebas de control de acceso por rol (seguridad): AuthFilter protege /app/* y /app/jsf/*. */
class AuthFilterTest {

    private final AuthFilter filtro = new AuthFilter();

    private void peticion(String servletPath, RolUsuario rol, boolean conSesion, String esperadoRedirect,
                          boolean debePasar) throws Exception {
        HttpServletRequest req = mock(HttpServletRequest.class);
        HttpServletResponse resp = mock(HttpServletResponse.class);
        FilterChain cadena = mock(FilterChain.class);
        HttpSession sesion = mock(HttpSession.class);

        when(req.getServletPath()).thenReturn(servletPath);
        when(req.getContextPath()).thenReturn("/svir-jee");
        if (conSesion) {
            Usuario u = new Usuario();
            u.setEmail("prueba@dulcemomento.com");
            u.setRol(rol);
            when(sesion.getAttribute("usuario")).thenReturn(u);
            when(req.getSession(false)).thenReturn(sesion);
        } else {
            when(req.getSession(false)).thenReturn(null);
        }

        filtro.doFilter(req, resp, cadena);

        if (debePasar) {
            verify(cadena).doFilter(req, resp);
            verify(resp, never()).sendRedirect(any());
        } else {
            verify(cadena, never()).doFilter(any(), any());
            verify(resp).sendRedirect(esperadoRedirect);
        }
    }

    @Test
    @DisplayName("sin sesion se redirige al login JSP")
    void sinSesionJsp() throws Exception {
        peticion("/app/productos", null, false, "/svir-jee/login?expirado=1", false);
    }

    @Test
    @DisplayName("sin sesion en una pagina JSF se redirige al login JSF")
    void sinSesionJsf() throws Exception {
        peticion("/app/jsf/productos.xhtml", null, false, "/svir-jee/jsf/login.xhtml?expirado=1", false);
    }

    @Test
    @DisplayName("un usuario de COCINA no puede entrar a Usuarios ni a Reportes")
    void cocinaNoEntraAAdministracion() throws Exception {
        String destino = "/svir-jee/app/dashboard?error=sin_permiso";
        peticion("/app/usuarios", RolUsuario.COCINA, true, destino, false);
        peticion("/app/reportes", RolUsuario.COCINA, true, destino, false);
        // Desde el panel JSF se vuelve al dashboard JSF, no al del panel JSP
        peticion("/app/jsf/usuarios.xhtml", RolUsuario.COCINA, true,
                "/svir-jee/app/jsf/dashboard.xhtml?error=sin_permiso", false);
    }

    @Test
    @DisplayName("un REPARTIDOR no puede ver Pedidos ni el POS")
    void repartidorRestringido() throws Exception {
        String destino = "/svir-jee/app/dashboard?error=sin_permiso";
        peticion("/app/pedidos", RolUsuario.REPARTIDOR, true, destino, false);
        peticion("/app/jsf/pos.xhtml", RolUsuario.REPARTIDOR, true,
                "/svir-jee/app/jsf/dashboard.xhtml?error=sin_permiso", false);
    }

    @Test
    @DisplayName("ADMIN accede a todos los modulos")
    void adminAccedeATodo() throws Exception {
        peticion("/app/usuarios", RolUsuario.ADMIN, true, null, true);
        peticion("/app/reportes", RolUsuario.ADMIN, true, null, true);
        peticion("/app/jsf/movimientos.xhtml", RolUsuario.ADMIN, true, null, true);
    }

    @Test
    @DisplayName("cada rol entra a su modulo permitido")
    void rolesEnSuModulo() throws Exception {
        peticion("/app/ingredientes", RolUsuario.COCINA, true, null, true);
        peticion("/app/pos", RolUsuario.VENTAS, true, null, true);
        peticion("/app/repartidor", RolUsuario.REPARTIDOR, true, null, true);
        peticion("/app/dashboard", RolUsuario.REPARTIDOR, true, null, true);
    }
}
