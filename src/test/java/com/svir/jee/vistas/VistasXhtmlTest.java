package com.svir.jee.vistas;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.w3c.dom.Document;

import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Las paginas Facelets (*.xhtml) son XML: si falta un ">" o una comilla, Tomcat falla recien al abrir esa pagina
 * ("Error Parsing ... FaceletException"). Esta prueba las lee todas al construir el proyecto para detectar ese tipo
 * de error antes de desplegar.
 */
class VistasXhtmlTest {

    private static final Path RAIZ = Paths.get("src", "main", "webapp");

    @Test
    @DisplayName("todas las paginas .xhtml son XML bien formado")
    void xhtmlBienFormado() throws Exception {
        assertTrue(Files.isDirectory(RAIZ), "No se encontro " + RAIZ.toAbsolutePath());

        DocumentBuilderFactory fabrica = DocumentBuilderFactory.newInstance();
        fabrica.setNamespaceAware(true);
        fabrica.setValidating(false);
        // sin DTD externos: las paginas se leen sin salir a internet
        fabrica.setFeature("http://apache.org/xml/features/nonvalidating/load-external-dtd", false);

        List<String> errores = new ArrayList<>();
        int revisadas = 0;
        for (Path pagina : paginas()) {
            revisadas++;
            try {
                DocumentBuilder lector = fabrica.newDocumentBuilder();
                lector.setErrorHandler(null);
                Document doc = lector.parse(pagina.toFile());
                assertTrue(doc.getDocumentElement() != null);
            } catch (Exception e) {
                errores.add(RAIZ.relativize(pagina) + " -> " + e.getMessage());
            }
        }
        assertTrue(revisadas > 0, "No se encontro ninguna pagina .xhtml");
        assertTrue(errores.isEmpty(), "Paginas con XML mal formado:\n" + String.join("\n", errores));
    }

    @Test
    @DisplayName("las paginas del panel y de la tienda usan una plantilla existente")
    void plantillasExisten() throws Exception {
        for (Path pagina : paginas()) {
            String texto = Files.readString(pagina);
            int i = texto.indexOf("template=\"");
            if (i >= 0) {
                String ruta = texto.substring(i + 10, texto.indexOf('"', i + 10));
                assertFalse(ruta.isBlank(), "template vacio en " + pagina);
                assertTrue(Files.exists(RAIZ.resolve(ruta.substring(1))),
                        "La plantilla " + ruta + " de " + RAIZ.relativize(pagina) + " no existe");
            }
        }
    }

    @Test
    @DisplayName("ningun validador toma sus limites de la variable de fila de una tabla")
    void limitesDeValidadorNoDependenDeLaFila() throws Exception {
        // Los atributos de f:validate... se evaluan al crear la pagina, cuando la variable de fila aun no existe:
        // maximum="#{fila.stock}" queda en 0 y rechaza cualquier cantidad.
        Pattern variables = Pattern.compile("<(?:h:dataTable|ui:repeat)\\b[^>]*\\bvar=\"(\\w+)\"");
        Pattern limites = Pattern.compile("<f:validate\\w+\\b[^>]*\\b(?:minimum|maximum)=\"#\\{(\\w+)[.\\[]");
        List<String> errores = new ArrayList<>();
        for (Path pagina : paginas()) {
            String texto = Files.readString(pagina);
            Set<String> filas = new HashSet<>();
            Matcher v = variables.matcher(texto);
            while (v.find()) {
                filas.add(v.group(1));
            }
            Matcher l = limites.matcher(texto);
            while (l.find()) {
                if (filas.contains(l.group(1))) {
                    errores.add(RAIZ.relativize(pagina) + " -> " + l.group());
                }
            }
        }
        assertTrue(errores.isEmpty(), "Validadores con limites por fila:\n" + String.join("\n", errores));
    }

    private static List<Path> paginas() throws IOException {
        try (Stream<Path> todo = Files.walk(RAIZ)) {
            return todo.filter(p -> p.toString().endsWith(".xhtml")).sorted().toList();
        }
    }
}
