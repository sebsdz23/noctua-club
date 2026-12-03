package com.discoteca.gestion.security;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

import java.security.SecureRandom;
import java.util.Base64;
import java.util.Set;

/**
 * Control de acceso central del sistema.
 *
 * <ol>
 *   <li>Garantiza un token CSRF por sesion y lo exige en cada POST.</li>
 *   <li>Exige sesion autenticada para toda ruta privada.</li>
 *   <li>Valida el rol declarado con {@link RolPermitido} sobre el metodo o la clase.</li>
 * </ol>
 */
public class AuthInterceptor implements HandlerInterceptor {

    public static final String ATRIBUTO_USUARIO = "usuarioSesion";
    public static final String ATRIBUTO_CSRF = "tokenCsrf";
    public static final String PARAMETRO_CSRF = "_csrf";

    private static final Set<String> RUTAS_PUBLICAS = Set.of("/", "/login", "/registro-inicial", "/acceso-denegado");
    private static final SecureRandom RANDOM = new SecureRandom();

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {

        HttpSession session = request.getSession(true);

        // 1. Token CSRF (Synchronizer Token Pattern)
        String token = (String) session.getAttribute(ATRIBUTO_CSRF);
        if (token == null) {
            byte[] bytes = new byte[24];
            RANDOM.nextBytes(bytes);
            token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
            session.setAttribute(ATRIBUTO_CSRF, token);
        }
        if ("POST".equalsIgnoreCase(request.getMethod())) {
            String enviado = request.getParameter(PARAMETRO_CSRF);
            if (!token.equals(enviado)) {
                response.sendRedirect(request.getContextPath() + "/acceso-denegado?motivo=csrf");
                return false;
            }
        }

        if (!(handler instanceof HandlerMethod metodo)) {
            return true;
        }

        String ruta = rutaRelativa(request);
        if (RUTAS_PUBLICAS.contains(ruta)) {
            return true;
        }

        // 2. Sesion autenticada
        SesionUsuario usuario = (SesionUsuario) session.getAttribute(ATRIBUTO_USUARIO);
        if (usuario == null) {
            response.sendRedirect(request.getContextPath() + "/login?motivo=sesion");
            return false;
        }

        // 3. Rol autorizado
        RolPermitido permitido = metodo.getMethodAnnotation(RolPermitido.class);
        if (permitido == null) {
            permitido = metodo.getBeanType().getAnnotation(RolPermitido.class);
        }
        if (permitido != null && !usuario.tieneRol(permitido.value())) {
            response.sendRedirect(request.getContextPath() + "/acceso-denegado");
            return false;
        }
        return true;
    }

    private String rutaRelativa(HttpServletRequest request) {
        String uri = request.getRequestURI();
        String contexto = request.getContextPath();
        return contexto.isEmpty() ? uri : uri.substring(contexto.length());
    }
}
