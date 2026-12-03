package com.discoteca.gestion.controller;

import com.discoteca.gestion.entity.EstadoEvento;
import com.discoteca.gestion.entity.EstadoIncidencia;
import com.discoteca.gestion.entity.EstadoTurno;
import com.discoteca.gestion.entity.Evento;
import com.discoteca.gestion.entity.GravedadIncidencia;
import com.discoteca.gestion.entity.Incidencia;
import com.discoteca.gestion.entity.RolNombre;
import com.discoteca.gestion.entity.Turno;
import com.discoteca.gestion.entity.Usuario;
import com.discoteca.gestion.repository.EventoRepository;
import com.discoteca.gestion.repository.IncidenciaRepository;
import com.discoteca.gestion.repository.TurnoRepository;
import com.discoteca.gestion.repository.UsuarioRepository;
import com.discoteca.gestion.security.AuthInterceptor;
import com.discoteca.gestion.security.RolPermitido;
import com.discoteca.gestion.security.SesionUsuario;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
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
 * Incidencias del turno. Propietario y administrador ven y revisan todas;
 * seguridad registra incidencias y solo consulta las propias.
 */
@Controller
@RequestMapping("/incidencias")
@RolPermitido({RolNombre.PROPIETARIO, RolNombre.ADMIN_TURNO, RolNombre.SEGURIDAD})
public class IncidenciaController {

    private final IncidenciaRepository incidenciaRepository;
    private final TurnoRepository turnoRepository;
    private final EventoRepository eventoRepository;
    private final UsuarioRepository usuarioRepository;

    public IncidenciaController(IncidenciaRepository incidenciaRepository,
                                TurnoRepository turnoRepository,
                                EventoRepository eventoRepository,
                                UsuarioRepository usuarioRepository) {
        this.incidenciaRepository = incidenciaRepository;
        this.turnoRepository = turnoRepository;
        this.eventoRepository = eventoRepository;
        this.usuarioRepository = usuarioRepository;
    }

    @GetMapping
    public String listar(@RequestParam(required = false) EstadoIncidencia estado,
                         @RequestParam(required = false) GravedadIncidencia gravedad,
                         Model model,
                         HttpSession session) {
        SesionUsuario actual = usuarioActual(session);
        boolean todas = puedeRevisar(session);
        List<Incidencia> incidencias = todas
                ? incidenciaRepository.findAllByOrderByFechaHoraDesc()
                : incidenciaRepository.findByUsuarioIdOrderByFechaHoraDesc(actual.getId());

        if (estado != null) {
            incidencias = incidencias.stream().filter(i -> i.getEstado() == estado).toList();
        }
        if (gravedad != null) {
            incidencias = incidencias.stream().filter(i -> i.getGravedad() == gravedad).toList();
        }

        model.addAttribute("incidencias", incidencias);
        model.addAttribute("todas", todas);
        model.addAttribute("estadoSeleccionado", estado);
        model.addAttribute("gravedadSeleccionada", gravedad);
        model.addAttribute("estados", EstadoIncidencia.values());
        model.addAttribute("gravedades", GravedadIncidencia.values());
        model.addAttribute("turnoAbierto", turnoRepository.findByEstado(EstadoTurno.ABIERTO).orElse(null));
        model.addAttribute("abiertas", incidencias.stream()
                .filter(i -> i.getEstado() == EstadoIncidencia.ABIERTA)
                .count());
        return "incidencias/listar";
    }

    @GetMapping("/nueva")
    public String nueva(Model model, RedirectAttributes flash) {
        Turno abierto = turnoRepository.findByEstado(EstadoTurno.ABIERTO).orElse(null);
        if (abierto == null) {
            flash.addFlashAttribute("error",
                    "No hay turno abierto: la incidencia debe quedar asociada a un turno.");
            return "redirect:/incidencias";
        }
        model.addAttribute("formulario", new FormularioIncidencia());
        model.addAttribute("gravedades", GravedadIncidencia.values());
        model.addAttribute("eventos", eventosOperables());
        model.addAttribute("turnoAbierto", abierto);
        return "incidencias/formulario";
    }

