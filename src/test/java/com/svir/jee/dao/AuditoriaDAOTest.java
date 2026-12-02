package com.svir.jee.dao;

import com.svir.jee.db.ConexionBD;
import com.svir.jee.db.JpaUtil;
import com.svir.jee.model.Auditoria;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/**
 * Prueba de integracion de JPA (persistence.xml + entidad Auditoria + AuditoriaDAO) contra MySQL.
 * Solo escribe una fila de prueba con un tipo de evento propio ("PRUEBA_JUNIT") y la borra al terminar.
 * Si MySQL no esta disponible, se omite.
 */
class AuditoriaDAOTest {

    private static final String ACCION = "PRUEBA_JUNIT";
    private final AuditoriaDAO dao = new AuditoriaDAO();

    @BeforeAll
    static void prepararTabla() throws Exception {
        boolean disponible;
        try (Connection con = ConexionBD.getInstancia().obtenerConexion()) {
            disponible = con.isValid(2);
            if (disponible) {
                // Misma sentencia que AppStartupListener: la tabla puede no existir si la app nunca arranco
                con.createStatement().executeUpdate("CREATE TABLE IF NOT EXISTS auditoria ("
                        + "id BIGINT AUTO_INCREMENT PRIMARY KEY, fecha DATETIME(6) NOT NULL, "
                        + "usuario VARCHAR(150) NOT NULL, accion VARCHAR(40) NOT NULL, detalle VARCHAR(500) NULL, "
                        + "INDEX idx_auditoria_fecha (fecha), INDEX idx_auditoria_accion (accion)) ENGINE=InnoDB");
            }
        } catch (Exception e) {
            disponible = false;
        }
        assumeTrue(disponible, "MySQL no disponible: se omite la prueba de JPA");
    }

    @AfterAll
    static void cerrar() {
        JpaUtil.cerrar();
    }

    @Test
    @DisplayName("JPA guarda un evento, lo encuentra con filtros JPQL y se puede borrar")
    void guardarBuscarYEliminar() {
        Auditoria guardado = dao.guardar(new Auditoria("junit@prueba", ACCION, "Evento de prueba 100% % _ literal"));
        try {
            assertNotNull(guardado.getId());
            assertNotNull(guardado.getFecha(), "@PrePersist debe poner la fecha");

            List<Auditoria> porAccion = dao.buscar(null, ACCION, null, null, 10);
            assertTrue(porAccion.stream().anyMatch(a -> a.getId().equals(guardado.getId())));

            List<Auditoria> porTexto = dao.buscar("100% %", ACCION, LocalDate.now(), LocalDate.now(), 10);
            assertEquals(1, porTexto.stream().filter(a -> a.getId().equals(guardado.getId())).count());

            // Los comodines de LIKE se escapan: "%%%" no lista todo
            assertTrue(dao.buscar("%%%", ACCION, null, null, 10).isEmpty());

            assertTrue(dao.acciones().contains(ACCION));
            assertTrue(dao.contar() >= 1);
        } finally {
            dao.eliminar(guardado.getId());
        }
        assertTrue(dao.buscar(null, ACCION, null, null, 10).isEmpty(), "la fila de prueba debe haberse borrado");
    }

    @Test
    @DisplayName("un texto con comillas no rompe la consulta (parametros JPQL, sin concatenar)")
    void textoConComillas() {
        assertTrue(dao.buscar("' OR '1'='1", ACCION, null, null, 10).isEmpty());
    }
}
