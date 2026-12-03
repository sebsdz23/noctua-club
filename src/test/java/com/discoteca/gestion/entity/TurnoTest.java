package com.discoteca.gestion.entity;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Estado inicial y transicion basica de un turno. */
class TurnoTest {

    @Test
    @DisplayName("Un turno nuevo esta abierto y marcado para el indice unico")
    void naceAbierto() {
        Turno turno = new Turno();

        assertEquals(EstadoTurno.ABIERTO, turno.getEstado());
        assertEquals(Boolean.TRUE, turno.getAbierto());
        assertTrue(turno.estaAbierto());
    }

    @Test
    @DisplayName("Al cerrar el turno deja de estar abierto y libera la bandera unica")
    void cierre() {
        Turno turno = new Turno();
        turno.setEstado(EstadoTurno.CERRADO);
        turno.setAbierto(null);

        assertFalse(turno.estaAbierto());
        assertEquals(null, turno.getAbierto());
    }
}
