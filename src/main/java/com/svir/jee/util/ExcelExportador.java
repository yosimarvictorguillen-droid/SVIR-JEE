package com.svir.jee.util;

import com.svir.jee.model.Ingrediente;
import com.svir.jee.model.Pedido;
import com.svir.jee.model.Producto;

import org.apache.poi.ss.usermodel.BorderStyle;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.DataFormat;
import org.apache.poi.ss.usermodel.FillPatternType;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.IndexedColors;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Genera con Apache POI el reporte de la tienda en Excel (.xlsx): ventas del rango de fechas y alertas de stock bajo.
 * Lo usan el panel JSP (ReporteServlet) y el panel JSF (ReporteBean).
 */
public final class ExcelExportador {

    public static final String CONTENT_TYPE = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";

    private static final DateTimeFormatter FECHA_HORA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private ExcelExportador() {
    }

    /** Nombre sugerido del archivo, por ejemplo "reporte-svir-2026-11-01_2026-11-20.xlsx". */
    public static String nombreArchivo(LocalDate desde, LocalDate hasta) {
        return "reporte-svir-" + desde + "_" + hasta + ".xlsx";
    }

    public static byte[] reporte(LocalDate desde, LocalDate hasta, List<Pedido> pedidos, BigDecimal totalVentas,
                                 List<Producto> productosStockBajo, List<Ingrediente> ingredientesStockBajo)
            throws IOException {
        try (Workbook libro = new XSSFWorkbook(); ByteArrayOutputStream salida = new ByteArrayOutputStream()) {
            Estilos estilos = new Estilos(libro);
            hojaVentas(libro, estilos, desde, hasta, pedidos, totalVentas);
            hojaStockProductos(libro, estilos, productosStockBajo);
            hojaStockIngredientes(libro, estilos, ingredientesStockBajo);
            libro.write(salida);
            return salida.toByteArray();
        }
    }

    private static void hojaVentas(Workbook libro, Estilos e, LocalDate desde, LocalDate hasta,
                                   List<Pedido> pedidos, BigDecimal totalVentas) {
        Sheet hoja = libro.createSheet("Ventas");
        Row titulo = hoja.createRow(0);
        celda(titulo, 0, "Ventas del " + desde + " al " + hasta, e.titulo);
        // El título ocupa A1:G1 combinadas para que no ensanche la columna A al ajustar los anchos
        hoja.addMergedRegion(new CellRangeAddress(0, 0, 0, 6));

        encabezado(hoja.createRow(2), e, "N° pedido", "Fecha", "Comprador", "Documento", "Origen", "Estado", "Total (S/)");
        int fila = 3;
        for (Pedido p : pedidos) {
            Row r = hoja.createRow(fila++);
            celda(r, 0, p.getId() == null ? 0 : p.getId(), e.entero);
            celda(r, 1, p.getCreatedAt() == null ? "" : p.getCreatedAt().format(FECHA_HORA), e.texto);
            celda(r, 2, p.getClienteNombre() != null ? p.getClienteNombre() : p.getNombreInvitado(), e.texto);
            celda(r, 3, p.getDocumentoComprador(), e.texto);
            celda(r, 4, p.getTipoOrigen() == null ? "" : p.getTipoOrigen().name(), e.texto);
            celda(r, 5, p.getEstado() == null ? "" : p.getEstado().name(), e.texto);
            celda(r, 6, p.getTotal(), e.dinero);
        }
        Row total = hoja.createRow(fila + 1);
        celda(total, 5, "Total de ventas", e.negrita);
        celda(total, 6, totalVentas, e.dineroNegrita);
        ajustarColumnas(hoja, 7);
    }

    private static void hojaStockProductos(Workbook libro, Estilos e, List<Producto> productos) {
        Sheet hoja = libro.createSheet("Productos con stock bajo");
        encabezado(hoja.createRow(0), e, "Producto", "Stock", "Stock mínimo");
        int fila = 1;
        for (Producto p : productos) {
            Row r = hoja.createRow(fila++);
            celda(r, 0, p.getNombre(), e.texto);
            celda(r, 1, p.getStock(), e.entero);
            celda(r, 2, p.getStockMinimo(), e.entero);
        }
        ajustarColumnas(hoja, 3);
    }

