package com.discoteca.gestion.entity;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Reglas simples del producto que no dependen de la base de datos. */
class ProductoTest {

    @Test
    @DisplayName("Un producto nuevo nace activo y con existencias en cero")
    void valoresPorDefecto() {
        Producto producto = new Producto();

        assertTrue(producto.isActivo());
        assertEquals(0, producto.getStock());
        assertEquals(BigDecimal.ZERO, producto.getPrecio());
    }

    @Test
    @DisplayName("El stock esta bajo cuando llega al minimo o lo baja")
    void stockBajo() {
        Producto producto = new Producto();
        producto.setStockMinimo(5);

        producto.setStock(6);
        assertFalse(producto.isStockBajo());

        producto.setStock(5);
        assertTrue(producto.isStockBajo());

        producto.setStock(0);
        assertTrue(producto.isStockBajo());
    }
}
