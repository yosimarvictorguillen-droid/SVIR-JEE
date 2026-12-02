package com.svir.jee.servlet;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.Map;

/**
 * La tienda publica ahora son paginas Jakarta Faces (/tienda/*.xhtml). Este servlet conserva las URL antiguas
 * (/home, /catalogo, /carrito, /checkout, /mis-pedidos) redirigiendolas a su pagina JSF, con la misma consulta
 * (por ejemplo /mis-pedidos?id=12), para que los enlaces y favoritos ya compartidos sigan funcionando.
 */
@WebServlet({"/home", "/catalogo", "/carrito", "/checkout", "/mis-pedidos"})
public class TiendaRedirectServlet extends HttpServlet {

    private static final Map<String, String> DESTINOS = Map.of(
            "/home", "/tienda/home.xhtml",
            "/catalogo", "/tienda/catalogo.xhtml",
            "/carrito", "/tienda/carrito.xhtml",
            "/checkout", "/tienda/checkout.xhtml",
            "/mis-pedidos", "/tienda/mis-pedidos.xhtml");

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        String destino = DESTINOS.getOrDefault(req.getServletPath(), "/tienda/home.xhtml");
        String consulta = req.getQueryString();
        resp.sendRedirect(req.getContextPath() + destino + (consulta == null ? "" : "?" + consulta));
    }
}
