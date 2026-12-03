package com.discoteca.gestion.controller;

import com.discoteca.gestion.entity.Entrada;
import com.discoteca.gestion.entity.EstadoEntrada;
import com.discoteca.gestion.entity.EstadoIncidencia;
import com.discoteca.gestion.entity.EstadoReserva;
import com.discoteca.gestion.entity.EstadoTurno;
import com.discoteca.gestion.entity.Evento;
import com.discoteca.gestion.entity.Incidencia;
import com.discoteca.gestion.entity.MovimientoInventario;
import com.discoteca.gestion.entity.Producto;
import com.discoteca.gestion.entity.RolNombre;
import com.discoteca.gestion.entity.Turno;
import com.discoteca.gestion.entity.Venta;
import com.discoteca.gestion.repository.DetalleVentaRepository;
import com.discoteca.gestion.repository.EntradaRepository;
import com.discoteca.gestion.repository.EventoRepository;
import com.discoteca.gestion.repository.IncidenciaRepository;
import com.discoteca.gestion.repository.MovimientoInventarioRepository;
import com.discoteca.gestion.repository.ProductoRepository;
import com.discoteca.gestion.repository.RegistroIngresoRepository;
import com.discoteca.gestion.repository.ReservaRepository;
import com.discoteca.gestion.repository.TurnoRepository;
import com.discoteca.gestion.repository.VentaRepository;
import com.discoteca.gestion.security.AuthInterceptor;
import com.discoteca.gestion.security.RolPermitido;
import com.discoteca.gestion.security.SesionUsuario;
import jakarta.servlet.http.HttpSession;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Reportes de cierre y consolidados. El propietario ve todos los turnos y los
 * totales generales; el administrador de turno solo los turnos que abrio o
 * cerro, tal como define la matriz de permisos.
 */
@Controller
@RequestMapping("/reportes")
@RolPermitido({RolNombre.PROPIETARIO, RolNombre.ADMIN_TURNO})
public class ReporteController {

    private static final List<EstadoReserva> RESERVAS_ACTIVAS =
            List.of(EstadoReserva.PENDIENTE, EstadoReserva.CONFIRMADA, EstadoReserva.INGRESADA);
    private static final List<EstadoEntrada> ENTRADAS_ACTIVAS =
            List.of(EstadoEntrada.VIGENTE, EstadoEntrada.UTILIZADA);

    private final TurnoRepository turnoRepository;
    private final VentaRepository ventaRepository;
    private final DetalleVentaRepository detalleVentaRepository;
    private final EntradaRepository entradaRepository;
    private final IncidenciaRepository incidenciaRepository;
    private final MovimientoInventarioRepository movimientoRepository;
    private final RegistroIngresoRepository ingresoRepository;
    private final ProductoRepository productoRepository;
    private final EventoRepository eventoRepository;
    private final ReservaRepository reservaRepository;

    public ReporteController(TurnoRepository turnoRepository,
                             VentaRepository ventaRepository,
                             DetalleVentaRepository detalleVentaRepository,
                             EntradaRepository entradaRepository,
                             IncidenciaRepository incidenciaRepository,
                             MovimientoInventarioRepository movimientoRepository,
                             RegistroIngresoRepository ingresoRepository,
                             ProductoRepository productoRepository,
                             EventoRepository eventoRepository,
                             ReservaRepository reservaRepository) {
        this.turnoRepository = turnoRepository;
        this.ventaRepository = ventaRepository;
        this.detalleVentaRepository = detalleVentaRepository;
        this.entradaRepository = entradaRepository;
        this.incidenciaRepository = incidenciaRepository;
        this.movimientoRepository = movimientoRepository;
        this.ingresoRepository = ingresoRepository;
        this.productoRepository = productoRepository;
        this.eventoRepository = eventoRepository;
        this.reservaRepository = reservaRepository;
    }

    @GetMapping
    public String panel(@RequestParam(required = false) Long turnoId,
                        Model model,
                        HttpSession session) {
        SesionUsuario actual = usuarioActual(session);
        boolean propietario = actual.tieneRol(RolNombre.PROPIETARIO);

        List<Turno> turnos = propietario
                ? turnoRepository.findAllByOrderByFechaAperturaDesc()
                : turnoRepository.visiblesPara(actual.getId());

        Turno seleccionado = seleccionar(turnos, turnoId);
        model.addAttribute("turnos", turnos);
        model.addAttribute("turnoSeleccionado", seleccionado);
        model.addAttribute("propietario", propietario);
        model.addAttribute("turnoAbierto", turnoRepository.findByEstado(EstadoTurno.ABIERTO).orElse(null));

        if (seleccionado != null) {
            cargarTurno(model, seleccionado);
        }

        if (propietario) {
            model.addAttribute("resumenEventos", resumenEventos());
            model.addAttribute("stockBajo", productoRepository.listarStockBajo());
            model.addAttribute("masVendidosGlobal", detalleVentaRepository.masVendidos(PageRequest.of(0, 5)));
            model.addAttribute("totalVentasGlobal", valor(ventaRepository.sumarTotalGeneral()));
            model.addAttribute("unidadesGlobal", detalleVentaRepository.totalUnidadesVendidas());
            model.addAttribute("incidenciasAbiertas", incidenciaRepository.countByEstado(EstadoIncidencia.ABIERTA));
        }
        return "reportes/index";
    }

