package com.discoteca.gestion.controller;

import com.discoteca.gestion.entity.EstadoEntrada;
import com.discoteca.gestion.entity.EstadoEvento;
import com.discoteca.gestion.entity.EstadoIncidencia;
import com.discoteca.gestion.entity.EstadoReserva;
import com.discoteca.gestion.entity.EstadoTurno;
import com.discoteca.gestion.entity.Evento;
import com.discoteca.gestion.entity.RolNombre;
import com.discoteca.gestion.entity.Turno;
import com.discoteca.gestion.repository.ClienteRepository;
import com.discoteca.gestion.repository.EntradaRepository;
import com.discoteca.gestion.repository.EventoRepository;
import com.discoteca.gestion.repository.IncidenciaRepository;
import com.discoteca.gestion.repository.ProductoRepository;
import com.discoteca.gestion.repository.RegistroIngresoRepository;
import com.discoteca.gestion.repository.ReservaRepository;
import com.discoteca.gestion.repository.TurnoRepository;
import com.discoteca.gestion.repository.UsuarioRepository;
import com.discoteca.gestion.repository.VentaRepository;
import com.discoteca.gestion.security.AuthInterceptor;
import com.discoteca.gestion.security.SesionUsuario;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Panel principal tipo mosaico. Cada rol recibe unicamente los modulos y
 * los indicadores que le corresponden; las tarjetas de los modulos que aun
 * no estan construidos se muestran como "proximamente" y no son enlaces.
 */
@Controller
public class DashboardController {

    private final EventoRepository eventoRepository;
    private final UsuarioRepository usuarioRepository;
    private final ClienteRepository clienteRepository;
    private final ReservaRepository reservaRepository;
    private final EntradaRepository entradaRepository;
    private final RegistroIngresoRepository ingresoRepository;
    private final IncidenciaRepository incidenciaRepository;
    private final ProductoRepository productoRepository;
    private final TurnoRepository turnoRepository;
    private final VentaRepository ventaRepository;

    public DashboardController(EventoRepository eventoRepository,
                               UsuarioRepository usuarioRepository,
                               ClienteRepository clienteRepository,
                               ReservaRepository reservaRepository,
                               EntradaRepository entradaRepository,
                               RegistroIngresoRepository ingresoRepository,
                               IncidenciaRepository incidenciaRepository,
                               ProductoRepository productoRepository,
                               TurnoRepository turnoRepository,
                               VentaRepository ventaRepository) {
        this.eventoRepository = eventoRepository;
        this.usuarioRepository = usuarioRepository;
        this.clienteRepository = clienteRepository;
        this.reservaRepository = reservaRepository;
        this.entradaRepository = entradaRepository;
        this.ingresoRepository = ingresoRepository;
        this.incidenciaRepository = incidenciaRepository;
        this.productoRepository = productoRepository;
        this.turnoRepository = turnoRepository;
        this.ventaRepository = ventaRepository;
    }

    @GetMapping("/panel")
    public String panel(Model model, HttpSession session) {
        SesionUsuario actual = (SesionUsuario) session.getAttribute(AuthInterceptor.ATRIBUTO_USUARIO);
        RolNombre rol = actual.getRol();

        List<Evento> proximos = eventoRepository
                .findTop5ByFechaGreaterThanEqualAndEstadoNotOrderByFechaAscHoraInicioAsc(
                        LocalDate.now(), EstadoEvento.CANCELADO);

        Optional<Turno> turnoAbierto = turnoRepository.findByEstado(EstadoTurno.ABIERTO);

        model.addAttribute("rol", rol);
        model.addAttribute("nombreUsuario", actual.getNombre());
        model.addAttribute("eventosProximos", proximos);
        model.addAttribute("turnoAbierto", turnoAbierto.orElse(null));
        model.addAttribute("kpis", kpisPorRol(rol, turnoAbierto.orElse(null)));
        model.addAttribute("modulos", modulosPorRol(rol));
        model.addAttribute("pendientes", pendientesPorRol(rol));
        return "dashboard/panel";
    }

    // ------------------------------------------------------------------
    //  Indicadores (siempre datos reales de la base de datos)
    // ------------------------------------------------------------------

