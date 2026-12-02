package com.svir.jee.util;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class FiltrosTest {

    @Test
    void queryOmiteVaciosYCodificaValores() {
        assertEquals("q=ana+lopez&estado=LISTO", Filtros.query("q", "ana lopez", "desde", "", "estado", "LISTO", "hasta", null));
        assertEquals("", Filtros.query());
    }

    @Test
    void queryCodificaCaracteresEspeciales() {
        assertEquals("q=a%26b%3Dc", Filtros.query("q", "a&b=c"));
    }

    @Test
    void selMarcaLaOpcionActual() {
        assertEquals("selected", Filtros.sel("LISTO", "LISTO"));
        assertEquals("", Filtros.sel("LISTO", "PENDIENTE"));
        assertEquals("", Filtros.sel(null, "PENDIENTE"));
    }
}
