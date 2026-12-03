package com.discoteca.gestion.controller;

import com.discoteca.gestion.entity.Cliente;
import com.discoteca.gestion.entity.RolNombre;
import com.discoteca.gestion.repository.ClienteRepository;
import com.discoteca.gestion.security.AuthInterceptor;
import com.discoteca.gestion.security.RolPermitido;
import com.discoteca.gestion.security.SesionUsuario;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Gestion de clientes. El propietario, el administrador de turno y taquilla
 * crean y editan; seguridad solo consulta. Las bajas son logicas para no
 * romper reservas e ingresos historicos.
 */
@Controller
@RequestMapping("/clientes")
@RolPermitido({RolNombre.PROPIETARIO, RolNombre.ADMIN_TURNO, RolNombre.TAQUILLA, RolNombre.SEGURIDAD})
public class ClienteController {

    private final ClienteRepository clienteRepository;

    public ClienteController(ClienteRepository clienteRepository) {
        this.clienteRepository = clienteRepository;
    }

    @GetMapping
    public String listar(@RequestParam(required = false) String q, Model model, HttpSession session) {
        List<Cliente> clientes;
        if (q == null || q.isBlank()) {
            clientes = clienteRepository.findAllByOrderByApellidoAscNombreAsc();
        } else {
            clientes = clienteRepository.buscar(q.trim());
        }
        model.addAttribute("clientes", clientes);
        model.addAttribute("busqueda", q);
        model.addAttribute("gestiona", puedeGestionar(session));
        return "clientes/listar";
    }

    @GetMapping("/nuevo")
    @RolPermitido({RolNombre.PROPIETARIO, RolNombre.ADMIN_TURNO, RolNombre.TAQUILLA})
    public String nuevo(Model model) {
        model.addAttribute("formulario", new FormularioCliente());
        model.addAttribute("edicion", false);
        return "clientes/formulario";
    }

    @PostMapping("/nuevo")
    @RolPermitido({RolNombre.PROPIETARIO, RolNombre.ADMIN_TURNO, RolNombre.TAQUILLA})
    public String crear(@Valid @ModelAttribute("formulario") FormularioCliente formulario,
                        BindingResult resultado,
                        Model model,
                        RedirectAttributes flash) {
        validarDocumento(formulario, null, resultado);
        if (resultado.hasErrors()) {
            model.addAttribute("edicion", false);
            return "clientes/formulario";
        }

        Cliente cliente = new Cliente();
        aplicar(cliente, formulario);
        cliente.setActivo(true);
        cliente.setCreadoEn(LocalDateTime.now());
        clienteRepository.save(cliente);

        flash.addFlashAttribute("exito", "Cliente registrado correctamente.");
        return "redirect:/clientes";
    }

    @GetMapping("/{id}/editar")
    @RolPermitido({RolNombre.PROPIETARIO, RolNombre.ADMIN_TURNO, RolNombre.TAQUILLA})
    public String editar(@PathVariable Long id, Model model) {
        Cliente cliente = buscar(id);
        model.addAttribute("formulario", FormularioCliente.desde(cliente));
        model.addAttribute("edicion", true);
        return "clientes/formulario";
    }

    @PostMapping("/{id}/editar")
    @RolPermitido({RolNombre.PROPIETARIO, RolNombre.ADMIN_TURNO, RolNombre.TAQUILLA})
    public String actualizar(@PathVariable Long id,
                             @Valid @ModelAttribute("formulario") FormularioCliente formulario,
                             BindingResult resultado,
                             Model model,
                             RedirectAttributes flash) {
        Cliente cliente = buscar(id);
        validarDocumento(formulario, id, resultado);
        if (resultado.hasErrors()) {
            model.addAttribute("edicion", true);
            return "clientes/formulario";
        }

        aplicar(cliente, formulario);
        clienteRepository.save(cliente);

        flash.addFlashAttribute("exito", "Cliente actualizado correctamente.");
        return "redirect:/clientes";
    }

