package com.discoteca.gestion.entity;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * El sistema solo admite los cinco roles de la consigna. Si alguien agrega
 * un valor al enum, esta prueba falla y obliga a revisar la matriz de permisos.
 */
class CatalogoRolesTest {

    @Test
    @DisplayName("El catalogo de roles contiene exactamente los cinco roles del sistema")
    void cincoRoles() {
        assertEquals(5, RolNombre.values().length);
        assertEquals(RolNombre.PROPIETARIO, RolNombre.valueOf("PROPIETARIO"));
        assertEquals(RolNombre.ADMIN_TURNO, RolNombre.valueOf("ADMIN_TURNO"));
        assertEquals(RolNombre.TAQUILLA, RolNombre.valueOf("TAQUILLA"));
        assertEquals(RolNombre.BARTENDER, RolNombre.valueOf("BARTENDER"));
        assertEquals(RolNombre.SEGURIDAD, RolNombre.valueOf("SEGURIDAD"));
    }
}
