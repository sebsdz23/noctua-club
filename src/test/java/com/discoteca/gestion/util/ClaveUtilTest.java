package com.discoteca.gestion.util;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Pruebas unitarias del almacenamiento de claves. No requieren base de datos.
 */
class ClaveUtilTest {

    @Test
    @DisplayName("El hash generado no contiene la clave en texto plano")
    void hashNoExponeLaClave() {
        String hash = ClaveUtil.hashear("ClaveDePrueba#2026");
        assertFalse(hash.contains("ClaveDePrueba#2026"));
        assertTrue(hash.startsWith("pbkdf2$"));
    }

    @Test
    @DisplayName("Dos hashes de la misma clave usan salts distintos")
    void saltsDistintos() {
        assertNotEquals(ClaveUtil.hashear("ClaveDePrueba#2026"), ClaveUtil.hashear("ClaveDePrueba#2026"));
    }

    @Test
    @DisplayName("La verificacion acepta la clave correcta y rechaza la incorrecta")
    void verificaClaveCorrecta() {
        String hash = ClaveUtil.hashear("ClaveDePrueba#2026");
        assertTrue(ClaveUtil.verificar("ClaveDePrueba#2026", hash));
        assertFalse(ClaveUtil.verificar("clavedePrueba#2026", hash));
        assertFalse(ClaveUtil.verificar("", hash));
    }

    @Test
    @DisplayName("Un hash con formato invalido nunca se acepta")
    void rechazaHashInvalido() {
        assertFalse(ClaveUtil.verificar("ClaveDePrueba#2026", "texto-plano"));
        assertFalse(ClaveUtil.verificar("ClaveDePrueba#2026", null));
        assertFalse(ClaveUtil.verificar(null, ClaveUtil.hashear("ClaveDePrueba#2026")));
    }
}
