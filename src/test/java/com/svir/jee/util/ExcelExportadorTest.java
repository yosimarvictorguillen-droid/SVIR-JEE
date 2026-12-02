package com.svir.jee.util;

import com.svir.jee.model.EstadoPedido;
import com.svir.jee.model.Ingrediente;
import com.svir.jee.model.Pedido;
import com.svir.jee.model.Producto;
import com.svir.jee.model.TipoOrigenPedido;

import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ExcelExportadorTest {

    @Test
    @DisplayName("el reporte tiene 3 hojas y los datos de ventas y stock")
    void generaLibroConDatos() throws IOException {
        Pedido p = new Pedido();
        p.setId(7);
        p.setClienteNombre("Ana Perez");
        p.setClienteDocumento("12345678");
        p.setTotal(new BigDecimal("45.50"));
        p.setEstado(EstadoPedido.LISTO);
        p.setTipoOrigen(TipoOrigenPedido.TIENDA);
        p.setCreatedAt(LocalDateTime.of(2026, 11, 3, 10, 30));

        Producto prod = new Producto();
        prod.setNombre("Torta de chocolate");
        prod.setStock(1);
        prod.setStockMinimo(3);

        Ingrediente ing = new Ingrediente();
        ing.setNombre("Harina");
        ing.setUnidadMedida("kg");
        ing.setStock(new BigDecimal("2.5"));
        ing.setStockMinimo(new BigDecimal("5"));

        byte[] xlsx = ExcelExportador.reporte(LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 30),
                List.of(p), new BigDecimal("45.50"), List.of(prod), List.of(ing));

        try (Workbook libro = new XSSFWorkbook(new ByteArrayInputStream(xlsx))) {
            assertEquals(3, libro.getNumberOfSheets());

            Sheet ventas = libro.getSheet("Ventas");
            assertTrue(ventas.getRow(0).getCell(0).getStringCellValue().contains("2026-11-01"));
            assertEquals("N° pedido", ventas.getRow(2).getCell(0).getStringCellValue());
            assertEquals(7, (int) ventas.getRow(3).getCell(0).getNumericCellValue());
            assertEquals("Ana Perez", ventas.getRow(3).getCell(2).getStringCellValue());
            assertEquals("12345678", ventas.getRow(3).getCell(3).getStringCellValue());
            assertEquals("LISTO", ventas.getRow(3).getCell(5).getStringCellValue());
            assertEquals(45.50, ventas.getRow(3).getCell(6).getNumericCellValue(), 0.001);
            assertEquals(45.50, ventas.getRow(5).getCell(6).getNumericCellValue(), 0.001);

            assertEquals("Torta de chocolate",
                    libro.getSheet("Productos con stock bajo").getRow(1).getCell(0).getStringCellValue());
            assertEquals("Harina",
                    libro.getSheet("Ingredientes con stock bajo").getRow(1).getCell(0).getStringCellValue());
        }
    }

    @Test
    @DisplayName("sin datos igual se genera un libro valido")
    void generaLibroVacio() throws IOException {
        byte[] xlsx = ExcelExportador.reporte(LocalDate.now(), LocalDate.now(), List.of(), BigDecimal.ZERO,
                List.of(), List.of());
        try (Workbook libro = new XSSFWorkbook(new ByteArrayInputStream(xlsx))) {
            assertEquals(3, libro.getNumberOfSheets());
        }
    }

    @Test
    void nombreDeArchivo() {
        assertEquals("reporte-svir-2026-11-01_2026-11-30.xlsx",
                ExcelExportador.nombreArchivo(LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 30)));
    }
}