    private List<Kpi> kpisPorRol(RolNombre rol, Turno turnoAbierto) {
        long eventosActivos = eventoRepository.countByEstadoIn(
                List.of(EstadoEvento.PROGRAMADO, EstadoEvento.EN_CURSO));
        long reservasActivas = reservaRepository.countByEstadoIn(
                List.of(EstadoReserva.PENDIENTE, EstadoReserva.CONFIRMADA, EstadoReserva.INGRESADA));
        long entradasVigentes = entradaRepository.countByEstadoIn(
                List.of(EstadoEntrada.VIGENTE, EstadoEntrada.UTILIZADA));
        long incidenciasAbiertas = incidenciaRepository.countByEstado(EstadoIncidencia.ABIERTA);
        long productosDisponibles = productoRepository.countByActivoTrueAndStockGreaterThan(0);
        long stockBajo = productoRepository.contarStockBajo();

        List<Kpi> kpis = new ArrayList<>();
        switch (rol) {
            case PROPIETARIO -> {
                kpis.add(new Kpi("Eventos activos", String.valueOf(eventosActivos)));
                kpis.add(new Kpi("Usuarios activos", String.valueOf(usuarioRepository.countByActivoTrue())));
                kpis.add(new Kpi("Reservas vigentes", String.valueOf(reservasActivas)));
                kpis.add(new Kpi("Ingresos registrados", String.valueOf(ingresoRepository.count())));
                kpis.add(new Kpi("Ventas del turno", dinero(totalVentas(turnoAbierto))));
                kpis.add(new Kpi("Incidencias abiertas", String.valueOf(incidenciasAbiertas)));
            }
            case ADMIN_TURNO -> {
                kpis.add(new Kpi("Eventos activos", String.valueOf(eventosActivos)));
                kpis.add(new Kpi("Reservas vigentes", String.valueOf(reservasActivas)));
                kpis.add(new Kpi("Ingresos registrados", String.valueOf(ingresoRepository.count())));
                kpis.add(new Kpi("Ventas del turno", dinero(totalVentas(turnoAbierto))));
                kpis.add(new Kpi("Incidencias abiertas", String.valueOf(incidenciasAbiertas)));
                kpis.add(new Kpi("Turno", turnoAbierto == null ? "Cerrado" : "Abierto"));
            }
            case TAQUILLA -> {
                kpis.add(new Kpi("Eventos activos", String.valueOf(eventosActivos)));
                kpis.add(new Kpi("Entradas vigentes", String.valueOf(entradasVigentes)));
                kpis.add(new Kpi("Reservas por verificar", String.valueOf(reservasActivas)));
                kpis.add(new Kpi("Turno", turnoAbierto == null ? "Cerrado" : "Abierto"));
            }
            case BARTENDER -> {
                kpis.add(new Kpi("Productos disponibles", String.valueOf(productosDisponibles)));
                kpis.add(new Kpi("Stock bajo", String.valueOf(stockBajo)));
                kpis.add(new Kpi("Ventas del turno", dinero(totalVentas(turnoAbierto))));
                kpis.add(new Kpi("Turno", turnoAbierto == null ? "Cerrado" : "Abierto"));
            }
            case SEGURIDAD -> {
                kpis.add(new Kpi("Eventos activos", String.valueOf(eventosActivos)));
                kpis.add(new Kpi("Ingresos registrados", String.valueOf(ingresoRepository.count())));
                kpis.add(new Kpi("Incidencias abiertas", String.valueOf(incidenciasAbiertas)));
                kpis.add(new Kpi("Turno", turnoAbierto == null ? "Cerrado" : "Abierto"));
            }
        }
        return kpis;
    }

    private BigDecimal totalVentas(Turno turno) {
        if (turno == null) {
            return BigDecimal.ZERO;
        }
        BigDecimal total = ventaRepository.sumarTotalPorTurno(turno.getId());
        return total == null ? BigDecimal.ZERO : total;
    }

    private String dinero(BigDecimal valor) {
        return "$ " + String.format("%,.0f", valor);
    }

    // ------------------------------------------------------------------
    //  Mosaicos habilitados por rol (modulos implementados)
    // ------------------------------------------------------------------

