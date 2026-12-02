package com.svir.jee.servlet;

import com.svir.jee.dao.IngredienteDAO;
import com.svir.jee.dao.PedidoDAO;
import com.svir.jee.dao.ProductoDAO;
import com.svir.jee.dao.ReporteDAO;
import com.svir.jee.util.Auditor;
import com.svir.jee.util.ExcelExportador;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.sql.SQLException;
import java.time.LocalDate;

/**
 * Reporte de ventas por rango de fechas (parametros por GET: desde, hasta)
 * y reporte de stock bajo de productos e ingredientes.
 */
@WebServlet("/app/reportes")
public class ReporteServlet extends HttpServlet {

    private static final Logger LOG = LoggerFactory.getLogger(ReporteServlet.class);

    private final PedidoDAO pedidoDAO = new PedidoDAO();
    private final ProductoDAO productoDAO = new ProductoDAO();
    private final IngredienteDAO ingredienteDAO = new IngredienteDAO();
    private final ReporteDAO reporteDAO = new ReporteDAO();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        try {
            LocalDate hoy = LocalDate.now();
            LocalDate desde = parseFecha(req.getParameter("desde"), hoy.withDayOfMonth(1));
            LocalDate hasta = parseFecha(req.getParameter("hasta"), hoy);

            var pedidos = pedidoDAO.listarPorRangoFechas(desde, hasta);
            var totalVentas = reporteDAO.totalVentasEnRango(desde, hasta);
            var productosBajos = productoDAO.listarStockBajo();
            var ingredientesBajos = ingredienteDAO.listarStockBajo();

            if ("excel".equals(req.getParameter("formato"))) {
                byte[] xlsx = ExcelExportador.reporte(desde, hasta, pedidos, totalVentas, productosBajos, ingredientesBajos);
                resp.setContentType(ExcelExportador.CONTENT_TYPE);
                resp.setHeader("Content-Disposition",
                        "attachment; filename=\"" + ExcelExportador.nombreArchivo(desde, hasta) + "\"");
                resp.setContentLength(xlsx.length);
                resp.getOutputStream().write(xlsx);
                LOG.info("Reporte Excel descargado ({} a {}, {} pedidos)", desde, hasta, pedidos.size());
                Object quien = req.getSession().getAttribute("usuario");
                Auditor.registrar(quien instanceof com.svir.jee.model.Usuario u ? u.getEmail() : null, Auditor.REPORTE_EXCEL,
                        desde + " a " + hasta);
                return;
            }

            req.setAttribute("desde", desde);
            req.setAttribute("hasta", hasta);
            req.setAttribute("pedidosRango", pedidos);
            req.setAttribute("totalVentasRango", totalVentas);
            req.setAttribute("productosStockBajo", productosBajos);
            req.setAttribute("ingredientesStockBajo", ingredientesBajos);

            req.getRequestDispatcher("/WEB-INF/views/reportes.jsp").forward(req, resp);
        } catch (SQLException e) {
            throw new ServletException("Error generando los reportes", e);
        }
    }

    private LocalDate parseFecha(String valor, LocalDate porDefecto) {
        if (valor == null || valor.isBlank()) {
            return porDefecto;
        }
        try {
            return LocalDate.parse(valor);
        } catch (Exception e) {
            return porDefecto;
        }
    }
}
