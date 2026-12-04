package com.svir.jee.api;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.svir.jee.db.ConexionBD;
import com.svir.jee.model.EstadoPedido;
import com.svir.jee.model.RolUsuario;

import jakarta.ws.rs.core.SecurityContext;
import org.glassfish.jersey.internal.MapPropertiesDelegate;
import org.glassfish.jersey.jackson.JacksonFeature;
import org.glassfish.jersey.server.ApplicationHandler;
import org.glassfish.jersey.server.ContainerRequest;
import org.glassfish.jersey.server.ContainerResponse;
import org.glassfish.jersey.server.ResourceConfig;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.security.Principal;
import java.sql.Connection;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/**
 * Pruebas de la API REST. Jersey se ejecuta "en memoria" (ApplicationHandler: el mismo motor que corre en Tomcat, sin
 * abrir puertos ni necesitar un servidor) y se consultan los recursos publicos con peticiones GET reales; el JSON se
 * serializa con Jackson como en produccion. Las reglas de rol del PUT se prueban aparte.
 */
class ApiRestTest {

    private static final ObjectMapper JSON = new ObjectMapper();
    private static final URI BASE = URI.create("http://localhost/api/");
    private static ApplicationHandler jersey;
    private static boolean hayBd;

    @BeforeAll
    static void levantar() {
        try (Connection con = ConexionBD.getInstancia().obtenerConexion()) {
            hayBd = con.isValid(2);
        } catch (Exception e) {
            hayBd = false;
        }
        // Solo los recursos publicos: PedidoAdminResource necesita un contenedor servlet (HttpServletRequest)
        jersey = new ApplicationHandler(new ResourceConfig(ProductoResource.class, PedidoResource.class, DocumentoResource.class)
                .register(JacksonFeature.class));
    }

    /** Respuesta de la API ya serializada. */
    private record Respuesta(int estado, String tipo, String cuerpo) {
    }

    private static Respuesta get(String ruta) throws Exception {
        ContainerRequest peticion = new ContainerRequest(BASE, BASE.resolve("." + ruta), "GET", sinSeguridad(),
                new MapPropertiesDelegate(), null);
        ByteArrayOutputStream salida = new ByteArrayOutputStream();
        ContainerResponse r = jersey.apply(peticion, salida).get();
        return new Respuesta(r.getStatus(), String.valueOf(r.getMediaType()), salida.toString(StandardCharsets.UTF_8));
    }

    private static Respuesta post(String ruta, String json) throws Exception {
        ContainerRequest peticion = new ContainerRequest(BASE, BASE.resolve("." + ruta), "POST", sinSeguridad(),
                new MapPropertiesDelegate(), null);
        peticion.header("Content-Type", "application/json");
        peticion.setEntityStream(new ByteArrayInputStream(json.getBytes(StandardCharsets.UTF_8)));
        ByteArrayOutputStream salida = new ByteArrayOutputStream();
        ContainerResponse r = jersey.apply(peticion, salida).get();
        return new Respuesta(r.getStatus(), String.valueOf(r.getMediaType()), salida.toString(StandardCharsets.UTF_8));
    }

    private static SecurityContext sinSeguridad() {
        return new SecurityContext() {
            @Override public Principal getUserPrincipal() { return null; }
            @Override public boolean isUserInRole(String role) { return false; }
            @Override public boolean isSecure() { return false; }
            @Override public String getAuthenticationScheme() { return null; }
        };
    }

    @Test
    @DisplayName("GET /api/productos devuelve un arreglo JSON con los datos publicos de cada producto")
    void listarProductos() throws Exception {
        assumeTrue(hayBd, "MySQL no disponible");
        Respuesta r = get("/productos");
        assertEquals(200, r.estado());
        assertTrue(r.tipo().startsWith("application/json"), r.tipo());
        JsonNode arreglo = JSON.readTree(r.cuerpo());
        assertTrue(arreglo.isArray());
        for (JsonNode p : arreglo) {
            assertTrue(p.hasNonNull("id") && p.hasNonNull("nombre") && p.hasNonNull("precio"));
            assertTrue(p.has("disponible"));
            assertTrue(!p.has("stockMinimo") && !p.has("createdAt"), "el DTO no debe exponer campos internos");
        }
    }

