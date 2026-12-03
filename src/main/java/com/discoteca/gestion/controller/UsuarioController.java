package com.discoteca.gestion.controller;

import com.discoteca.gestion.entity.Rol;
import com.discoteca.gestion.entity.RolNombre;
import com.discoteca.gestion.entity.Usuario;
import com.discoteca.gestion.repository.RolRepository;
import com.discoteca.gestion.repository.UsuarioRepository;
import com.discoteca.gestion.security.AuthInterceptor;
import com.discoteca.gestion.security.RolPermitido;
import com.discoteca.gestion.security.SesionUsuario;
import com.discoteca.gestion.util.ClaveUtil;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDateTime;

/**
 * Administracion de cuentas. Solo el propietario puede crear, modificar,
 * asignar roles y activar o desactivar usuarios.
 */
@Controller
@RequestMapping("/usuarios")
@RolPermitido(RolNombre.PROPIETARIO)
public class UsuarioController {

    private final UsuarioRepository usuarioRepository;
    private final RolRepository rolRepository;

    public UsuarioController(UsuarioRepository usuarioRepository, RolRepository rolRepository) {
        this.usuarioRepository = usuarioRepository;
        this.rolRepository = rolRepository;
    }

    @GetMapping
    public String listar(Model model) {
        model.addAttribute("usuarios", usuarioRepository.findAllByOrderByNombreAsc());
        return "usuarios/listar";
    }

    @GetMapping("/nuevo")
    public String nuevo(Model model) {
        model.addAttribute("formulario", new FormularioUsuario());
        cargarCatalogos(model, false);
        return "usuarios/formulario";
    }

    @PostMapping("/nuevo")
    public String crear(@Valid @ModelAttribute("formulario") FormularioUsuario formulario,
                        BindingResult resultado,
                        Model model,
                        RedirectAttributes flash) {
        if (formulario.getClave() == null || formulario.getClave().isBlank()) {
            resultado.rejectValue("clave", "requerida", "La clave es obligatoria para una cuenta nueva");
        }
        if (!formulario.coincidenClaves()) {
            resultado.rejectValue("claveConfirmacion", "no-coincide", "Las claves no coinciden");
        }
        validarUnicidad(formulario, null, resultado);
        if (resultado.hasErrors()) {
            cargarCatalogos(model, false);
            return "usuarios/formulario";
        }

        Rol rol = rolRepository.findByNombre(formulario.getRol())
                .orElseThrow(() -> new IllegalStateException("El rol seleccionado no existe"));

        Usuario usuario = new Usuario();
        aplicar(usuario, formulario, rol);
        usuario.setClaveHash(ClaveUtil.hashear(formulario.getClave()));
        usuario.setCreadoEn(LocalDateTime.now());
        usuarioRepository.save(usuario);

        flash.addFlashAttribute("exito", "Usuario creado correctamente.");
        return "redirect:/usuarios";
    }

    @GetMapping("/{id}/editar")
    public String editar(@PathVariable Long id, Model model) {
        Usuario usuario = buscar(id);
        model.addAttribute("formulario", FormularioUsuario.desde(usuario));
        cargarCatalogos(model, true);
        return "usuarios/formulario";
    }

    @PostMapping("/{id}/editar")
    public String actualizar(@PathVariable Long id,
                             @Valid @ModelAttribute("formulario") FormularioUsuario formulario,
                             BindingResult resultado,
                             Model model,
                             HttpSession session,
                             RedirectAttributes flash) {
        Usuario usuario = buscar(id);
        SesionUsuario actual = (SesionUsuario) session.getAttribute(AuthInterceptor.ATRIBUTO_USUARIO);
        boolean esMismoUsuario = usuario.getId().equals(actual.getId());

        if (!formulario.coincidenClaves()) {
            resultado.rejectValue("claveConfirmacion", "no-coincide", "Las claves no coinciden");
        }
        if (esMismoUsuario && (!formulario.isActivo() || formulario.getRol() != RolNombre.PROPIETARIO)) {
            resultado.reject("auto-proteccion",
                    "No puedes desactivar tu propia cuenta ni quitarte el rol de propietario.");
        }
        if (esUltimoPropietarioActivo(usuario, formulario)) {
            resultado.reject("ultimo-propietario",
                    "Debe existir al menos un propietario activo en el sistema.");
        }
        validarUnicidad(formulario, id, resultado);
        if (resultado.hasErrors()) {
            cargarCatalogos(model, true);
            return "usuarios/formulario";
        }

        Rol rol = rolRepository.findByNombre(formulario.getRol())
                .orElseThrow(() -> new IllegalStateException("El rol seleccionado no existe"));

        aplicar(usuario, formulario, rol);
        if (formulario.getClave() != null && !formulario.getClave().isBlank()) {
            usuario.setClaveHash(ClaveUtil.hashear(formulario.getClave()));
        }
        usuarioRepository.save(usuario);

        if (esMismoUsuario) {
            session.setAttribute(AuthInterceptor.ATRIBUTO_USUARIO, new SesionUsuario(usuario));
        }
        flash.addFlashAttribute("exito", "Usuario actualizado correctamente.");
        return "redirect:/usuarios";
    }