    private static void hojaStockIngredientes(Workbook libro, Estilos e, List<Ingrediente> ingredientes) {
        Sheet hoja = libro.createSheet("Ingredientes con stock bajo");
        encabezado(hoja.createRow(0), e, "Ingrediente", "Unidad", "Stock", "Stock mínimo");
        int fila = 1;
        for (Ingrediente i : ingredientes) {
            Row r = hoja.createRow(fila++);
            celda(r, 0, i.getNombre(), e.texto);
            celda(r, 1, i.getUnidadMedida(), e.texto);
            celda(r, 2, i.getStock(), e.decimal);
            celda(r, 3, i.getStockMinimo(), e.decimal);
        }
        ajustarColumnas(hoja, 4);
    }

    /** Ajusta cada columna a su contenido y le deja un margen, porque el ajuste automático corta los textos largos. */
    private static void ajustarColumnas(Sheet hoja, int cantidad) {
        for (int c = 0; c < cantidad; c++) {
            hoja.autoSizeColumn(c);
            // El ancho se mide en 1/256 de carácter; Excel admite hasta 255 caracteres
            hoja.setColumnWidth(c, Math.min(hoja.getColumnWidth(c) + 3 * 256, 255 * 256));
        }
    }

    private static void encabezado(Row fila, Estilos e, String... titulos) {
        for (int i = 0; i < titulos.length; i++) {
            celda(fila, i, titulos[i], e.encabezado);
        }
    }

    private static void celda(Row fila, int columna, String valor, CellStyle estilo) {
        Cell c = fila.createCell(columna);
        c.setCellValue(valor == null ? "" : valor);
        c.setCellStyle(estilo);
    }

    private static void celda(Row fila, int columna, int valor, CellStyle estilo) {
        Cell c = fila.createCell(columna);
        c.setCellValue(valor);
        c.setCellStyle(estilo);
    }

    private static void celda(Row fila, int columna, BigDecimal valor, CellStyle estilo) {
        Cell c = fila.createCell(columna);
        c.setCellValue(valor == null ? 0d : valor.doubleValue());
        c.setCellStyle(estilo);
    }

    /** Estilos del libro (se crean una sola vez porque Excel limita la cantidad de estilos distintos). */
    private static final class Estilos {
        final CellStyle titulo;
        final CellStyle encabezado;
        final CellStyle texto;
        final CellStyle entero;
        final CellStyle decimal;
        final CellStyle dinero;
        final CellStyle negrita;
        final CellStyle dineroNegrita;

        Estilos(Workbook libro) {
            DataFormat formato = libro.createDataFormat();
            Font fuenteNegrita = libro.createFont();
            fuenteNegrita.setBold(true);
            Font fuenteTitulo = libro.createFont();
            fuenteTitulo.setBold(true);
            fuenteTitulo.setFontHeightInPoints((short) 14);

            titulo = libro.createCellStyle();
            titulo.setFont(fuenteTitulo);

            encabezado = libro.createCellStyle();
            encabezado.setFont(fuenteNegrita);
            encabezado.setFillForegroundColor(IndexedColors.GREY_25_PERCENT.getIndex());
            encabezado.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            encabezado.setBorderBottom(BorderStyle.THIN);

            texto = libro.createCellStyle();

            entero = libro.createCellStyle();
            entero.setDataFormat(formato.getFormat("0"));

            decimal = libro.createCellStyle();
            decimal.setDataFormat(formato.getFormat("#,##0.00"));

            dinero = libro.createCellStyle();
            dinero.setDataFormat(formato.getFormat("\"S/\" #,##0.00"));

            negrita = libro.createCellStyle();
            negrita.setFont(fuenteNegrita);

            dineroNegrita = libro.createCellStyle();
            dineroNegrita.setFont(fuenteNegrita);
            dineroNegrita.setDataFormat(formato.getFormat("\"S/\" #,##0.00"));
        }
    }
}
