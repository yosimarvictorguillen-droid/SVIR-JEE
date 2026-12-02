package com.svir.jee.util;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PasswordUtilTest {

    @Test
    @DisplayName("el hash BCrypt no guarda la clave en texto plano y se verifica")
    void hashYVerificar() {
        String hash = PasswordUtil.hash("Clave123!");
        assertNotEquals("Clave123!", hash);
        assertTrue(hash.startsWith("$2a$"));
        assertTrue(PasswordUtil.verificar("Clave123!", hash));
        assertFalse(PasswordUtil.verificar("clave123!", hash));
    }

    @Test
    @DisplayName("la misma clave genera hashes distintos (sal aleatoria)")
    void salAleatoria() {
        assertNotEquals(PasswordUtil.hash("igual"), PasswordUtil.hash("igual"));
    }

    @Test
    @DisplayName("valores nulos nunca autentican")
    void nulos() {
        assertFalse(PasswordUtil.verificar(null, PasswordUtil.hash("x")));
        assertFalse(PasswordUtil.verificar("x", null));
    }
}
