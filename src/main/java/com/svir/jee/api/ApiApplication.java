package com.svir.jee.api;

import jakarta.ws.rs.ApplicationPath;
import org.glassfish.jersey.jackson.JacksonFeature;
import org.glassfish.jersey.server.ResourceConfig;

/**
 * API REST de SVIR-JEE (Jakarta REST sobre Jersey). Todas las rutas cuelgan de {@code /api}:
 * <ul>
 *   <li>{@code GET /api/productos} y {@code GET /api/productos/{id}}: catalogo publico.</li>
 *   <li>{@code GET /api/pedidos/{id}/estado}: estado publico de un pedido (sin datos personales).</li>
 *   <li>{@code PUT /api/pedidos/{id}/estado}: cambio de estado, solo personal con sesion iniciada.</li>
 *   <li>{@code POST /api/documentos/validar}: formato del documento (lo usa el checkout).</li>
 * </ul>
 * Jersey registra esta aplicacion solo al encontrar la anotacion {@link ApplicationPath}.
 */
@ApplicationPath("/api")
public class ApiApplication extends ResourceConfig {

    public ApiApplication() {
        packages("com.svir.jee.api");
        register(JacksonFeature.class);
    }
}