    @PostMapping("/nueva")
    public String crear(@Valid @ModelAttribute("formulario") FormularioIncidencia formulario,
                        BindingResult resultado,
                        Model model,
                        HttpSession session,
                        RedirectAttributes flash) {
        Turno abierto = turnoRepository.findByEstado(EstadoTurno.ABIERTO).orElse(null);
        if (abierto == null) {
            flash.addFlashAttribute("error",
                    "No hay turno abierto: la incidencia debe quedar asociada a un turno.");
            return "redirect:/incidencias";
        }
        if (resultado.hasErrors()) {
            model.addAttribute("gravedades", GravedadIncidencia.values());
            model.addAttribute("eventos", eventosOperables());
            model.addAttribute("turnoAbierto", abierto);
            return "incidencias/formulario";
        }

        Incidencia incidencia = new Incidencia();
        incidencia.setTurno(abierto);
        SesionUsuario actual = usuarioActual(session);
        Usuario autor = usuarioRepository.findById(actual.getId())
                .orElseThrow(() -> new IllegalStateException("El usuario de la sesion ya no existe"));
        incidencia.setUsuario(autor);
        if (formulario.getEventoId() != null) {
            Evento evento = eventoRepository.findById(formulario.getEventoId())
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Evento no encontrado"));
            incidencia.setEvento(evento);
        }
        incidencia.setGravedad(formulario.getGravedad());
        incidencia.setDescripcion(formulario.getDescripcion().trim());
        incidencia.setFechaHora(LocalDateTime.now());
        incidencia.setEstado(EstadoIncidencia.ABIERTA);
        incidenciaRepository.save(incidencia);

        flash.addFlashAttribute("exito", "Incidencia registrada. El administrador del turno la revisara.");
        return "redirect:/incidencias";
    }

    @PostMapping("/{id}/revisar")
    @RolPermitido({RolNombre.PROPIETARIO, RolNombre.ADMIN_TURNO})
    public String revisar(@PathVariable Long id, HttpSession session, RedirectAttributes flash) {
        Incidencia incidencia = incidenciaRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Incidencia no encontrada"));
        if (incidencia.getEstado() == EstadoIncidencia.REVISADA) {
            flash.addFlashAttribute("aviso", "La incidencia ya estaba revisada.");
            return "redirect:/incidencias";
        }

        SesionUsuario actual = usuarioActual(session);
        Usuario revisor = usuarioRepository.findById(actual.getId()).orElse(null);
        incidencia.setEstado(EstadoIncidencia.REVISADA);
        incidencia.setRevisadaPor(revisor);
        incidencia.setFechaRevision(LocalDateTime.now());
        incidenciaRepository.save(incidencia);

        flash.addFlashAttribute("exito", "Incidencia marcada como revisada.");
        return "redirect:/incidencias";
    }

    // ------------------------------------------------------------------
    //  Apoyo
    // ------------------------------------------------------------------

    private List<Evento> eventosOperables() {
        return eventoRepository.findByEstadoInOrderByFechaAscHoraInicioAsc(
                List.of(EstadoEvento.PROGRAMADO, EstadoEvento.EN_CURSO));
    }

    private boolean puedeRevisar(HttpSession session) {
        SesionUsuario actual = usuarioActual(session);
        return actual != null && actual.tieneRol(RolNombre.PROPIETARIO, RolNombre.ADMIN_TURNO);
    }

    private SesionUsuario usuarioActual(HttpSession session) {
        return (SesionUsuario) session.getAttribute(AuthInterceptor.ATRIBUTO_USUARIO);
    }

    // ------------------------------------------------------------------
    //  Formulario
    // ------------------------------------------------------------------

    public static class FormularioIncidencia {

        private Long eventoId;

        @NotNull(message = "La gravedad es obligatoria")
        private GravedadIncidencia gravedad = GravedadIncidencia.LEVE;

        @NotBlank(message = "La descripcion es obligatoria")
        @Size(max = 400, message = "La descripcion admite maximo 400 caracteres")
        private String descripcion;

        public Long getEventoId() {
            return eventoId;
        }

        public void setEventoId(Long eventoId) {
            this.eventoId = eventoId;
        }

        public GravedadIncidencia getGravedad() {
            return gravedad;
        }

        public void setGravedad(GravedadIncidencia gravedad) {
            this.gravedad = gravedad;
        }

        public String getDescripcion() {
            return descripcion;
        }

        public void setDescripcion(String descripcion) {
            this.descripcion = descripcion;
        }
    }
}