    @PostMapping("/{id}/estado")
    @RolPermitido({RolNombre.PROPIETARIO, RolNombre.ADMIN_TURNO, RolNombre.TAQUILLA})
    public String cambiarEstado(@PathVariable Long id, RedirectAttributes flash) {
        Cliente cliente = buscar(id);
        cliente.setActivo(!cliente.isActivo());
        clienteRepository.save(cliente);
        flash.addFlashAttribute("exito",
                cliente.isActivo() ? "Cliente activado." : "Cliente desactivado.");
        return "redirect:/clientes";
    }

    // ------------------------------------------------------------------
    //  Apoyo
    // ------------------------------------------------------------------

    private Cliente buscar(Long id) {
        return clienteRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Cliente no encontrado"));
    }

    private void validarDocumento(FormularioCliente formulario, Long id, BindingResult resultado) {
        if (resultado.hasFieldErrors("documento") || formulario.getDocumento() == null) {
            return;
        }
        String documento = formulario.getDocumento().trim();
        boolean duplicado = id == null
                ? clienteRepository.existsByDocumento(documento)
                : clienteRepository.existsByDocumentoAndIdNot(documento, id);
        if (duplicado) {
            resultado.rejectValue("documento", "duplicado", "Ya existe un cliente con ese documento");
        }
    }

    private void aplicar(Cliente cliente, FormularioCliente formulario) {
        cliente.setNombre(texto(formulario.getNombre()));
        cliente.setApellido(texto(formulario.getApellido()));
        cliente.setDocumento(texto(formulario.getDocumento()));
        cliente.setTelefono(texto(formulario.getTelefono()));
        cliente.setCorreo(texto(formulario.getCorreo()));
    }

    private boolean puedeGestionar(HttpSession session) {
        SesionUsuario actual = (SesionUsuario) session.getAttribute(AuthInterceptor.ATRIBUTO_USUARIO);
        return actual != null && actual.tieneRol(
                RolNombre.PROPIETARIO, RolNombre.ADMIN_TURNO, RolNombre.TAQUILLA);
    }

    private static String texto(String valor) {
        return valor == null ? null : valor.trim();
    }

    // ------------------------------------------------------------------
    //  Formulario
    // ------------------------------------------------------------------

    public static class FormularioCliente {

        private Long id;

        @NotBlank(message = "El nombre es obligatorio")
        @Size(max = 80, message = "El nombre admite maximo 80 caracteres")
        private String nombre;

        @NotBlank(message = "El apellido es obligatorio")
        @Size(max = 80, message = "El apellido admite maximo 80 caracteres")
        private String apellido;

        @NotBlank(message = "El documento es obligatorio")
        @Pattern(regexp = "[A-Za-z0-9-]{5,20}",
                message = "El documento debe tener entre 5 y 20 caracteres alfanumericos")
        private String documento;

        @NotBlank(message = "El telefono es obligatorio")
        @Pattern(regexp = "[0-9+() -]{7,20}", message = "El telefono no tiene un formato valido")
        private String telefono;

        @Email(message = "El correo no tiene un formato valido")
        @Size(max = 120, message = "El correo admite maximo 120 caracteres")
        private String correo;

        public static FormularioCliente desde(Cliente cliente) {
            FormularioCliente f = new FormularioCliente();
            f.id = cliente.getId();
            f.nombre = cliente.getNombre();
            f.apellido = cliente.getApellido();
            f.documento = cliente.getDocumento();
            f.telefono = cliente.getTelefono();
            f.correo = cliente.getCorreo();
            return f;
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

        public String getApellido() {
            return apellido;
        }

        public void setApellido(String apellido) {
            this.apellido = apellido;
        }

        public String getDocumento() {
            return documento;
        }

        public void setDocumento(String documento) {
            this.documento = documento;
        }

        public String getTelefono() {
            return telefono;
        }

        public void setTelefono(String telefono) {
            this.telefono = telefono;
        }

        public String getCorreo() {
            return correo;
        }

        public void setCorreo(String correo) {
            this.correo = correo;
        }
    }
}