    @Test
    @DisplayName("GET /api/productos/{id} devuelve el producto o 404 con JSON")
    void productoPorId() throws Exception {
        assumeTrue(hayBd, "MySQL no disponible");
        JsonNode lista = JSON.readTree(get("/productos").cuerpo());
        if (lista.size() > 0) {
            int id = lista.get(0).get("id").asInt();
            Respuesta r = get("/productos/" + id);
            assertEquals(200, r.estado());
            assertEquals(id, JSON.readTree(r.cuerpo()).get("id").asInt());
        }
        Respuesta noExiste = get("/productos/999999999");
        assertEquals(404, noExiste.estado());
        assertNotNull(JSON.readTree(noExiste.cuerpo()).get("error"));
    }

    @Test
    @DisplayName("GET /api/pedidos/{id}/estado responde 404 si no existe y rechaza ids que no son numeros")
    void estadoDePedido() throws Exception {
        assumeTrue(hayBd, "MySQL no disponible");
        assertEquals(404, get("/pedidos/999999999/estado").estado());
        assertEquals(404, get("/pedidos/abc/estado").estado());
    }

    @Test
    @DisplayName("un intento de inyeccion SQL en la ruta no devuelve datos ni error de servidor")
    void inyeccionEnRuta() throws Exception {
        assumeTrue(hayBd, "MySQL no disponible");
        int codigo = get("/productos/1%20OR%201=1").estado();
        assertTrue(codigo == 404 || codigo == 400, "codigo inesperado: " + codigo);
    }

    // ---------- POST de validacion de documento (sin base de datos) ----------

    @Test
    @DisplayName("POST /api/documentos/validar acepta un DNI de 8 digitos")
    void documentoValido() throws Exception {
        Respuesta r = post("/documentos/validar", "{\"tipo\":\"DNI\",\"documento\":\"12345678\"}");
        assertEquals(200, r.estado(), r.cuerpo());
        assertTrue(JSON.readTree(r.cuerpo()).get("valido").asBoolean());
    }

    @Test
    @DisplayName("POST /api/documentos/validar explica por que un documento no es valido")
    void documentoInvalido() throws Exception {
        Respuesta r = post("/documentos/validar", "{\"tipo\":\"DNI\",\"documento\":\"12' OR '1'='1\"}");
        assertEquals(200, r.estado(), r.cuerpo());
        JsonNode cuerpo = JSON.readTree(r.cuerpo());
        assertTrue(!cuerpo.get("valido").asBoolean());
        assertTrue(cuerpo.get("mensaje").asText().contains("DNI"));
    }

    // ---------- reglas de rol del PUT (sin servidor ni base de datos) ----------

    @Test
    @DisplayName("ADMIN y VENTAS pueden dejar el pedido en cualquier estado de avance")
    void rolesAdminYVentas() {
        for (EstadoPedido e : new EstadoPedido[]{EstadoPedido.PENDIENTE, EstadoPedido.PREPARACION, EstadoPedido.LISTO,
                EstadoPedido.EN_CAMINO, EstadoPedido.ENTREGADO}) {
            assertNull(PedidoAdminResource.autorizar(RolUsuario.ADMIN, e));
            assertNull(PedidoAdminResource.autorizar(RolUsuario.VENTAS, e));
        }
    }

    @Test
    @DisplayName("el REPARTIDOR solo puede marcar EN_CAMINO y ENTREGADO; COCINA no puede cambiar pedidos")
    void rolesRepartidorYCocina() {
        assertNull(PedidoAdminResource.autorizar(RolUsuario.REPARTIDOR, EstadoPedido.EN_CAMINO));
        assertNull(PedidoAdminResource.autorizar(RolUsuario.REPARTIDOR, EstadoPedido.ENTREGADO));
        assertNotNull(PedidoAdminResource.autorizar(RolUsuario.REPARTIDOR, EstadoPedido.LISTO));
        assertNotNull(PedidoAdminResource.autorizar(RolUsuario.COCINA, EstadoPedido.LISTO));
    }

    @Test
    @DisplayName("el cuerpo del PUT solo acepta estados de avance; CANCELADO y textos raros se rechazan")
    void estadosPermitidos() {
        assertEquals(EstadoPedido.LISTO, PedidoAdminResource.parsear(" listo "));
        assertNull(PedidoAdminResource.parsear("CANCELADO"));
        assertNull(PedidoAdminResource.parsear("PARCIAL"));
        assertNull(PedidoAdminResource.parsear("'; DROP TABLE pedidos;--"));
        assertNull(PedidoAdminResource.parsear(null));
    }
}
