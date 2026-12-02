package com.svir.jee.dao;

import com.svir.jee.db.ConexionBD;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/**
 * Pruebas de integracion de los DAO (JDBC) contra la base reposteria_jee. Solo LEEN datos: no modifican nada.
 * Si MySQL no esta disponible, las pruebas se omiten en vez de fallar.
 */
class DaoLecturaTest {

    @BeforeAll
    static void hayBaseDeDatos() {
        boolean disponible;
        try (Connection con = ConexionBD.getInstancia().obtenerConexion()) {
            disponible = con.isValid(2);
        } catch (Exception e) {
            disponible = false;
        }
        assumeTrue(disponible, "MySQL no disponible: se omiten las pruebas de integracion de los DAO");
    }

    @Test
    @DisplayName("ProductoDAO lista productos, activos y stock bajo")
    void productos() throws Exception {
        ProductoDAO dao = new ProductoDAO();
        assertNotNull(dao.listarTodos());
        assertTrue(dao.listarActivos().size() <= dao.listarTodos().size());
        assertNotNull(dao.listarStockBajo());
    }

    @Test
    @DisplayName("IngredienteDAO y ClienteDAO listan sin error")
    void ingredientesYClientes() throws Exception {
        assertNotNull(new IngredienteDAO().listarTodos());
        assertNotNull(new ClienteDAO().listarTodos());
    }

    @Test
    @DisplayName("UsuarioDAO: existe al menos un usuario (el ADMIN inicial)")
    void usuarios() throws Exception {
        UsuarioDAO dao = new UsuarioDAO();
        assertTrue(dao.existeAlgunUsuario());
        assertTrue(dao.listarTodos().stream().anyMatch(u -> u.getRol() != null));
    }

    @Test
    @DisplayName("ReporteDAO: resumen del dashboard y total de ventas del mes")
    void reportes() throws Exception {
        ReporteDAO dao = new ReporteDAO();
        assertNotNull(dao.resumenDashboard());
        LocalDate hoy = LocalDate.now();
        assertNotNull(dao.totalVentasEnRango(hoy.withDayOfMonth(1), hoy));
    }

    @Test
    @DisplayName("PedidoDAO lista pedidos por rango de fechas")
    void pedidosPorRango() throws Exception {
        LocalDate hoy = LocalDate.now();
        assertNotNull(new PedidoDAO().listarPorRangoFechas(hoy.minusYears(1), hoy));
    }
}
