package com.discoteca.gestion.controller;

import com.discoteca.gestion.dao.OperacionDao;
import com.discoteca.gestion.dao.OperacionException;
import com.discoteca.gestion.entity.Evento;
import com.discoteca.gestion.entity.RegistroIngreso;
import com.discoteca.gestion.entity.RolNombre;
import com.discoteca.gestion.repository.EventoRepository;
import com.discoteca.gestion.repository.RegistroIngresoRepository;
import com.discoteca.gestion.security.AuthInterceptor;
import com.discoteca.gestion.security.RolPermitido;
import com.discoteca.gestion.security.SesionUsuario;
import com.discoteca.gestion.util.CodigoUtil;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

/**
 * Control de ingreso al establecimiento. Valida el codigo de reserva o de
 * entrada, impide el doble ingreso y actualiza el estado del documento.
 * Todos los roles operativos acceden; el bartender no participa del control.
 */
@Controller
@RequestMapping("/ingresos")
@RolPermitido({RolNombre.PROPIETARIO, RolNombre.ADMIN_TURNO, RolNombre.TAQUILLA, RolNombre.SEGURIDAD})
public class IngresoController {

    private final RegistroIngresoRepository ingresoRepository;
    private final EventoRepository eventoRepository;
    private final OperacionDao operacionDao;

    public IngresoController(RegistroIngresoRepository ingresoRepository,
                             EventoRepository eventoRepository,
                             OperacionDao operacionDao) {
        this.ingresoRepository = ingresoRepository;
        this.eventoRepository = eventoRepository;
        this.operacionDao = operacionDao;
    }

    @GetMapping
    public String listar(@RequestParam(required = false) Long eventoId, Model model) {
        List<Evento> eventos = eventoRepository.findAllByOrderByFechaAscHoraInicioAsc();
        List<RegistroIngreso> ingresos = eventoId == null
                ? ingresoRepository.findAllByOrderByFechaHoraDesc()
                : ingresoRepository.findByEventoIdOrderByFechaHoraDesc(eventoId);

        Evento seleccionado = eventoId == null ? null
                : eventos.stream().filter(e -> e.getId().equals(eventoId)).findFirst().orElse(null);

        model.addAttribute("ingresos", ingresos);
        model.addAttribute("eventos", eventos);
        model.addAttribute("eventoSeleccionado", seleccionado);
        model.addAttribute("totalIngresos", ingresoRepository.count());
        return "ingresos/index";
    }

    @PostMapping("/reserva")
    public String ingresarReserva(@RequestParam(defaultValue = "") String codigo,
                                  @RequestParam(required = false) Long eventoId,
                                  HttpSession session,
                                  RedirectAttributes flash) {
        Long id = CodigoUtil.idReserva(codigo);
        if (id == null) {
            flash.addFlashAttribute("error",
                    "Codigo de reserva invalido. Usa el formato RES-00001 o solo el numero.");
            return redirigir(eventoId);
        }
        try {
            RegistroIngreso ingreso = operacionDao.registrarIngresoPorReserva(id, usuarioActual(session).getId());
            flash.addFlashAttribute("exito",
                    "Ingreso autorizado: reserva " + ingreso.getReserva().getCodigo()
                            + " para " + ingreso.getPersonas() + " persona(s).");
        } catch (OperacionException ex) {
            flash.addFlashAttribute("error", ex.getMessage());
        }
        return redirigir(eventoId);
    }

    @PostMapping("/entrada")
    public String ingresarEntrada(@RequestParam(defaultValue = "") String codigo,
                                  @RequestParam(required = false) Long eventoId,
                                  HttpSession session,
                                  RedirectAttributes flash) {
        Long id = CodigoUtil.idEntrada(codigo);
        if (id == null) {
            flash.addFlashAttribute("error",
                    "Codigo de entrada invalido. Usa el formato ENT-00001 o solo el numero.");
            return redirigir(eventoId);
        }
        try {
            RegistroIngreso ingreso = operacionDao.registrarIngresoPorEntrada(id, usuarioActual(session).getId());
            flash.addFlashAttribute("exito",
                    "Ingreso autorizado: entrada " + ingreso.getEntrada().getCodigo()
                            + " para " + ingreso.getPersonas() + " persona(s).");
        } catch (OperacionException ex) {
            flash.addFlashAttribute("error", ex.getMessage());
        }
        return redirigir(eventoId);
    }

    private String redirigir(Long eventoId) {
        return eventoId == null ? "redirect:/ingresos" : "redirect:/ingresos?eventoId=" + eventoId;
    }

    private SesionUsuario usuarioActual(HttpSession session) {
        return (SesionUsuario) session.getAttribute(AuthInterceptor.ATRIBUTO_USUARIO);
    }
}
