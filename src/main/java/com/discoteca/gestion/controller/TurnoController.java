package com.discoteca.gestion.controller;

import com.discoteca.gestion.dao.OperacionDao;
import com.discoteca.gestion.dao.OperacionException;
import com.discoteca.gestion.entity.Entrada;
import com.discoteca.gestion.entity.EstadoEntrada;
import com.discoteca.gestion.entity.EstadoTurno;
import com.discoteca.gestion.entity.Incidencia;
import com.discoteca.gestion.entity.MovimientoInventario;
import com.discoteca.gestion.entity.RolNombre;
import com.discoteca.gestion.entity.Turno;
import com.discoteca.gestion.entity.Venta;
import com.discoteca.gestion.repository.EntradaRepository;
import com.discoteca.gestion.repository.IncidenciaRepository;
import com.discoteca.gestion.repository.MovimientoInventarioRepository;
import com.discoteca.gestion.repository.RegistroIngresoRepository;
import com.discoteca.gestion.repository.TurnoRepository;
import com.discoteca.gestion.repository.VentaRepository;
import com.discoteca.gestion.security.AuthInterceptor;
import com.discoteca.gestion.security.RolPermitido;
import com.discoteca.gestion.security.SesionUsuario;
import com.discoteca.gestion.util.DineroUtil;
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
import java.time.LocalDateTime;
import java.util.List;

/**
 * Turnos de caja. Solo el propietario y el administrador de turno abren y
 * cierran; todos los roles consultan el estado del turno activo. Sin turno
 * abierto no se pueden registrar ventas, movimientos ni incidencias.
 */
@Controller
@RequestMapping("/turnos")
@RolPermitido({RolNombre.PROPIETARIO, RolNombre.ADMIN_TURNO, RolNombre.TAQUILLA,
        RolNombre.BARTENDER, RolNombre.SEGURIDAD})
public class TurnoController {

    private final TurnoRepository turnoRepository;
    private final VentaRepository ventaRepository;
    private final EntradaRepository entradaRepository;
    private final IncidenciaRepository incidenciaRepository;
    private final MovimientoInventarioRepository movimientoRepository;
    private final RegistroIngresoRepository ingresoRepository;
    private final OperacionDao operacionDao;

    public TurnoController(TurnoRepository turnoRepository,
                           VentaRepository ventaRepository,
                           EntradaRepository entradaRepository,
                           IncidenciaRepository incidenciaRepository,
                           MovimientoInventarioRepository movimientoRepository,
                           RegistroIngresoRepository ingresoRepository,
                           OperacionDao operacionDao) {
        this.turnoRepository = turnoRepository;
        this.ventaRepository = ventaRepository;
        this.entradaRepository = entradaRepository;
        this.incidenciaRepository = incidenciaRepository;
        this.movimientoRepository = movimientoRepository;
        this.ingresoRepository = ingresoRepository;
        this.operacionDao = operacionDao;
    }

    @GetMapping
    public String listar(Model model, HttpSession session) {
        SesionUsuario actual = usuarioActual(session);
        boolean gestiona = actual.tieneRol(RolNombre.PROPIETARIO, RolNombre.ADMIN_TURNO);
        Turno abierto = turnoRepository.findByEstado(EstadoTurno.ABIERTO).orElse(null);
        List<Turno> turnos = gestiona
                ? turnoRepository.findTop10ByOrderByFechaAperturaDesc()
                : (abierto == null ? List.of() : List.of(abierto));

        model.addAttribute("turnos", turnos);
        model.addAttribute("turnoAbierto", abierto);
        model.addAttribute("gestiona", gestiona);
        if (abierto != null) {
            model.addAttribute("ventasTurno", ventaRepository.countByTurnoId(abierto.getId()));
            model.addAttribute("recaudadoTurno", recaudado(abierto.getId()));
        }
        return "turnos/listar";
    }

    @GetMapping("/{id}")
    @RolPermitido({RolNombre.PROPIETARIO, RolNombre.ADMIN_TURNO})
    public String detalle(@PathVariable Long id, Model model) {
        Turno turno = turnoRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Turno no encontrado"));

        List<Venta> ventas = ventaRepository.findByTurnoIdOrderByFechaHoraDesc(id);
        List<Entrada> entradas = entradaRepository.findByTurnoIdOrderByEmitidaEnDesc(id);
        List<Incidencia> incidencias = incidenciaRepository.findByTurnoIdOrderByFechaHoraDesc(id);
        List<MovimientoInventario> movimientos = movimientoRepository.findByTurnoIdOrderByFechaHoraDesc(id);

        LocalDateTime hasta = turno.getFechaCierre() == null ? LocalDateTime.now() : turno.getFechaCierre();
        long ingresos = turno.getFechaApertura() == null ? 0
                : ingresoRepository.countByFechaHoraBetween(turno.getFechaApertura(), hasta);

        model.addAttribute("turno", turno);
        model.addAttribute("ventas", ventas);
        model.addAttribute("entradas", entradas);
        model.addAttribute("incidencias", incidencias);
        model.addAttribute("movimientos", movimientos);
        model.addAttribute("totalProductos", ventaRepository.sumarTotalPorTurno(id));
        model.addAttribute("totalEntradas", entradaRepository.sumarTotalPorTurno(id, EstadoEntrada.ANULADA));
        model.addAttribute("recaudado", recaudado(id));
        model.addAttribute("ingresos", ingresos);
        return "turnos/detalle";
    }

    @PostMapping("/abrir")
    @RolPermitido({RolNombre.PROPIETARIO, RolNombre.ADMIN_TURNO})
    public String abrir(HttpSession session, RedirectAttributes flash) {
        try {
            Turno turno = operacionDao.abrirTurno(usuarioActual(session).getId());
            flash.addFlashAttribute("exito",
                    "Turno abierto por " + turno.getResponsable().getNombre() + ". Ya se puede operar.");
        } catch (OperacionException ex) {
            flash.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/turnos";
    }

    @PostMapping("/{id}/cerrar")
    @RolPermitido({RolNombre.PROPIETARIO, RolNombre.ADMIN_TURNO})
    public String cerrar(@PathVariable Long id,
                         @RequestParam(required = false) String observaciones,
                         HttpSession session,
                         RedirectAttributes flash) {
        try {
            Turno turno = operacionDao.cerrarTurno(id, usuarioActual(session).getId(), observaciones);
            flash.addFlashAttribute("exito",
                    "Turno cerrado. Recaudado total: " + DineroUtil.formatear(turno.getTotalRecaudado()) + ".");
        } catch (OperacionException ex) {
            flash.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/turnos/" + id;
    }

    // ------------------------------------------------------------------
    //  Apoyo
    // ------------------------------------------------------------------

    private BigDecimal recaudado(Long turnoId) {
        BigDecimal productos = ventaRepository.sumarTotalPorTurno(turnoId);
        BigDecimal entradas = entradaRepository.sumarTotalPorTurno(turnoId, EstadoEntrada.ANULADA);
        BigDecimal total = (productos == null ? BigDecimal.ZERO : productos)
                .add(entradas == null ? BigDecimal.ZERO : entradas);
        return total;
    }

    private SesionUsuario usuarioActual(HttpSession session) {
        return (SesionUsuario) session.getAttribute(AuthInterceptor.ATRIBUTO_USUARIO);
    }
}
