package com.svir.jee.seguridad;

import com.svir.jee.util.Textos;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;

/** Prueba de seguridad: el texto libre del usuario no puede inyectar HTML ni JavaScript. */
class XssTest {

    private static final String[] PAYLOADS = {
            "<script>alert(1)</script>",
            "\"><img src=x onerror=alert(1)>",
            "'><svg/onload=alert(1)>",
            "<iframe src=javascript:alert(1)>",
            "`<b onmouseover=alert(1)>x</b>"
    };

    @Test
    @DisplayName("limpiar elimina < > & comillas y comilla invertida")
    void limpiarQuitaCaracteresPeligrosos() {
        for (String payload : PAYLOADS) {
            String limpio = Textos.limpiar(payload, 200);
            assertFalse(limpio.matches(".*[<>&\"'`].*"), "Quedo un caracter peligroso en: " + limpio);
        }
    }

    @Test
    @DisplayName("escapar deja el HTML como texto inofensivo")
    void escaparNeutralizaHtml() {
        for (String payload : PAYLOADS) {
            String escapado = Textos.escapar(payload);
            assertFalse(escapado.contains("<"), "Quedo un < en: " + escapado);
            assertFalse(escapado.contains(">"), "Quedo un > en: " + escapado);
            assertFalse(escapado.contains("\""), "Quedo una comilla en: " + escapado);
        }
    }
}
