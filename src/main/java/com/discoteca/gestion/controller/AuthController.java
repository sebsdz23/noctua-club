package com.discoteca.gestion.controller;

import com.discoteca.gestion.entity.Rol;
import com.discoteca.gestion.entity.RolNombre;
import com.discoteca.gestion.entity.Usuario;
import com.discoteca.gestion.repository.RolRepository;
import com.discoteca.gestion.repository.UsuarioRepository;
import com.discoteca.gestion.security.AuthInterceptor;
import com.discoteca.gestion.security.SesionUsuario;
import com.discoteca.gestion.util.ClaveUtil;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDateTime;
import java.util.Optional;

/**
 * Autenticacion por sesion HTTP: login, logout, registro inicial del
 * propietario, perfil y cambio de clave. La autorizacion la aplica
 * AuthInterceptor sobre cada controlador.
 */
@Controller
public class AuthController {

    private final UsuarioRepository usuarioRepository;
    private final RolRepository rolRepository;

    public AuthController(UsuarioRepository usuarioRepository, RolRepository rolRepository) {
        this.usuarioRepository = usuarioRepository;
        this.rolRepository = rolRepository;
    }

    // ------------------------------------------------------------------
    //  Inicio de sesion
    // ------------------------------------------------------------------

    @GetMapping("/")
    public String portada() {
        return "landing";
    }

    @GetMapping("/login")
    public String login(@RequestParam(required = false) String motivo, Model model, HttpSession session) {
        if (session.getAttribute(AuthInterceptor.ATRIBUTO_USUARIO) != null) {
            return "redirect:/panel";
        }
        if ("sesion".equals(motivo)) {
            model.addAttribute("aviso", "Tu sesion finalizo. Ingresa de nuevo para continuar.");
        } else if ("salida".equals(motivo)) {
            model.addAttribute("exito", "Cerraste sesion correctamente.");
        } else if ("propietario".equals(motivo)) {
            model.addAttribute("exito", "Cuenta de propietario creada. Ya puedes ingresar.");
        } else if ("ya-inicializado".equals(motivo)) {
            model.addAttribute("aviso", "El sistema ya tiene usuarios registrados.");
        } else if ("clave".equals(motivo)) {
            model.addAttribute("exito", "Clave actualizada. Ingresa con tu nueva clave.");
        }
        model.addAttribute("sinUsuarios", usuarioRepository.count() == 0);
        return "index";
    }

    @PostMapping("/login")
    public String autenticar(@RequestParam String usuario,
                             @RequestParam String clave,
                             Model model,
                             HttpServletRequest request) {
        String nombreUsuario = usuario == null ? "" : usuario.trim();
        Optional<Usuario> encontrado = usuarioRepository.findByUsuario(nombreUsuario);
        boolean credencialesValidas = encontrado.isPresent()
                && encontrado.get().isActivo()
                && ClaveUtil.verificar(clave, encontrado.get().getClaveHash());

        if (!credencialesValidas) {
            model.addAttribute("error", "Usuario o clave incorrectos, o la cuenta esta inactiva.");
            model.addAttribute("usuarioIngresado", nombreUsuario);
            return "index";
        }

        // Evita fijacion de sesion: se renueva el identificador antes de autenticar.
        request.changeSessionId();
        request.getSession().setAttribute(AuthInterceptor.ATRIBUTO_USUARIO, new SesionUsuario(encontrado.get()));
        return "redirect:/panel";
    }

