package com.svir.jee.util;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class DocumentosTest {

    @Test
    @DisplayName("normalizar quita espacios y guiones y pasa a mayusculas")
    void normalizar() {
        assertEquals("AB12345678", Documentos.normalizar(" ab-12 345-678 "));
        assertEquals("", Documentos.normalizar(null));
        assertEquals("", Documentos.normalizar("  - "));
    }

    @Test
    @DisplayName("tipoValido devuelve DNI si el tipo es desconocido o nulo")
    void tipoValido() {
        assertEquals("CE", Documentos.tipoValido(" ce "));
        assertEquals("PASAPORTE", Documentos.tipoValido("pasaporte"));
        assertEquals("DNI", Documentos.tipoValido("LICENCIA"));
        assertEquals("DNI", Documentos.tipoValido(null));
    }

    @Test
    @DisplayName("DNI: exactamente 8 digitos")
    void validarDni() {
        assertNull(Documentos.validar("DNI", "12345678"));
        assertNull(Documentos.validar("DNI", "1234 5678"));
        assertNotNull(Documentos.validar("DNI", "1234567"));
        assertNotNull(Documentos.validar("DNI", "123456789"));
        assertNotNull(Documentos.validar("DNI", "1234567A"));
    }

    @Test
    @DisplayName("Carne de extranjeria: 9 a 12 letras o numeros")
    void validarCe() {
        assertNull(Documentos.validar("CE", "ABC123456"));
        assertNotNull(Documentos.validar("CE", "ABC12345"));
        assertNotNull(Documentos.validar("CE", "ABCDEFGHIJKLM"));
    }

    @Test
    @DisplayName("Pasaporte: 6 a 12 letras o numeros")
    void validarPasaporte() {
        assertNull(Documentos.validar("PASAPORTE", "P123456"));
        assertNotNull(Documentos.validar("PASAPORTE", "P1234"));
    }

    @Test
    @DisplayName("Documento vacio es obligatorio")
    void validarVacio() {
        assertEquals("El documento es obligatorio.", Documentos.validar("DNI", ""));
        assertEquals("El documento es obligatorio.", Documentos.validar("DNI", null));
    }

    @Test
    @DisplayName("La lista de tipos es inmutable (Guava ImmutableList)")
    void tiposInmutables() {
        assertThrows(UnsupportedOperationException.class, () -> Documentos.TIPOS.add("OTRO"));
    }

    @Test
    void etiquetas() {
        assertEquals("DNI", Documentos.etiqueta("DNI"));
        assertEquals("Carne de extranjeria", Documentos.etiqueta("CE"));
        assertEquals("Pasaporte", Documentos.etiqueta("PASAPORTE"));
    }
}