    // ------------------------------------------------------------------
    //  Apoyo
    // ------------------------------------------------------------------

    private Turno seleccionar(List<Turno> turnos, Long turnoId) {
        if (turnoId != null) {
            for (Turno turno : turnos) {
                if (turno.getId().equals(turnoId)) {
                    return turno;
                }
            }
        }
        if (!turnos.isEmpty()) {
            return turnos.get(0);
        }
        return null;
    }

    private void cargarTurno(Model model, Turno turno) {
        Long id = turno.getId();
        List<Venta> ventas = ventaRepository.findByTurnoIdOrderByFechaHoraDesc(id);
        List<Entrada> entradas = entradaRepository.findByTurnoIdOrderByEmitidaEnDesc(id);
        List<Incidencia> incidencias = incidenciaRepository.findByTurnoIdOrderByFechaHoraDesc(id);
        List<MovimientoInventario> movimientos = movimientoRepository.findByTurnoIdOrderByFechaHoraDesc(id);

        LocalDateTime hasta = turno.getFechaCierre() == null ? LocalDateTime.now() : turno.getFechaCierre();
        long ingresos = turno.getFechaApertura() == null ? 0
                : ingresoRepository.countByFechaHoraBetween(turno.getFechaApertura(), hasta);

        BigDecimal totalProductos = turno.getTotalProductos() != null
                ? turno.getTotalProductos()
                : valor(ventaRepository.sumarTotalPorTurno(id));
        BigDecimal totalEntradas = turno.getTotalEntradas() != null
                ? turno.getTotalEntradas()
                : valor(entradaRepository.sumarTotalPorTurno(id, EstadoEntrada.ANULADA));
        BigDecimal recaudado = turno.getTotalRecaudado() != null
                ? turno.getTotalRecaudado()
                : totalProductos.add(totalEntradas);

        model.addAttribute("ventas", ventas);
        model.addAttribute("entradas", entradas);
        model.addAttribute("incidenciasTurno", incidencias);
        model.addAttribute("movimientos", movimientos);
        model.addAttribute("totalProductos", totalProductos);
        model.addAttribute("totalEntradas", totalEntradas);
        model.addAttribute("recaudado", recaudado);
        model.addAttribute("ingresosTurno", ingresos);
        model.addAttribute("ventasCount", ventas.size());
        model.addAttribute("unidadesTurno", detalleVentaRepository.unidadesPorTurno(id));
        model.addAttribute("masVendidosTurno",
                detalleVentaRepository.masVendidosPorTurno(id, PageRequest.of(0, 5)));
    }

    private List<ResumenEvento> resumenEventos() {
        List<ResumenEvento> resumen = new ArrayList<>();
        for (Evento evento : eventoRepository.findAllByOrderByFechaAscHoraInicioAsc()) {
            long reservas = reservaRepository.countByEventoIdAndEstadoIn(evento.getId(), RESERVAS_ACTIVAS);
            long personasReservas = reservaRepository.sumarPersonasPorEvento(evento.getId(), RESERVAS_ACTIVAS);
            long entradas = entradaRepository.countByEventoIdAndEstadoIn(evento.getId(), ENTRADAS_ACTIVAS);
            long personasEntradas = entradaRepository.sumarPersonasPorEvento(evento.getId(), ENTRADAS_ACTIVAS);
            long ocupado = personasReservas + personasEntradas;
            resumen.add(new ResumenEvento(evento, reservas, personasReservas,
                    entradas, ocupado, Math.max(0, evento.getAforo() - ocupado)));
        }
        return resumen;
    }

    private BigDecimal valor(BigDecimal valor) {
        return valor == null ? BigDecimal.ZERO : valor;
    }

    private SesionUsuario usuarioActual(HttpSession session) {
        return (SesionUsuario) session.getAttribute(AuthInterceptor.ATRIBUTO_USUARIO);
    }

    /** Fila del consolidado de aforo por evento. */
    public record ResumenEvento(Evento evento, long reservas, long personasReservas,
                                long entradas, long ocupado, long disponible) {
    }
}