    private List<Modulo> modulosPorRol(RolNombre rol) {
        List<Modulo> modulos = new ArrayList<>();
        long eventosActivos = eventoRepository.countByEstadoIn(
                List.of(EstadoEvento.PROGRAMADO, EstadoEvento.EN_CURSO));
        long clientesActivos = clienteRepository.countByActivoTrue();
        long reservasVigentes = reservaRepository.countByEstadoIn(
                List.of(EstadoReserva.PENDIENTE, EstadoReserva.CONFIRMADA, EstadoReserva.INGRESADA));
        long entradasVigentes = entradaRepository.countByEstadoIn(
                List.of(EstadoEntrada.VIGENTE, EstadoEntrada.UTILIZADA));
        long ingresosRegistrados = ingresoRepository.count();
        long productosActivos = productoRepository.countByActivoTrue();
        long stockBajo = productoRepository.contarStockBajo();
        long incidenciasAbiertas = incidenciaRepository.countByEstado(EstadoIncidencia.ABIERTA);
        Turno turno = turnoRepository.findByEstado(EstadoTurno.ABIERTO).orElse(null);
        long ventasTurno = turno == null ? 0 : ventaRepository.countByTurnoId(turno.getId());

        Modulo eventos = new Modulo("Eventos", "Programacion, aforo y estado de cada noche",
                "/eventos", "calendar-event", eventosActivos + " eventos activos");
        Modulo eventosConsulta = new Modulo("Eventos", "Consulta de eventos y disponibilidad de aforo",
                "/eventos", "calendar-event", eventosActivos + " eventos activos");
        Modulo clientes = new Modulo("Clientes", "Registro de asistentes con documento unico",
                "/clientes", "person-vcard", clientesActivos + " clientes activos");
        Modulo reservas = new Modulo("Reservas", "Cupos por evento, confirmacion y cancelacion",
                "/reservas", "journal-check", reservasVigentes + " reservas vigentes");
        Modulo taquilla = new Modulo("Taquilla", "Venta simulada de entradas y anulaciones",
                "/taquilla", "ticket-perforated", entradasVigentes + " entradas vigentes");
        Modulo ingresos = new Modulo("Ingresos", "Verificacion de reservas y entradas en puerta",
                "/ingresos", "door-open", ingresosRegistrados + " ingresos registrados");
        Modulo perfil = new Modulo("Mi perfil", "Datos de tu cuenta y cambio de clave",
                "/perfil", "person-badge", "Seguridad de la cuenta");
        Modulo productos = new Modulo("Productos", "Catalogo, precios y existencias",
                "/productos", "box", productosActivos + " activos");
        Modulo inventario = new Modulo("Inventario", "Entradas, salidas y ajustes de stock",
                "/inventario", "box-seam", stockBajo + " en alerta");
        Modulo ventas = new Modulo("Ventas", "Venta simulada con descuento de stock",
                "/ventas", "receipt", ventasTurno + " en el turno");
        Modulo turnos = new Modulo("Turnos", "Apertura y cierre de caja",
                "/turnos", "clock-history", turno == null ? "Sin turno abierto" : "Turno #" + turno.getId() + " abierto");
        Modulo incidencias = new Modulo("Incidencias", "Reporte y revision de novedades",
                "/incidencias", "shield-exclamation", incidenciasAbiertas + " abiertas");
        Modulo reportes = new Modulo("Reportes", "Cierre de caja y consolidados reales",
                "/reportes", "bar-chart", "Datos reales");

        switch (rol) {
            case PROPIETARIO -> {
                modulos.add(eventos);
                modulos.add(clientes);
                modulos.add(reservas);
                modulos.add(taquilla);
                modulos.add(ingresos);
                modulos.add(productos);
                modulos.add(inventario);
                modulos.add(ventas);
                modulos.add(turnos);
                modulos.add(incidencias);
                modulos.add(reportes);
                modulos.add(new Modulo("Usuarios", "Cuentas del personal y asignacion de roles",
                        "/usuarios", "people", usuarioRepository.countByActivoTrue() + " cuentas activas"));
                modulos.add(perfil);
            }
            case ADMIN_TURNO -> {
                modulos.add(eventos);
                modulos.add(clientes);
                modulos.add(reservas);
                modulos.add(ingresos);
                modulos.add(productos);
                modulos.add(inventario);
                modulos.add(ventas);
                modulos.add(turnos);
                modulos.add(incidencias);
                modulos.add(reportes);
                modulos.add(perfil);
            }
            case TAQUILLA -> {
                modulos.add(eventosConsulta);
                modulos.add(clientes);
                modulos.add(reservas);
                modulos.add(taquilla);
                modulos.add(ingresos);
                modulos.add(turnos);
                modulos.add(perfil);
            }
            case SEGURIDAD -> {
                modulos.add(eventosConsulta);
                modulos.add(clientes);
                modulos.add(reservas);
                modulos.add(ingresos);
                modulos.add(incidencias);
                modulos.add(turnos);
                modulos.add(perfil);
            }
            case BARTENDER -> {
                modulos.add(productos);
                modulos.add(inventario);
                modulos.add(ventas);
                modulos.add(turnos);
                modulos.add(perfil);
            }
        }
        return modulos;
    }

    /**
     * Modulos del alcance total que todavia no forman parte de esta version.
     * Se listan como informacion de avance, no como enlaces.
     */
    private List<Pendiente> pendientesPorRol(RolNombre rol) {
        return List.of();
    }

    // ------------------------------------------------------------------
    //  Vistas del panel
    // ------------------------------------------------------------------

    public record Kpi(String etiqueta, String valor) {
    }

    public record Modulo(String titulo, String descripcion, String url, String icono, String dato) {
    }

    public record Pendiente(String titulo, String detalle) {
    }
}
