package com.discoteca.gestion.controller;

import com.discoteca.gestion.entity.EstadoEntrada;
import com.discoteca.gestion.entity.EstadoEvento;
import com.discoteca.gestion.entity.EstadoReserva;
import com.discoteca.gestion.entity.Evento;
import com.discoteca.gestion.entity.RolNombre;
import com.discoteca.gestion.entity.Usuario;
import com.discoteca.gestion.repository.EntradaRepository;
import com.discoteca.gestion.repository.EventoRepository;
import com.discoteca.gestion.repository.IncidenciaRepository;
import com.discoteca.gestion.repository.RegistroIngresoRepository;
import com.discoteca.gestion.repository.ReservaRepository;
import com.discoteca.gestion.repository.UsuarioRepository;
import com.discoteca.gestion.security.AuthInterceptor;
import com.discoteca.gestion.security.RolPermitido;
import com.discoteca.gestion.security.SesionUsuario;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.format.annotation.DateTimeFormat;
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

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Gestion de eventos y control de aforo. Todos los roles consultan eventos;
 * solo propietario y administrador de turno crean, editan o eliminan.
 */
@Controller
@RequestMapping("/eventos")
@RolPermitido({RolNombre.PROPIETARIO, RolNombre.ADMIN_TURNO, RolNombre.TAQUILLA, RolNombre.SEGURIDAD})
public class EventoController {

    private static final List<EstadoReserva> RESERVAS_QUE_OCUPAN =
            List.of(EstadoReserva.PENDIENTE, EstadoReserva.CONFIRMADA, EstadoReserva.INGRESADA);
    private static final List<EstadoEntrada> ENTRADAS_QUE_OCUPAN =
            List.of(EstadoEntrada.VIGENTE, EstadoEntrada.UTILIZADA);

    private final EventoRepository eventoRepository;
    private final ReservaRepository reservaRepository;
    private final EntradaRepository entradaRepository;
    private final RegistroIngresoRepository ingresoRepository;
    private final IncidenciaRepository incidenciaRepository;
    private final UsuarioRepository usuarioRepository;

    public EventoController(EventoRepository eventoRepository,
                            ReservaRepository reservaRepository,
                            EntradaRepository entradaRepository,
                            RegistroIngresoRepository ingresoRepository,
                            IncidenciaRepository incidenciaRepository,
                            UsuarioRepository usuarioRepository) {
        this.eventoRepository = eventoRepository;
        this.reservaRepository = reservaRepository;
        this.entradaRepository = entradaRepository;
        this.ingresoRepository = ingresoRepository;
        this.incidenciaRepository = incidenciaRepository;
        this.usuarioRepository = usuarioRepository;
    }

    // ------------------------------------------------------------------
    //  Consulta
    // ------------------------------------------------------------------

    @GetMapping
    public String listar(Model model, HttpSession session) {
        List<Evento> eventos = eventoRepository.findAllByOrderByFechaAscHoraInicioAsc();
        model.addAttribute("eventos", eventos);
        model.addAttribute("ocupacion", ocupacionPorEvento(eventos));
        model.addAttribute("gestiona", puedeGestionar(session));
        return "eventos/listar";
    }

    @GetMapping("/{id}")
    public String detalle(@PathVariable Long id, Model model, HttpSession session) {
        Evento evento = buscar(id);
        long ocupado = ocupado(evento.getId());
        model.addAttribute("evento", evento);
        model.addAttribute("ocupado", ocupado);
        model.addAttribute("disponible", Math.max(0, evento.getAforo() - ocupado));
        model.addAttribute("gestiona", puedeGestionar(session));
        return "eventos/detalle";
    }

    // ------------------------------------------------------------------
    //  Alta y edicion
    // ------------------------------------------------------------------

    @GetMapping("/nuevo")
    @RolPermitido({RolNombre.PROPIETARIO, RolNombre.ADMIN_TURNO})
    public String nuevo(Model model) {
        model.addAttribute("formulario", new FormularioEvento());
        cargarCatalogos(model, false);
        return "eventos/formulario";
    }

    @PostMapping("/nuevo")
    @RolPermitido({RolNombre.PROPIETARIO, RolNombre.ADMIN_TURNO})
    public String crear(@Valid @ModelAttribute("formulario") FormularioEvento formulario,
                        BindingResult resultado,
                        Model model,
                        HttpSession session,
                        RedirectAttributes flash) {
        validarReglas(formulario, null, resultado);
        if (resultado.hasErrors()) {
            cargarCatalogos(model, false);
            return "eventos/formulario";
        }

        SesionUsuario actual = (SesionUsuario) session.getAttribute(AuthInterceptor.ATRIBUTO_USUARIO);
        Usuario creador = usuarioRepository.findById(actual.getId())
                .orElseThrow(() -> new IllegalStateException("El usuario de la sesion ya no existe"));

        Evento evento = new Evento();
        aplicar(evento, formulario);
        evento.setEstado(EstadoEvento.PROGRAMADO);
        evento.setCreadoPor(creador);
        eventoRepository.save(evento);

        flash.addFlashAttribute("exito", "Evento creado correctamente.");
        return "redirect:/eventos";
    }

