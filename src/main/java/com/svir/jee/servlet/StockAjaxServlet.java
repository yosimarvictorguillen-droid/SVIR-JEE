package com.svir.jee.servlet;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.svir.jee.dao.IngredienteDAO;
import com.svir.jee.dao.ProductoDAO;
import com.svir.jee.model.Ingrediente;
import com.svir.jee.model.Producto;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Servlet llamado por Ajax (jQuery) desde el dashboard: devuelve en JSON los productos e ingredientes con stock bajo.
 * Esta bajo /app/*, asi que AuthFilter exige sesion del personal.
 */
@WebServlet("/app/ajax/stock-bajo")
public class StockAjaxServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;
    private static final Logger LOG = LoggerFactory.getLogger(StockAjaxServlet.class);
    private static final ObjectMapper JSON = new ObjectMapper();
    private static final ProductoDAO PRODUCTOS = new ProductoDAO();
    private static final IngredienteDAO INGREDIENTES = new IngredienteDAO();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        resp.setContentType("application/json");
        resp.setCharacterEncoding("UTF-8");
        try {
            Map<String, Object> respuesta = new LinkedHashMap<>();
            respuesta.put("productos", productos(PRODUCTOS.listarStockBajo()));
            respuesta.put("ingredientes", ingredientes(INGREDIENTES.listarStockBajo()));
            JSON.writeValue(resp.getWriter(), respuesta);
        } catch (SQLException e) {
            LOG.error("No se pudo consultar el stock bajo", e);
            resp.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            JSON.writeValue(resp.getWriter(), Map.of("error", "No se pudo consultar el stock."));
        }
    }

    static List<Map<String, Object>> productos(List<Producto> lista) {
        List<Map<String, Object>> filas = new ArrayList<>();
        for (Producto p : lista) {
            filas.add(fila(p.getNombre(), p.getStock(), p.getStockMinimo()));
        }
        return filas;
    }

    static List<Map<String, Object>> ingredientes(List<Ingrediente> lista) {
        List<Map<String, Object>> filas = new ArrayList<>();
        for (Ingrediente i : lista) {
            filas.add(fila(i.getNombre(), i.getStock(), i.getStockMinimo()));
        }
        return filas;
    }

    private static Map<String, Object> fila(String nombre, Number stock, Number minimo) {
        Map<String, Object> fila = new LinkedHashMap<>();
        fila.put("nombre", nombre);
        fila.put("stock", stock);
        fila.put("minimo", minimo);
        return fila;
    }
}