    @PostMapping("/{id}/estado")
    public String cambiarEstado(@PathVariable Long id, HttpSession session, RedirectAttributes flash) {
        Usuario usuario = buscar(id);
        SesionUsuario actual = (SesionUsuario) session.getAttribute(AuthInterceptor.ATRIBUTO_USUARIO);

        if (usuario.getId().equals(actual.getId())) {
            flash.addFlashAttribute("error", "No puedes desactivar tu propia cuenta.");
            return "redirect:/usuarios";
        }
        if (usuario.isActivo() && usuario.esPropietario()
                && usuarioRepository.countByRolNombreAndActivoTrue(RolNombre.PROPIETARIO) <= 1) {
            flash.addFlashAttribute("error", "Debe existir al menos un propietario activo en el sistema.");
            return "redirect:/usuarios";
        }

        usuario.setActivo(!usuario.isActivo());
        usuarioRepository.save(usuario);
        flash.addFlashAttribute("exito",
                usuario.isActivo() ? "Cuenta activada." : "Cuenta desactivada.");
        return "redirect:/usuarios";
    }

    // ------------------------------------------------------------------
    //  Apoyo
    // ------------------------------------------------------------------

    private Usuario buscar(Long id) {
        return usuarioRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Usuario no encontrado"));
    }

    private void cargarCatalogos(Model model, boolean edicion) {
        model.addAttribute("roles", rolRepository.findAllByOrderByNombreAsc());
        model.addAttribute("edicion", edicion);
    }

    private void validarUnicidad(FormularioUsuario formulario, Long id, BindingResult resultado) {
        String usuario = texto(formulario.getUsuario());
        String correo = texto(formulario.getCorreo());
        if (!resultado.hasFieldErrors("usuario")) {
            boolean duplicado = id == null
                    ? usuarioRepository.existsByUsuario(usuario)
                    : usuarioRepository.existsByUsuarioAndIdNot(usuario, id);
            if (duplicado) {
                resultado.rejectValue("usuario", "duplicado", "Ese nombre de usuario ya esta en uso");
            }
        }
        if (!resultado.hasFieldErrors("correo")) {
            boolean duplicado = id == null
                    ? usuarioRepository.existsByCorreo(correo)
                    : usuarioRepository.existsByCorreoAndIdNot(correo, id);
            if (duplicado) {
                resultado.rejectValue("correo", "duplicado", "Ese correo ya esta registrado");
            }
        }
    }

    private boolean esUltimoPropietarioActivo(Usuario usuario, FormularioUsuario formulario) {
        boolean eraPropietarioActivo = usuario.isActivo() && usuario.esPropietario();
        boolean dejaDeSerlo = !formulario.isActivo() || formulario.getRol() != RolNombre.PROPIETARIO;
        return eraPropietarioActivo && dejaDeSerlo
                && usuarioRepository.countByRolNombreAndActivoTrue(RolNombre.PROPIETARIO) <= 1;
    }

    private void aplicar(Usuario usuario, FormularioUsuario formulario, Rol rol) {
        usuario.setNombre(texto(formulario.getNombre()));
        usuario.setUsuario(texto(formulario.getUsuario()));
        usuario.setCorreo(texto(formulario.getCorreo()));
        usuario.setRol(rol);
        usuario.setActivo(formulario.isActivo());
    }

    private static String texto(String valor) {
        return valor == null ? "" : valor.trim();
    }

    // ------------------------------------------------------------------
    //  Formulario
    // ------------------------------------------------------------------

    public static class FormularioUsuario {

        private Long id;

        @NotBlank(message = "El nombre es obligatorio")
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

        /** En creacion es obligatoria; en edicion vacia significa "no cambiar". */
        @Pattern(regexp = "^$|^(?=.*[A-Za-z])(?=.*\\d).{8,64}$",
                message = "La clave debe tener entre 8 y 64 caracteres e incluir letras y numeros")
        private String clave;

        private String claveConfirmacion;

        @NotNull(message = "Debe asignar un rol")
        private RolNombre rol;

        private boolean activo = true;

        public static FormularioUsuario desde(Usuario usuario) {
            FormularioUsuario f = new FormularioUsuario();
            f.id = usuario.getId();
            f.nombre = usuario.getNombre();
            f.usuario = usuario.getUsuario();
            f.correo = usuario.getCorreo();
            f.rol = usuario.getRol().getNombre();
            f.activo = usuario.isActivo();
            return f;
        }

        public boolean coincidenClaves() {
            if (clave == null || clave.isBlank()) {
                return true;
            }
            return clave.equals(claveConfirmacion);
        }

        public Long getId() {
            return id;
        }

        public void setId(Long id) {
            this.id = id;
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

        public RolNombre getRol() {
            return rol;
        }

        public void setRol(RolNombre rol) {
            this.rol = rol;
        }

        public boolean isActivo() {
            return activo;
        }

        public void setActivo(boolean activo) {
            this.activo = activo;
        }
    }
}
