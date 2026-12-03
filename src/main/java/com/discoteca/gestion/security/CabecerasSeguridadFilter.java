package com.discoteca.gestion.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * Cabeceras HTTP de endurecimiento que aplican a todas las respuestas,
 * incluidas las vistas y los recursos estaticos.
 *
 * <p>Se implementa como filtro y no como interceptor porque los interceptores
 * de Spring MVC no cubren los archivos servidos desde {@code /vendor},
 * {@code /css} o {@code /img}.</p>
 */
@Component
public class CabecerasSeguridadFilter extends OncePerRequestFilter {

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain cadena) throws ServletException, IOException {
        // Evita que el navegador adivine el tipo de contenido.
        response.setHeader("X-Content-Type-Options", "nosniff");
        // Impide incrustar la aplicacion en un iframe de otro origen.
        response.setHeader("X-Frame-Options", "SAMEORIGIN");
        // No envia la URL completa como referente a sitios externos.
        response.setHeader("Referrer-Policy", "same-origin");

        cadena.doFilter(request, response);
    }
}
