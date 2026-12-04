package com.svir.jee.util;

import com.google.common.base.Splitter;
import com.google.common.base.Strings;
import org.apache.commons.lang3.StringUtils;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/** Utilidades para texto libre que escribe el usuario (usa Guava y Apache Commons Lang). */
public final class Textos {

    private static final DateTimeFormatter FECHA_HORA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private Textos() {
    }

    /**
     * Quita los caracteres con los que se podria inyectar HTML en pantallas que imprimen el texto
     * sin escapar (< > & " ' `) y el separador "|" de las observaciones; recorta espacios y largo.
     * Devuelve "" si el texto es nulo o queda vacio.
     */
    public static String limpiar(String texto, int maximo) {
        String limpio = Strings.nullToEmpty(texto).replaceAll("[<>&\"'`|]", "").trim();
        return StringUtils.left(limpio, maximo).trim();
    }

    /**
     * Si dos nombres corresponden a la misma persona: sin tildes ni mayusculas, todas las palabras del nombre mas
     * corto deben estar en el mas largo ("Juan Perez" coincide con "Juan Perez Lopez", pero no con "Pedro Gomez").
     */
    public static boolean mismoNombre(String a, String b) {
        java.util.Set<String> ta = palabras(a);
        java.util.Set<String> tb = palabras(b);
        if (ta.isEmpty() || tb.isEmpty()) {
            return false;
        }
        return ta.size() <= tb.size() ? tb.containsAll(ta) : ta.containsAll(tb);
    }

    private static java.util.Set<String> palabras(String nombre) {
        java.util.Set<String> set = new java.util.HashSet<>();
        if (nombre == null) {
            return set;
        }
        String base = StringUtils.stripAccents(nombre).toLowerCase(java.util.Locale.ROOT).replaceAll("[^a-z0-9ñ ]", " ");
        for (String p : Splitter.on(' ').omitEmptyStrings().trimResults().split(base)) {
            set.add(p);
        }
        return set;
    }

    /** Fecha y hora para las pantallas, como en el panel JSF: "02/12/2026 14:58". "-" si no hay fecha. */
    public static String fechaHora(LocalDateTime fecha) {
        return fecha == null ? "-" : FECHA_HORA.format(fecha);
    }

    /** Solo la fecha: "02/12/2026". "-" si no hay fecha. */
    public static String fecha(LocalDateTime fecha) {
        return fecha == null ? "-" : FECHA.format(fecha);
    }

    /** Escapa HTML para imprimir en una pagina texto que NO paso por {@link #limpiar} (por ejemplo parametros de la URL). */
    public static String escapar(String texto) {
        if (texto == null) {
            return "";
        }
        return texto.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
                .replace("\"", "&quot;").replace("'", "&#39;");
    }
}
