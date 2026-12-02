package com.svir.jee.seguridad;

import com.svir.jee.filter.SecurityHeadersFilter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Prueba de seguridad: todas las respuestas llevan las cabeceras de proteccion del navegador. */
class CabecerasSeguridadTest {

    private final SecurityHeadersFilter filtro = new SecurityHeadersFilter();

    private HttpServletResponse ejecutar(String ruta) throws Exception {
        HttpServletRequest req = mock(HttpServletRequest.class);
        HttpServletResponse resp = mock(HttpServletResponse.class);
        FilterChain cadena = mock(FilterChain.class);
        when(req.getServletPath()).thenReturn(ruta);
        filtro.doFilter(req, resp, cadena);
        verify(cadena).doFilter(req, resp);
        return resp;
    }

    @Test
    @DisplayName("toda respuesta lleva nosniff, SAMEORIGIN y Referrer-Policy")
    void cabecerasBasicas() throws Exception {
        HttpServletResponse resp = ejecutar("/tienda/home.xhtml");
        verify(resp).setHeader("X-Content-Type-Options", "nosniff");
        verify(resp).setHeader("X-Frame-Options", "SAMEORIGIN");
        verify(resp).setHeader("Referrer-Policy", "strict-origin-when-cross-origin");
    }

    @Test
    @DisplayName("el panel interno no se guarda en cache del navegador")
    void panelSinCache() throws Exception {
        verify(ejecutar("/app/pedidos")).setHeader("Cache-Control", "no-store");
        verify(ejecutar("/login")).setHeader("Cache-Control", "no-store");
    }

    @Test
    @DisplayName("la tienda publica y las imagenes si pueden usar cache")
    void tiendaConCache() throws Exception {
        verify(ejecutar("/uploads/productos/torta.jpg"), never()).setHeader("Cache-Control", "no-store");
        verify(ejecutar("/tienda/catalogo.xhtml"), never()).setHeader("Cache-Control", "no-store");
    }
}
