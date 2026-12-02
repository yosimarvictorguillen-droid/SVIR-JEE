package com.svir.jee.seguridad;

import com.svir.jee.dao.ClienteDAO;
import com.svir.jee.dao.UsuarioDAO;
import com.svir.jee.db.ConexionBD;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.sql.Connection;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/**
 * Prueba de seguridad: los DAO usan PreparedStatement, por lo que los payloads clasicos de inyeccion SQL
 * se tratan como texto y no devuelven filas ni rompen la consulta. Solo lectura.
 */
class InyeccionSqlTest {

    private static final String[] PAYLOADS = {
            "' OR '1'='1",
            "' OR 1=1 --",
            "admin@dulcemomento.com'--",
            "'; DROP TABLE usuarios; --",
            "\" OR \"\"=\"",
            "1' UNION SELECT NULL,NULL,NULL --"
    };

    @BeforeAll
    static void hayBaseDeDatos() {
        boolean disponible;
        try (Connection con = ConexionBD.getInstancia().obtenerConexion()) {
            disponible = con.isValid(2);
        } catch (Exception e) {
            disponible = false;
        }
        assumeTrue(disponible, "MySQL no disponible: se omiten las pruebas de inyeccion SQL");
    }

    @Test
    @DisplayName("buscar usuario por email con payloads SQL no devuelve ningun usuario")
    void usuarioPorEmail() throws Exception {
        UsuarioDAO dao = new UsuarioDAO();
        for (String payload : PAYLOADS) {
            assertTrue(dao.buscarPorEmail(payload).isEmpty(), "Payload aceptado: " + payload);
        }
        // La tabla sigue existiendo y con datos: ningun DROP se ejecuto
        assertTrue(dao.existeAlgunUsuario());
    }

    @Test
    @DisplayName("buscar cliente por documento con payloads SQL no devuelve ningun cliente")
    void clientePorDocumento() throws Exception {
        ClienteDAO dao = new ClienteDAO();
        for (String payload : PAYLOADS) {
            assertTrue(dao.buscarPorDni(payload).isEmpty(), "Payload aceptado: " + payload);
        }
    }
}