    @GetMapping("/{id}/editar")
    @RolPermitido({RolNombre.PROPIETARIO, RolNombre.ADMIN_TURNO})
    public String editar(@PathVariable Long id, Model model) {
        Evento evento = buscar(id);
        model.addAttribute("formulario", FormularioEvento.desde(evento));
        cargarCatalogos(model, true);
        return "eventos/formulario";
    }

    @PostMapping("/{id}/editar")
    @RolPermitido({RolNombre.PROPIETARIO, RolNombre.ADMIN_TURNO})
    public String actualizar(@PathVariable Long id,
                             @Valid @ModelAttribute("formulario") FormularioEvento formulario,
                             BindingResult resultado,
                             Model model,
                             RedirectAttributes flash) {
        Evento evento = buscar(id);
        long ocupado = ocupado(id);

        validarReglas(formulario, id, resultado);
        if (formulario.getAforo() < ocupado) {
            resultado.rejectValue("aforo", "aforo-insuficiente",
                    "El aforo no puede ser menor que las " + ocupado + " personas ya registradas");
        }
        if (resultado.hasErrors()) {
            cargarCatalogos(model, true);
            return "eventos/formulario";
        }

        aplicar(evento, formulario);
        eventoRepository.save(evento);

        flash.addFlashAttribute("exito", "Evento actualizado correctamente.");
        return "redirect:/eventos/" + id;
    }

    @PostMapping("/{id}/eliminar")
    @RolPermitido({RolNombre.PROPIETARIO, RolNombre.ADMIN_TURNO})
    public String eliminar(@PathVariable Long id, RedirectAttributes flash) {
        Evento evento = buscar(id);

        if (reservaRepository.existsByEventoId(id)) {
            flash.addFlashAttribute("error", "No se puede eliminar: el evento tiene reservas asociadas.");
            return "redirect:/eventos";
        }
        if (entradaRepository.existsByEventoId(id)) {
            flash.addFlashAttribute("error", "No se puede eliminar: el evento tiene entradas emitidas.");
            return "redirect:/eventos";
        }
        if (ingresoRepository.existsByEventoId(id)) {
            flash.addFlashAttribute("error", "No se puede eliminar: el evento tiene ingresos registrados.");
            return "redirect:/eventos";
        }
        if (incidenciaRepository.existsByEventoId(id)) {
            flash.addFlashAttribute("error", "No se puede eliminar: el evento tiene incidencias asociadas.");
            return "redirect:/eventos";
        }

        eventoRepository.delete(evento);
        flash.addFlashAttribute("exito", "Evento eliminado.");
        return "redirect:/eventos";
    }

    // ------------------------------------------------------------------
    //  Reglas de negocio
    // ------------------------------------------------------------------

    private void validarReglas(FormularioEvento formulario, Long idExistente, BindingResult resultado) {
        if (formulario.getFecha() != null && formulario.getHoraInicio() != null && formulario.getHoraFin() != null
                && !formulario.getHoraFin().isAfter(formulario.getHoraInicio())) {
            resultado.rejectValue("horaFin", "horario-invalido",
                    "La hora de finalizacion debe ser posterior a la hora de inicio");
        }
        if (idExistente == null && formulario.getFecha() != null
                && formulario.getFecha().isBefore(LocalDate.now())) {
            resultado.rejectValue("fecha", "fecha-pasada", "La fecha del evento no puede estar en el pasado");
        }
        if (!resultado.hasFieldErrors("nombre") && !resultado.hasFieldErrors("fecha")
                && formulario.getNombre() != null && formulario.getFecha() != null) {
            String nombre = formulario.getNombre().trim();
            boolean duplicado = idExistente == null
                    ? eventoRepository.existsByNombreIgnoreCaseAndFecha(nombre, formulario.getFecha())
                    : eventoRepository.existsByNombreIgnoreCaseAndFechaAndIdNot(nombre, formulario.getFecha(), idExistente);
            if (duplicado) {
                resultado.rejectValue("nombre", "duplicado", "Ya existe un evento con ese nombre en esa fecha");
            }
        }
    }

