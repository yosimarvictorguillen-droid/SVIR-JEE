package com.svir.jee.bean;

import com.svir.jee.dao.AuditoriaDAO;
import com.svir.jee.model.Auditoria;
import com.svir.jee.util.Textos;

import jakarta.faces.view.ViewScoped;
import jakarta.inject.Named;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.Serializable;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Managed Bean de la bitacora de auditoria (datos leidos con JPA). Hereda de {@link ListadoBase} el filtro por texto
 * y la paginacion; ademas filtra por tipo de evento y rango de fechas (se aplican en la consulta JPQL).
 */
@Named
@ViewScoped
public class AuditoriaBean extends ListadoBase<Auditoria> implements Serializable {

    private static final long serialVersionUID = 1L;
    private static final Logger LOG = LoggerFactory.getLogger(AuditoriaBean.class);
    private static final AuditoriaDAO DAO = new AuditoriaDAO();
    private static final int LIMITE = 1000;

    private transient List<String> acciones;

    @Override
    protected List<Auditoria> cargar() throws SQLException {
        Map<String, String> f = getSel();
        try {
            return DAO.buscar(null, f.get("accion"), fecha(f.get("desde")), fecha(f.get("hasta")), LIMITE);
        } catch (RuntimeException e) {
            // PersistenceException (JPA): se informa con el mismo mensaje que los errores de JDBC
            LOG.error("No se pudo leer la bitacora de auditoria", e);
            throw new SQLException("Error de JPA", e);
        }
    }

    @Override
    protected String textoBusqueda(Auditoria a) {
        return a.getUsuario() + " " + a.getAccion() + " " + texto(a.getDetalle());
    }

    /** Tipos de evento para el filtro desplegable. */
    public List<String> getAcciones() {
        if (acciones == null) {
            try {
                acciones = DAO.acciones();
            } catch (RuntimeException e) {
                LOG.error("No se pudieron leer los tipos de evento de auditoria", e);
                acciones = List.of();
            }
        }
        return acciones;
    }

    private static LocalDate fecha(String texto) {
        if (texto == null || texto.isBlank()) {
            return null;
        }
        try {
            return LocalDate.parse(Textos.limpiar(texto, 10).toLowerCase(Locale.ROOT));
        } catch (DateTimeParseException e) {
            return null;
        }
    }
}
