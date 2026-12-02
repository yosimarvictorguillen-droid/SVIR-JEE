package com.svir.jee.util;

import com.google.common.cache.Cache;
import com.google.common.cache.CacheBuilder;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Duration;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Limita los intentos fallidos de verificacion (por ejemplo al vincular los pedidos de un invitado o al iniciar
 * sesion), para que no se pueda adivinar un numero de pedido o una clave probando uno tras otro. Maximo 5 fallos
 * cada 15 minutos por clave.
 *
 * <p>Usa un {@link Cache} de Google Guava con {@code expireAfterWrite}: el contador se crea con el primer fallo y
 * solo se incrementa despues (no se vuelve a escribir en el cache), por lo que la ventana de 15 minutos corre desde
 * el primer fallo y la entrada se elimina sola al vencer.</p>
 */
public final class LimiteIntentos {

    private static final Logger LOG = LoggerFactory.getLogger(LimiteIntentos.class);

    static final int MAXIMO = 5;
    private static final Duration VENTANA = Duration.ofMinutes(15);

    private static volatile Cache<String, AtomicInteger> intentos = crearCache(VENTANA);

    private LimiteIntentos() {
    }

    private static Cache<String, AtomicInteger> crearCache(Duration ventana) {
        return CacheBuilder.newBuilder().expireAfterWrite(ventana).maximumSize(10_000).build();
    }

    /** Solo para pruebas: reinicia el cache con otra duracion de ventana. */
    static void reiniciar(Duration ventana) {
        intentos = crearCache(ventana);
    }

    public static boolean bloqueado(String clave) {
        AtomicInteger fallos = intentos.getIfPresent(clave);
        return fallos != null && fallos.get() >= MAXIMO;
    }

    public static void fallo(String clave) {
        try {
            int total = intentos.get(clave, AtomicInteger::new).incrementAndGet();
            if (total == MAXIMO) {
                LOG.warn("Clave bloqueada por {} intentos fallidos: {}", MAXIMO, clave);
            }
        } catch (ExecutionException e) {
            LOG.error("No se pudo registrar el intento fallido de {}", clave, e);
        }
    }

    public static void limpiar(String clave) {
        intentos.invalidate(clave);
    }
}
