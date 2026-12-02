package com.svir.jee.db;

import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.Persistence;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.HashMap;
import java.util.Map;

/**
 * Fabrica unica (singleton) de EntityManager para la unidad de persistencia "svirPU" (META-INF/persistence.xml).
 *
 * <p>El EntityManagerFactory es costoso de crear y seguro entre hilos, por eso se crea una sola vez y de forma
 * perezosa (la primera vez que se necesita). Cada operacion pide su propio EntityManager con {@link #nuevo()},
 * que NO es seguro entre hilos y debe cerrarse al terminar. La URL, el usuario y la clave salen de
 * {@link ConexionBD} (db.properties), asi no se repiten en persistence.xml.</p>
 */
public final class JpaUtil {

    private static final Logger LOG = LoggerFactory.getLogger(JpaUtil.class);
    public static final String UNIDAD = "svirPU";

    private static EntityManagerFactory fabrica;

    private JpaUtil() {
    }

    private static synchronized EntityManagerFactory fabrica() {
        if (fabrica == null || !fabrica.isOpen()) {
            ConexionBD bd = ConexionBD.getInstancia();
            Map<String, Object> propiedades = new HashMap<>();
            propiedades.put("jakarta.persistence.jdbc.url", bd.getUrl());
            propiedades.put("jakarta.persistence.jdbc.user", bd.getUsuario());
            propiedades.put("jakarta.persistence.jdbc.password", bd.getPassword());
            propiedades.put("jakarta.persistence.jdbc.driver", "com.mysql.cj.jdbc.Driver");
            fabrica = Persistence.createEntityManagerFactory(UNIDAD, propiedades);
            LOG.info("Unidad de persistencia JPA '{}' lista", UNIDAD);
        }
        return fabrica;
    }

    /** Nuevo EntityManager; quien lo pide debe cerrarlo (try/finally). */
    public static EntityManager nuevo() {
        return fabrica().createEntityManager();
    }

    /** Cierra la fabrica al detener la aplicacion (lo llama AppStartupListener). */
    public static synchronized void cerrar() {
        if (fabrica != null && fabrica.isOpen()) {
            fabrica.close();
            LOG.info("Unidad de persistencia JPA '{}' cerrada", UNIDAD);
        }
        fabrica = null;
    }
}
