package com.discoteca.gestion.entity;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

/** Composicion de una venta y calculo de subtotales. */
class VentaTest {

    @Test
    @DisplayName("Agregar un detalle enlaza ambos lados de la relacion")
    void agregarDetalle() {
        Venta venta = new Venta();
        DetalleVenta detalle = new DetalleVenta();

        venta.agregarDetalle(detalle);

        assertSame(venta, detalle.getVenta());
        assertEquals(1, venta.getDetalles().size());
    }

    @Test
    @DisplayName("El subtotal es precio unitario por cantidad")
    void subtotal() {
        DetalleVenta detalle = new DetalleVenta();
        detalle.setPrecioUnitario(new BigDecimal("12500.00"));
        detalle.setCantidad(3);

        detalle.recalcularSubtotal();

        assertEquals(new BigDecimal("37500.00"), detalle.getSubtotal());
    }

    @Test
    @DisplayName("El codigo legible se arma con cinco digitos")
    void codigo() {
        Venta venta = new Venta();
        venta.setId(7L);

        assertEquals("VTA-00007", venta.getCodigo());
    }
}
