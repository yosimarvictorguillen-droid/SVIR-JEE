package com.svir.jee.util;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Pruebas del limite de intentos fallidos (proteccion contra fuerza bruta). */
class LimiteIntentosTest {

    @BeforeEach
    void reiniciar() {
        LimiteIntentos.reiniciar(Duration.ofMinutes(15));
    }

    @Test
    @DisplayName("se bloquea al llegar al quinto fallo, no antes")
    void bloqueaAlQuintoFallo() {
        for (int i = 1; i < LimiteIntentos.MAXIMO; i++) {
            LimiteIntentos.fallo("a");
            assertFalse(LimiteIntentos.bloqueado("a"), "no debe bloquear con " + i + " fallos");
        }
        LimiteIntentos.fallo("a");
        assertTrue(LimiteIntentos.bloqueado("a"));
    }

    @Test
    @DisplayName("el bloqueo es por clave: otra clave sigue libre")
    void independientePorClave() {
        for (int i = 0; i < LimiteIntentos.MAXIMO; i++) {
            LimiteIntentos.fallo("a");
        }
        assertTrue(LimiteIntentos.bloqueado("a"));
        assertFalse(LimiteIntentos.bloqueado("b"));
    }

    @Test
    @DisplayName("limpiar (login correcto) quita el bloqueo")
    void limpiarDesbloquea() {
        for (int i = 0; i < LimiteIntentos.MAXIMO; i++) {
            LimiteIntentos.fallo("a");
        }
        LimiteIntentos.limpiar("a");
        assertFalse(LimiteIntentos.bloqueado("a"));
    }

    @Test
    @DisplayName("al vencer la ventana el contador se reinicia solo")
    void vencimiento() throws InterruptedException {
        LimiteIntentos.reiniciar(Duration.ofMillis(150));
        for (int i = 0; i < LimiteIntentos.MAXIMO; i++) {
            LimiteIntentos.fallo("a");
        }
        assertTrue(LimiteIntentos.bloqueado("a"));
        Thread.sleep(400);
        assertFalse(LimiteIntentos.bloqueado("a"));
    }
}
