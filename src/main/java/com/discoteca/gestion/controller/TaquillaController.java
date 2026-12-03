package com.discoteca.gestion.controller;

import com.discoteca.gestion.dao.OperacionDao;
import com.discoteca.gestion.dao.OperacionException;
import com.discoteca.gestion.entity.Entrada;
import com.discoteca.gestion.entity.EstadoEntrada;
import com.discoteca.gestion.entity.EstadoEvento;
import com.discoteca.gestion.entity.EstadoTurno;
import com.discoteca.gestion.entity.Evento;
import com.discoteca.gestion.entity.RolNombre;
import com.discoteca.gestion.entity.TipoEntrada;
import com.discoteca.gestion.repository.ClienteRepository;
import com.discoteca.gestion.repository.EntradaRepository;
import com.discoteca.gestion.repository.EventoRepository;
import com.discoteca.gestion.repository.TurnoRepository;
import com.discoteca.gestion.security.AuthInterceptor;
import com.discoteca.gestion.security.RolPermitido;
import com.discoteca.gestion.security.SesionUsuario;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.util.List;
import java.util.Locale;

/**
 * Taquilla: venta de entradas simuladas y anulacion de entradas vigentes.
 * Solo el propietario y taquilla venden; el administrador de turno consulta
 * desde reservas e ingresos.
 */
@Controller
@RequestMapping("/taquilla")
@RolPermitido({RolNombre.PROPIETARIO, RolNombre.TAQUILLA})
public class TaquillaController {

    private final EventoRepository eventoRepository;
    private final EntradaRepository entradaRepository;
    private final ClienteRepository clienteRepository;
    private final TurnoRepository turnoRepository;
    private final OperacionDao operacionDao;

    public TaquillaController(EventoRepository eventoRepository,
                              EntradaRepository entradaRepository,
                              ClienteRepository clienteRepository,
                              TurnoRepository turnoRepository,
                              OperacionDao operacionDao) {
        this.eventoRepository = eventoRepository;
        this.entradaRepository = entradaRepository;
        this.clienteRepository = clienteRepository;
        this.turnoRepository = turnoRepository;
        this.operacionDao = operacionDao;
    }

    @GetMapping
    public String panel(@RequestParam(required = false) Long eventoId, Model model) {
        List<Evento> eventos = eventosOperables();
        Evento seleccionado = seleccionar(eventos, eventoId);

        model.addAttribute("eventos", eventos);
        model.addAttribute("eventoSeleccionado", seleccionado);
        model.addAttribute("clientes", clienteRepository.findAllByActivoTrueOrderByApellidoAscNombreAsc());
        model.addAttribute("entradas", seleccionado == null
                ? List.of()
                : entradaRepository.findByEventoIdOrderByEmitidaEnDesc(seleccionado.getId()));

        if (seleccionado != null) {
            long ocupado = operacionDao.ocupado(seleccionado.getId());
            model.addAttribute("ocupado", ocupado);
            model.addAttribute("disponible", Math.max(0, seleccionado.getAforo() - ocupado));
            model.addAttribute("recaudado", recaudado(seleccionado.getId()));
        }

        model.addAttribute("vigentes", entradaRepository.countByEstadoIn(
                List.of(EstadoEntrada.VIGENTE, EstadoEntrada.UTILIZADA)));
        model.addAttribute("turnoAbierto", turnoRepository.findByEstado(EstadoTurno.ABIERTO).orElse(null));
        return "taquilla/index";
    }

    @PostMapping("/vender")
    public String vender(@RequestParam Long eventoId,
                         @RequestParam(required = false) Long clienteId,
                         @RequestParam int cantidad,
                         @RequestParam(defaultValue = "false") boolean cortesia,
                         HttpSession session,
                         RedirectAttributes flash) {
        try {
            Entrada entrada = operacionDao.venderEntradas(
                    eventoId, clienteId, cantidad, cortesia, usuarioActual(session).getId());
            String detalle = entrada.getTipo() == TipoEntrada.CORTESIA
                    ? "Entrada de cortesia " + entrada.getCodigo() + " registrada (sin cobro)."
                    : "Venta " + entrada.getCodigo() + " registrada por "
                    + dinero(entrada.getTotal()) + ".";
            flash.addFlashAttribute("exito", detalle);
        } catch (OperacionException ex) {
            flash.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/taquilla?eventoId=" + eventoId;
    }

    @PostMapping("/entradas/{id}/anular")
    public String anular(@PathVariable Long id,
                         @RequestParam(required = false) Long eventoId,
                         RedirectAttributes flash) {
        try {
            Entrada entrada = operacionDao.anularEntrada(id);
            flash.addFlashAttribute("exito",
                    "Entrada " + entrada.getCodigo() + " anulada. El cupo vuelve a estar disponible.");
        } catch (OperacionException ex) {
            flash.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/taquilla" + (eventoId == null ? "" : "?eventoId=" + eventoId);
    }

    // ------------------------------------------------------------------
    //  Apoyo
    // ------------------------------------------------------------------

    private List<Evento> eventosOperables() {
        return eventoRepository.findByEstadoInOrderByFechaAscHoraInicioAsc(
                List.of(EstadoEvento.PROGRAMADO, EstadoEvento.EN_CURSO));
    }

    private Evento seleccionar(List<Evento> eventos, Long eventoId) {
        if (eventoId != null) {
            Evento encontrado = eventoRepository.findById(eventoId)
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Evento no encontrado"));
            return encontrado;
        }
        return eventos.isEmpty() ? null : eventos.get(0);
    }

    private BigDecimal recaudado(Long eventoId) {
        BigDecimal total = BigDecimal.ZERO;
        for (Entrada entrada : entradaRepository.findByEventoIdOrderByEmitidaEnDesc(eventoId)) {
            if (entrada.getEstado() != EstadoEntrada.ANULADA && entrada.getTotal() != null) {
                total = total.add(entrada.getTotal());
            }
        }
        return total;
    }

    private SesionUsuario usuarioActual(HttpSession session) {
        return (SesionUsuario) session.getAttribute(AuthInterceptor.ATRIBUTO_USUARIO);
    }

    public static String dinero(BigDecimal valor) {
        if (valor == null) {
            return "$ 0";
        }
        NumberFormat formato = NumberFormat.getCurrencyInstance(Locale.of("es", "CO"));
        return formato.format(valor);
    }
}
