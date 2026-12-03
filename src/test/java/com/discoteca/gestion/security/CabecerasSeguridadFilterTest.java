package com.discoteca.gestion.security;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

/**
 * Verifica que el filtro agrega las cabeceras de endurecimiento y que la
 * peticion sigue su curso. No requiere base de datos ni contexto Spring.
 */
class CabecerasSeguridadFilterTest {

    @Test
    @DisplayName("Toda respuesta incluye las cabeceras de seguridad")
    void agregaCabeceras() throws Exception {
        CabecerasSeguridadFilter filtro = new CabecerasSeguridadFilter();
        MockHttpServletRequest peticion = new MockHttpServletRequest("GET", "/panel");
        MockHttpServletResponse respuesta = new MockHttpServletResponse();
        MockFilterChain cadena = new MockFilterChain();

        filtro.doFilter(peticion, respuesta, cadena);

        assertEquals("nosniff", respuesta.getHeader("X-Content-Type-Options"));
        assertEquals("SAMEORIGIN", respuesta.getHeader("X-Frame-Options"));
        assertEquals("same-origin", respuesta.getHeader("Referrer-Policy"));
        assertNotNull(cadena.getRequest(), "La cadena de filtros debe continuar");
        assertEquals(200, respuesta.getStatus());
    }
}
