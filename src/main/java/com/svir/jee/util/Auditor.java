package com.svir.jee.util;

import com.svir.jee.dao.AuditoriaDAO;
import com.svir.jee.model.Auditoria;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Atajo para dejar un evento en la bitacora de auditoria. Es "mejor esfuerzo": si la base de datos o JPA fallan,
 * el error solo se registra en el log y nunca interrumpe la operacion del usuario (iniciar sesion, comprar, etc.).
 */
public final class Auditor {

    private static final Logger LOG = LoggerFactory.getLogger(Auditor.class);
    private static final AuditoriaDAO DAO = new AuditoriaDAO();

    public static final String LOGIN_OK = "LOGIN_OK";
    public static final String LOGIN_FALLIDO = "LOGIN_FALLIDO";
    public static final String LOGIN_BLOQUEADO = "LOGIN_BLOQUEADO";
    public static final String ACCESO_DENEGADO = "ACCESO_DENEGADO";
    public static final String CLIENTE_REGISTRADO = "CLIENTE_REGISTRADO";
    public static final String PEDIDO_TIENDA = "PEDIDO_TIENDA";
    public static final String REPORTE_EXCEL = "REPORTE_EXCEL";
    public static final String API_ESTADO_PEDIDO = "API_ESTADO_PEDIDO";

    private Auditor() {
    }

    /** Propiedad del sistema para apagar la bitacora (las pruebas automaticas la activan para no escribir en la base). */
    static final String PROPIEDAD_APAGADO = "svir.auditoria.apagada";

    public static void registrar(String usuario, String accion, String detalle) {
        if (Boolean.getBoolean(PROPIEDAD_APAGADO)) {
            return;
        }
        try {
            DAO.guardar(new Auditoria(
                    Textos.limpiar(usuario == null || usuario.isBlank() ? "anonimo" : usuario, 150),
                    accion,
                    Textos.limpiar(detalle, 500)));
        } catch (RuntimeException e) {
            LOG.warn("No se pudo guardar el evento de auditoria {} ({})", accion, e.toString());
        }
    }
}
