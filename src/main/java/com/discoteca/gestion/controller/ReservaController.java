package com.discoteca.gestion.controller;

import com.discoteca.gestion.dao.OperacionDao;
import com.discoteca.gestion.dao.OperacionException;
import com.discoteca.gestion.entity.EstadoEntrada;
import com.discoteca.gestion.entity.EstadoEvento;
import com.discoteca.gestion.entity.EstadoReserva;
import com.discoteca.gestion.entity.Evento;
import com.discoteca.gestion.entity.Reserva;
import com.discoteca.gestion.entity.RolNombre;
import com.discoteca.gestion.repository.ClienteRepository;
import com.discoteca.gestion.repository.EntradaRepository;
import com.discoteca.gestion.repository.EventoRepository;
import com.discoteca.gestion.repository.ReservaRepository;
import com.discoteca.gestion.security.AuthInterceptor;
import com.discoteca.gestion.security.RolPermitido;
import com.discoteca.gestion.security.SesionUsuario;
import com.discoteca.gestion.util.CodigoUtil;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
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

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Reservas con control de aforo. Propietario y administrador de turno crean,
 * confirman y cancelan; taquilla y seguridad solo consultan. La validacion
 * definitiva (cupos, duplicados, bloqueo del evento) vive en {@link OperacionDao}.
 */
@Controller
@RequestMapping("/reservas")
@RolPermitido({RolNombre.PROPIETARIO, RolNombre.ADMIN_TURNO, RolNombre.TAQUILLA, RolNombre.SEGURIDAD})
public class ReservaController {

    private static final List<EstadoReserva> RESERVAS_QUE_OCUPAN =
            List.of(EstadoReserva.PENDIENTE, EstadoReserva.CONFIRMADA, EstadoReserva.INGRESADA);
    private static final List<EstadoEntrada> ENTRADAS_QUE_OCUPAN =
            List.of(EstadoEntrada.VIGENTE, EstadoEntrada.UTILIZADA);

    private final ReservaRepository reservaRepository;
    private final ClienteRepository clienteRepository;
    private final EventoRepository eventoRepository;
    private final EntradaRepository entradaRepository;
    private final OperacionDao operacionDao;

    public ReservaController(ReservaRepository reservaRepository,
                             ClienteRepository clienteRepository,
                             EventoRepository eventoRepository,
                             EntradaRepository entradaRepository,
                             OperacionDao operacionDao) {
        this.reservaRepository = reservaRepository;
        this.clienteRepository = clienteRepository;
        this.eventoRepository = eventoRepository;
        this.entradaRepository = entradaRepository;
        this.operacionDao = operacionDao;
    }

    // ------------------------------------------------------------------
    //  Consulta
    // ------------------------------------------------------------------

    @GetMapping
    public String listar(@RequestParam(required = false) Long eventoId,
                         @RequestParam(required = false) String q,
                         Model model,
                         HttpSession session) {
        List<Evento> eventos = eventoRepository.findAllByOrderByFechaAscHoraInicioAsc();
        List<Reserva> reservas = buscar(eventoId, q);

        Evento seleccionado = eventoId == null ? null
                : eventos.stream().filter(e -> e.getId().equals(eventoId)).findFirst().orElse(null);

        model.addAttribute("reservas", reservas);
        model.addAttribute("eventos", eventos);
        model.addAttribute("eventoSeleccionado", seleccionado);
        model.addAttribute("busqueda", q);
        model.addAttribute("ocupacion", ocupacionPorEvento(eventos));
        model.addAttribute("pendientes", reservaRepository.countByEstado(EstadoReserva.PENDIENTE));
        model.addAttribute("gestiona", puedeGestionar(session));
        return "reservas/listar";
    }

    private List<Reserva> buscar(Long eventoId, String q) {
        if (q != null && !q.isBlank()) {
            String texto = q.trim();
            Long id = CodigoUtil.idReserva(texto);
            List<Reserva> encontradas = null;
            if (id != null) {
                encontradas = reservaRepository.findById(id).map(List::of).orElse(null);
            }
            if (encontradas == null) {
                // El texto puede ser un documento numerico, no un codigo de reserva.
                encontradas = reservaRepository.buscarPorCliente(texto);
            }
            if (eventoId != null) {
                encontradas = encontradas.stream()
                        .filter(r -> r.getEvento().getId().equals(eventoId))
                        .toList();
            }
            return encontradas;
        }
        return eventoId == null
                ? reservaRepository.findAllByOrderByFechaReservaDesc()
                : reservaRepository.findByEventoIdOrderByFechaReservaDesc(eventoId);
    }

    // ------------------------------------------------------------------
    //  Alta
    // ------------------------------------------------------------------

    @GetMapping("/nuevo")
    @RolPermitido({RolNombre.PROPIETARIO, RolNombre.ADMIN_TURNO})
    public String nuevo(@RequestParam(required = false) Long eventoId,
                        @RequestParam(required = false) Long clienteId,
                        Model model) {
        FormularioReserva formulario = new FormularioReserva();
        formulario.setEventoId(eventoId);
        formulario.setClienteId(clienteId);
        model.addAttribute("formulario", formulario);
        cargarCatalogos(model);
        return "reservas/formulario";
    }

