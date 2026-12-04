package com.svir.jee.api;

import com.svir.jee.util.Documentos;

import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

/**
 * Validacion del formato de un documento: {@code POST /api/documentos/validar} con cuerpo
 * {@code {"tipo":"DNI","documento":"12345678"}}. La usa el checkout (jQuery) para avisar antes de confirmar el pedido.
 *
 * <p>Es publica y <b>no consulta la base de datos</b>: solo revisa el formato, asi que no permite averiguar si un
 * documento esta registrado. La validacion definitiva la sigue haciendo el servidor al confirmar el pedido.</p>
 */
@Path("/documentos")
@Consumes(MediaType.APPLICATION_JSON)
@Produces(MediaType.APPLICATION_JSON)
public class DocumentoResource {

    /** Cuerpo de la peticion. */
    public static class DocumentoRequest {
        private String tipo;
        private String documento;

        public String getTipo() { return tipo; }
        public void setTipo(String tipo) { this.tipo = tipo; }
        public String getDocumento() { return documento; }
        public void setDocumento(String documento) { this.documento = documento; }
    }

    /** Respuesta: si es valido y, cuando no lo es, el motivo. */
    public static class Resultado {
        private final boolean valido;
        private final String mensaje;

        Resultado(String error) {
            this.valido = error == null;
            this.mensaje = error;
        }

        public boolean isValido() { return valido; }
        public String getMensaje() { return mensaje; }
    }

    @POST
    @Path("/validar")
    public Response validar(DocumentoRequest cuerpo) {
        if (cuerpo == null) {
            return Response.status(Response.Status.BAD_REQUEST)
                    .entity(new ErrorDTO("Envía el tipo y el número de documento.")).build();
        }
        return Response.ok(new Resultado(Documentos.validar(cuerpo.getTipo(), cuerpo.getDocumento()))).build();
    }
}
