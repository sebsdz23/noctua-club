package com.discoteca.gestion.util;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * Conversion de los codigos que se teclean en taquilla y en la puerta.
 * No requiere base de datos.
 */
class CodigoUtilTest {

    @Test
    @DisplayName("Acepta el codigo completo, el numero solo y el prefijo en minusculas")
    void codigosValidos() {
        assertEquals(12L, CodigoUtil.idReserva("RES-00012"));
        assertEquals(12L, CodigoUtil.idReserva("12"));
        assertEquals(12L, CodigoUtil.idReserva("res-0012"));
        assertEquals(12L, CodigoUtil.idReserva("  RES-12  "));
        assertEquals(7L, CodigoUtil.idEntrada("ENT-00007"));
        assertEquals(7L, CodigoUtil.idEntrada("7"));
    }

    @Test
    @DisplayName("Un codigo mal formado no produce identificador")
    void codigosInvalidos() {
        assertNull(CodigoUtil.idReserva(null));
        assertNull(CodigoUtil.idReserva(""));
        assertNull(CodigoUtil.idReserva("abc"));
        assertNull(CodigoUtil.idReserva("RES-"));
        assertNull(CodigoUtil.idReserva("RES-12A"));
        assertNull(CodigoUtil.idEntrada("RES-00001"));
        assertNull(CodigoUtil.idEntrada("1234567890123"));
    }
}
