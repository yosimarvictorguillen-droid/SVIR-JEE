package com.svir.jee.filter;

import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.annotation.WebFilter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/**
 * Cabeceras HTTP de seguridad en todas las respuestas (hallazgo de las pruebas de seguridad):
 * <ul>
 *   <li>{@code X-Content-Type-Options: nosniff}: el navegador no adivina el tipo de los archivos.</li>
 *   <li>{@code X-Frame-Options: SAMEORIGIN}: la aplicacion no puede incrustarse en otro sitio (clickjacking).</li>
 *   <li>{@code Referrer-Policy}: no se filtra la URL completa a otros dominios.</li>
 *   <li>{@code Permissions-Policy}: solo la propia pagina usa la geolocalizacion (checkout con delivery).</li>
 *   <li>{@code Cache-Control: no-store} en el panel interno: tras cerrar sesion, el boton Atras no muestra datos.</li>
 * </ul>
 */
@WebFilter("/*")
public class SecurityHeadersFilter implements Filter {

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest req = (HttpServletRequest) request;
        HttpServletResponse resp = (HttpServletResponse) response;

        resp.setHeader("X-Content-Type-Options", "nosniff");
        resp.setHeader("X-Frame-Options", "SAMEORIGIN");
        resp.setHeader("Referrer-Policy", "strict-origin-when-cross-origin");
        resp.setHeader("Permissions-Policy", "geolocation=(self), camera=(), microphone=()");

        String ruta = req.getServletPath();
        if (ruta.startsWith("/app/") || ruta.equals("/login") || ruta.startsWith("/jsf/")) {
            resp.setHeader("Cache-Control", "no-store");
            resp.setHeader("Pragma", "no-cache");
        }
        chain.doFilter(request, response);
    }
}
