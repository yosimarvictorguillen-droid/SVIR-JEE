package com.svir.jee.util;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class PaginaTest {

    private static List<Integer> numeros(int n) {
        List<Integer> l = new ArrayList<>();
        for (int i = 1; i <= n; i++) {
            l.add(i);
        }
        return l;
    }

    @Test
    @DisplayName("25 elementos con 10 por pagina son 3 paginas; la ultima trae 5")
    void ultimaPagina() {
        Pagina<Integer> p = Pagina.de(numeros(25), "3");
        assertEquals(3, p.getTotalPaginas());
        assertEquals(3, p.getPagina());
        assertEquals(5, p.getItems().size());
        assertEquals(21, p.getItems().get(0));
        assertEquals(25, p.getTotal());
    }

    @Test
    @DisplayName("un parametro invalido o fuera de rango se corrige a una pagina valida")
    void parametroInvalido() {
        assertEquals(1, Pagina.de(numeros(25), "abc").getPagina());
        assertEquals(1, Pagina.de(numeros(25), null).getPagina());
        assertEquals(1, Pagina.de(numeros(25), "-4").getPagina());
        assertEquals(3, Pagina.de(numeros(25), "99").getPagina());
    }

    @Test
    @DisplayName("lista vacia: 1 pagina sin elementos")
    void vacia() {
        Pagina<Integer> p = Pagina.de(new ArrayList<>(), "1");
        assertEquals(1, p.getTotalPaginas());
        assertEquals(0, p.getItems().size());
    }

    @Test
    @DisplayName("deTotal calcula el OFFSET para la consulta SQL")
    void offset() {
        assertEquals(20, Pagina.<Integer>deTotal(35, "3").getOffset());
        assertEquals(0, Pagina.<Integer>deTotal(35, "1").getOffset());
    }
}