    private void aplicar(Evento evento, FormularioEvento formulario) {
        evento.setNombre(formulario.getNombre().trim());
        evento.setDescripcion(formulario.getDescripcion());
        evento.setFecha(formulario.getFecha());
        evento.setHoraInicio(formulario.getHoraInicio());
        evento.setHoraFin(formulario.getHoraFin());
        evento.setAforo(formulario.getAforo());
        evento.setPrecioEntrada(formulario.getPrecioEntrada() == null ? BigDecimal.ZERO : formulario.getPrecioEntrada());
        evento.setEstado(formulario.getEstado() == null ? EstadoEvento.PROGRAMADO : formulario.getEstado());
    }

    private Evento buscar(Long id) {
        return eventoRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Evento no encontrado"));
    }

    private void cargarCatalogos(Model model, boolean edicion) {
        model.addAttribute("estados", EstadoEvento.values());
        model.addAttribute("edicion", edicion);
    }

    private boolean puedeGestionar(HttpSession session) {
        SesionUsuario actual = (SesionUsuario) session.getAttribute(AuthInterceptor.ATRIBUTO_USUARIO);
        return actual != null && actual.tieneRol(RolNombre.PROPIETARIO, RolNombre.ADMIN_TURNO);
    }

    private Map<Long, Long> ocupacionPorEvento(List<Evento> eventos) {
        Map<Long, Long> mapa = new HashMap<>();
        for (Evento evento : eventos) {
            mapa.put(evento.getId(), ocupado(evento.getId()));
        }
        return mapa;
    }

    private long ocupado(Long eventoId) {
        long porReservas = reservaRepository.sumarPersonasPorEvento(eventoId, RESERVAS_QUE_OCUPAN);
        long porEntradas = entradaRepository.sumarPersonasPorEvento(eventoId, ENTRADAS_QUE_OCUPAN);
        return porReservas + porEntradas;
    }

    // ------------------------------------------------------------------
    //  Formulario
    // ------------------------------------------------------------------

    public static class FormularioEvento {

        @NotBlank(message = "El nombre del evento es obligatorio")
        @Size(max = 80, message = "El nombre admite maximo 80 caracteres")
        private String nombre;

        @Size(max = 300, message = "La descripcion admite maximo 300 caracteres")
        private String descripcion;

        @NotNull(message = "La fecha es obligatoria")
        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
        private LocalDate fecha;

        @NotNull(message = "La hora de inicio es obligatoria")
        @DateTimeFormat(pattern = "HH:mm")
        private LocalTime horaInicio;

        @NotNull(message = "La hora de finalizacion es obligatoria")
        @DateTimeFormat(pattern = "HH:mm")
        private LocalTime horaFin;

        @Min(value = 1, message = "El aforo debe ser mayor que cero")
        @Max(value = 100000, message = "El aforo maximo permitido es 100000")
        private int aforo = 100;

        @NotNull(message = "El precio de la entrada es obligatorio")
        @DecimalMin(value = "0.00", message = "El precio no puede ser negativo")
        @Digits(integer = 8, fraction = 2, message = "El precio admite maximo dos decimales")
        private BigDecimal precioEntrada = BigDecimal.ZERO;

        private EstadoEvento estado = EstadoEvento.PROGRAMADO;

        public static FormularioEvento desde(Evento evento) {
            FormularioEvento f = new FormularioEvento();
            f.nombre = evento.getNombre();
            f.descripcion = evento.getDescripcion();
            f.fecha = evento.getFecha();
            f.horaInicio = evento.getHoraInicio();
            f.horaFin = evento.getHoraFin();
            f.aforo = evento.getAforo();
            f.precioEntrada = evento.getPrecioEntrada();
            f.estado = evento.getEstado();
            return f;
        }

        public String getNombre() {
            return nombre;
        }

        public void setNombre(String nombre) {
            this.nombre = nombre;
        }

        public String getDescripcion() {
            return descripcion;
        }

        public void setDescripcion(String descripcion) {
            this.descripcion = descripcion;
        }

        public LocalDate getFecha() {
            return fecha;
        }

        public void setFecha(LocalDate fecha) {
            this.fecha = fecha;
        }

        public LocalTime getHoraInicio() {
            return horaInicio;
        }

        public void setHoraInicio(LocalTime horaInicio) {
            this.horaInicio = horaInicio;
        }

        public LocalTime getHoraFin() {
            return horaFin;
        }

        public void setHoraFin(LocalTime horaFin) {
            this.horaFin = horaFin;
        }

        public int getAforo() {
            return aforo;
        }

        public void setAforo(int aforo) {
            this.aforo = aforo;
        }

        public BigDecimal getPrecioEntrada() {
            return precioEntrada;
        }

        public void setPrecioEntrada(BigDecimal precioEntrada) {
            this.precioEntrada = precioEntrada;
        }

        public EstadoEvento getEstado() {
            return estado;
        }

        public void setEstado(EstadoEvento estado) {
            this.estado = estado;
        }
    }
}