    @PostMapping("/logout")
    public String salir(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session != null) {
            session.invalidate();
        }
        return "redirect:/login?motivo=salida";
    }

    // ------------------------------------------------------------------
    //  Registro inicial del propietario (solo si no existen usuarios)
    // ------------------------------------------------------------------

    @GetMapping("/registro-inicial")
    public String registroInicial(Model model) {
        if (usuarioRepository.count() > 0) {
            return "redirect:/login?motivo=ya-inicializado";
        }
        model.addAttribute("formulario", new RegistroInicialForm());
        return "auth/registro-inicial";
    }

    @PostMapping("/registro-inicial")
    public String crearPropietario(@Valid @ModelAttribute("formulario") RegistroInicialForm formulario,
                                   BindingResult resultado,
                                   Model model) {
        if (usuarioRepository.count() > 0) {
            return "redirect:/login?motivo=ya-inicializado";
        }

        String usuario = texto(formulario.getUsuario());
        String correo = texto(formulario.getCorreo());
        if (!resultado.hasFieldErrors("usuario") && usuarioRepository.existsByUsuario(usuario)) {
            resultado.rejectValue("usuario", "duplicado", "Ese nombre de usuario ya esta en uso");
        }
        if (!resultado.hasFieldErrors("correo") && usuarioRepository.existsByCorreo(correo)) {
            resultado.rejectValue("correo", "duplicado", "Ese correo ya esta registrado");
        }
        if (!formulario.coincidenClaves()) {
            resultado.rejectValue("claveConfirmacion", "no-coincide", "Las claves no coinciden");
        }
        if (resultado.hasErrors()) {
            return "auth/registro-inicial";
        }

        Rol rolPropietario = rolRepository.findByNombre(RolNombre.PROPIETARIO)
                .orElseThrow(() -> new IllegalStateException("El rol PROPIETARIO no existe en el catalogo"));

        Usuario propietario = new Usuario();
        propietario.setNombre(texto(formulario.getNombre()));
        propietario.setUsuario(usuario);
        propietario.setCorreo(correo);
        propietario.setClaveHash(ClaveUtil.hashear(formulario.getClave()));
        propietario.setRol(rolPropietario);
        propietario.setActivo(true);
        propietario.setCreadoEn(LocalDateTime.now());
        usuarioRepository.save(propietario);

        return "redirect:/login?motivo=propietario";
    }

    // ------------------------------------------------------------------
    //  Perfil del usuario autenticado
    // ------------------------------------------------------------------

    @GetMapping("/perfil")
    public String perfil(Model model, HttpSession session) {
        SesionUsuario actual = (SesionUsuario) session.getAttribute(AuthInterceptor.ATRIBUTO_USUARIO);
        Usuario usuario = usuarioRepository.findById(actual.getId())
                .orElseThrow(() -> new IllegalStateException("El usuario de la sesion ya no existe"));
        model.addAttribute("usuario", usuario);
        if (!model.containsAttribute("formulario")) {
            model.addAttribute("formulario", new CambioClaveForm());
        }
        return "usuarios/perfil";
    }

    @PostMapping("/perfil/clave")
    public String cambiarClave(@Valid @ModelAttribute("formulario") CambioClaveForm formulario,
                               BindingResult resultado,
                               Model model,
                               HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        SesionUsuario actual = (SesionUsuario) session.getAttribute(AuthInterceptor.ATRIBUTO_USUARIO);
        Usuario usuario = usuarioRepository.findById(actual.getId())
                .orElseThrow(() -> new IllegalStateException("El usuario de la sesion ya no existe"));

        if (!ClaveUtil.verificar(formulario.getClaveActual(), usuario.getClaveHash())) {
            resultado.rejectValue("claveActual", "incorrecta", "La clave actual no es correcta");
        }
        if (!formulario.coincidenClaves()) {
            resultado.rejectValue("claveConfirmacion", "no-coincide", "Las claves nuevas no coinciden");
        }
        if (resultado.hasErrors()) {
            model.addAttribute("usuario", usuario);
            return "usuarios/perfil";
        }

        usuario.setClaveHash(ClaveUtil.hashear(formulario.getClaveNueva()));
        usuarioRepository.save(usuario);
        session.invalidate();
        return "redirect:/login?motivo=clave";
    }

    // ------------------------------------------------------------------
    //  Acceso denegado
    // ------------------------------------------------------------------

    @GetMapping("/acceso-denegado")
    public String accesoDenegado(@RequestParam(required = false) String motivo, Model model) {
        if ("csrf".equals(motivo)) {
            model.addAttribute("detalle", "La solicitud no pudo validarse (token de seguridad vencido). Vuelve a iniciar sesion.");
        } else {
            model.addAttribute("detalle", "Tu rol no tiene permiso para realizar esta operacion.");
        }
        return "error/acceso-denegado";
    }

    private static String texto(String valor) {
        return valor == null ? "" : valor.trim();
    }

    // ------------------------------------------------------------------
    //  Formularios (objetos de enlace, no son entidades ni capa service)
    // ------------------------------------------------------------------

    public static class RegistroInicialForm {

        @NotBlank(message = "El nombre completo es obligatorio")
        @Size(max = 80, message = "El nombre admite maximo 80 caracteres")
        private String nombre;

        @NotBlank(message = "El usuario es obligatorio")
        @Size(min = 4, max = 40, message = "El usuario debe tener entre 4 y 40 caracteres")
        @Pattern(regexp = "[A-Za-z0-9._-]+", message = "Solo se admiten letras, numeros, punto, guion y guion bajo")
        private String usuario;

        @NotBlank(message = "El correo es obligatorio")
        @Email(message = "El correo no tiene un formato valido")
        @Size(max = 120, message = "El correo admite maximo 120 caracteres")
        private String correo;

        @NotBlank(message = "La clave es obligatoria")
        @Size(min = 8, max = 64, message = "La clave debe tener entre 8 y 64 caracteres")
        @Pattern(regexp = "^(?=.*[A-Za-z])(?=.*\\d).{8,64}$",
                message = "La clave debe incluir al menos una letra y un numero")
        private String clave;

        @NotBlank(message = "Debes confirmar la clave")
        private String claveConfirmacion;

        public boolean coincidenClaves() {
            return clave != null && clave.equals(claveConfirmacion);
        }

        public String getNombre() {
            return nombre;
        }

        public void setNombre(String nombre) {
            this.nombre = nombre;
        }

        public String getUsuario() {
            return usuario;
        }

        public void setUsuario(String usuario) {
            this.usuario = usuario;
        }

        public String getCorreo() {
            return correo;
        }

        public void setCorreo(String correo) {
            this.correo = correo;
        }

        public String getClave() {
            return clave;
        }

        public void setClave(String clave) {
            this.clave = clave;
        }

        public String getClaveConfirmacion() {
            return claveConfirmacion;
        }

        public void setClaveConfirmacion(String claveConfirmacion) {
            this.claveConfirmacion = claveConfirmacion;
        }
    }

    public static class CambioClaveForm {

        @NotBlank(message = "Debes escribir tu clave actual")
        private String claveActual;

        @NotBlank(message = "La clave nueva es obligatoria")
        @Size(min = 8, max = 64, message = "La clave debe tener entre 8 y 64 caracteres")
        @Pattern(regexp = "^(?=.*[A-Za-z])(?=.*\\d).{8,64}$",
                message = "La clave debe incluir al menos una letra y un numero")
        private String claveNueva;

        @NotBlank(message = "Debes confirmar la clave nueva")
        private String claveConfirmacion;

        public boolean coincidenClaves() {
            return claveNueva != null && claveNueva.equals(claveConfirmacion);
        }

        public String getClaveActual() {
            return claveActual;
        }

        public void setClaveActual(String claveActual) {
            this.claveActual = claveActual;
        }

        public String getClaveNueva() {
            return claveNueva;
        }

        public void setClaveNueva(String claveNueva) {
            this.claveNueva = claveNueva;
        }

        public String getClaveConfirmacion() {
            return claveConfirmacion;
        }

        public void setClaveConfirmacion(String claveConfirmacion) {
            this.claveConfirmacion = claveConfirmacion;
        }
    }
}
