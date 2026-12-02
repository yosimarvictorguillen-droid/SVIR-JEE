package com.svir.jee.util;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TextosTest {

    @Test
    @DisplayName("limpiar quita caracteres peligrosos, recorta y limita el largo")
    void limpiar() {
        assertEquals("Ana bPerez/b", Textos.limpiar("  Ana <b>Perez</b>  ", 50));
        assertEquals("", Textos.limpiar(null, 10));
        assertEquals("abcde", Textos.limpiar("abcdefgh", 5));
        assertEquals("", Textos.limpiar("<>&\"'`|", 10));
    }

    @Test
    @DisplayName("limpiar elimina el separador | de las observaciones")
    void limpiarSeparador() {
        assertEquals("Tel 999", Textos.limpiar("Tel| 999", 20));
    }

    @Test
    @DisplayName("mismoNombre ignora tildes y mayusculas; el nombre corto debe estar dentro del largo")
    void mismoNombre() {
        assertTrue(Textos.mismoNombre("Juan Perez", "JUAN PÉREZ LOPEZ"));
        assertTrue(Textos.mismoNombre("maria jose", "María  José"));
        assertFalse(Textos.mismoNombre("Juan Perez", "Pedro Gomez"));
        assertFalse(Textos.mismoNombre("", "Juan"));
        assertFalse(Textos.mismoNombre(null, "Juan"));
    }

    @Test
    @DisplayName("escapar convierte los caracteres especiales de HTML")
    void escapar() {
        assertEquals("&lt;script&gt;alert(&#39;x&#39;)&lt;/script&gt;", Textos.escapar("<script>alert('x')</script>"));
        assertEquals("a &amp; b &quot;c&quot;", Textos.escapar("a & b \"c\""));
        assertEquals("", Textos.escapar(null));
    }
}