    @PostMapping("/nuevo")
    @RolPermitido({RolNombre.PROPIETARIO, RolNombre.ADMIN_TURNO})
    public String crear(@Valid @ModelAttribute("formulario") FormularioReserva formulario,
                        BindingResult resultado,
                        Model model,
                        HttpSession session,
                        RedirectAttributes flash) {
        if (resultado.hasErrors()) {
            cargarCatalogos(model);
            return "reservas/formulario";
        }

        try {
            Reserva reserva = operacionDao.crearReserva(
                    formulario.getClienteId(),
                    formulario.getEventoId(),
                    formulario.getCantidadPersonas(),
                    formulario.getObservaciones(),
                    usuarioActual(session).getId());
            flash.addFlashAttribute("exito",
                    "Reserva " + reserva.getCodigo() + " creada en estado pendiente. Confirmala antes del ingreso.");
        } catch (OperacionException ex) {
            model.addAttribute("error", ex.getMessage());
            cargarCatalogos(model);
            return "reservas/formulario";
        }
        return "redirect:/reservas";
    }

    // ------------------------------------------------------------------
    //  Cambios de estado
    // ------------------------------------------------------------------

    @PostMapping("/{id}/confirmar")
    @RolPermitido({RolNombre.PROPIETARIO, RolNombre.ADMIN_TURNO})
    public String confirmar(@PathVariable Long id, RedirectAttributes flash) {
        try {
            operacionDao.confirmarReserva(id);
            flash.addFlashAttribute("exito", "Reserva confirmada. Ya puede registrarse el ingreso.");
        } catch (OperacionException ex) {
            flash.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/reservas";
    }

    @PostMapping("/{id}/cancelar")
    @RolPermitido({RolNombre.PROPIETARIO, RolNombre.ADMIN_TURNO})
    public String cancelar(@PathVariable Long id, RedirectAttributes flash) {
        try {
            operacionDao.cancelarReserva(id);
            flash.addFlashAttribute("exito", "Reserva cancelada y cupo liberado.");
        } catch (OperacionException ex) {
            flash.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/reservas";
    }

    @GetMapping("/{id}")
    public String detalle(@PathVariable Long id, Model model, HttpSession session) {
        Reserva reserva = reservaRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Reserva no encontrada"));
        model.addAttribute("reserva", reserva);
        model.addAttribute("gestiona", puedeGestionar(session));
        return "reservas/detalle";
    }

    // ------------------------------------------------------------------
    //  Apoyo
    // ------------------------------------------------------------------

    private void cargarCatalogos(Model model) {
        List<Evento> eventos = eventoRepository.findByEstadoInOrderByFechaAscHoraInicioAsc(
                List.of(EstadoEvento.PROGRAMADO, EstadoEvento.EN_CURSO));
        Map<Long, Long> disponibles = new HashMap<>();
        for (Evento evento : eventos) {
            disponibles.put(evento.getId(), disponible(evento));
        }
        model.addAttribute("clientes", clienteRepository.findAllByActivoTrueOrderByApellidoAscNombreAsc());
        model.addAttribute("eventos", eventos);
        model.addAttribute("disponibles", disponibles);
    }

    private Map<Long, Long> ocupacionPorEvento(List<Evento> eventos) {
        Map<Long, Long> mapa = new HashMap<>();
        for (Evento evento : eventos) {
            mapa.put(evento.getId(), disponible(evento));
        }
        return mapa;
    }

    private long disponible(Evento evento) {
        long ocupado = reservaRepository.sumarPersonasPorEvento(evento.getId(), RESERVAS_QUE_OCUPAN)
                + entradaRepository.sumarPersonasPorEvento(evento.getId(), ENTRADAS_QUE_OCUPAN);
        return Math.max(0, evento.getAforo() - ocupado);
    }

    private boolean puedeGestionar(HttpSession session) {
        SesionUsuario actual = (SesionUsuario) session.getAttribute(AuthInterceptor.ATRIBUTO_USUARIO);
        return actual != null && actual.tieneRol(RolNombre.PROPIETARIO, RolNombre.ADMIN_TURNO);
    }

    private SesionUsuario usuarioActual(HttpSession session) {
        return (SesionUsuario) session.getAttribute(AuthInterceptor.ATRIBUTO_USUARIO);
    }

    // ------------------------------------------------------------------
    //  Formulario
    // ------------------------------------------------------------------

    public static class FormularioReserva {

        @NotNull(message = "Debe seleccionar un cliente")
        private Long clienteId;

        @NotNull(message = "Debe seleccionar un evento")
        private Long eventoId;

        @Min(value = 1, message = "La reserva debe ser para al menos una persona")
        @Max(value = 1000, message = "La reserva admite maximo 1000 personas")
        private int cantidadPersonas = 1;

        @Size(max = 300, message = "Las observaciones admiten maximo 300 caracteres")
        private String observaciones;

        public Long getClienteId() {
            return clienteId;
        }

        public void setClienteId(Long clienteId) {
            this.clienteId = clienteId;
        }

        public Long getEventoId() {
            return eventoId;
        }

        public void setEventoId(Long eventoId) {
            this.eventoId = eventoId;
        }

        public int getCantidadPersonas() {
            return cantidadPersonas;
        }

        public void setCantidadPersonas(int cantidadPersonas) {
            this.cantidadPersonas = cantidadPersonas;
        }

        public String getObservaciones() {
            return observaciones;
        }

        public void setObservaciones(String observaciones) {
            this.observaciones = observaciones;
        }
    }
}
