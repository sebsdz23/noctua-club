package com.discoteca.gestion.controller;

import com.discoteca.gestion.dao.OperacionDao;
import com.discoteca.gestion.dao.OperacionException;
import com.discoteca.gestion.entity.DetalleVenta;
import com.discoteca.gestion.entity.EstadoTurno;
import com.discoteca.gestion.entity.Producto;
import com.discoteca.gestion.entity.RolNombre;
import com.discoteca.gestion.entity.Turno;
import com.discoteca.gestion.entity.Venta;
import com.discoteca.gestion.repository.DetalleVentaRepository;
import com.discoteca.gestion.repository.ProductoRepository;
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
import java.util.ArrayList;
import java.util.List;

/**
 * Ventas de productos. El propietario ve todo el historial; el administrador de
 * turno y el bartender ven las ventas propias o las de los turnos que tuvieron
 * a cargo. Toda venta descuenta stock dentro de la misma transaccion y exige un
 * turno abierto.
 */
@Controller
@RequestMapping("/ventas")
@RolPermitido({RolNombre.PROPIETARIO, RolNombre.ADMIN_TURNO, RolNombre.BARTENDER})
public class VentaController {

    private final VentaRepository ventaRepository;
    private final DetalleVentaRepository detalleVentaRepository;
    private final ProductoRepository productoRepository;
    private final TurnoRepository turnoRepository;
    private final OperacionDao operacionDao;

    public VentaController(VentaRepository ventaRepository,
                           DetalleVentaRepository detalleVentaRepository,
                           ProductoRepository productoRepository,
                           TurnoRepository turnoRepository,
                           OperacionDao operacionDao) {
        this.ventaRepository = ventaRepository;
        this.detalleVentaRepository = detalleVentaRepository;
        this.productoRepository = productoRepository;
        this.turnoRepository = turnoRepository;
        this.operacionDao = operacionDao;
    }

    @GetMapping
    public String listar(Model model, HttpSession session) {
        SesionUsuario actual = usuarioActual(session);
        boolean propietario = actual.tieneRol(RolNombre.PROPIETARIO);
        List<Venta> ventas = propietario
                ? ventaRepository.findAllByOrderByFechaHoraDesc()
                : ventaRepository.visiblesPara(actual.getId());

        BigDecimal total = BigDecimal.ZERO;
        for (Venta venta : ventas) {
            if (venta.getTotal() != null) {
                total = total.add(venta.getTotal());
            }
        }

        Turno abierto = turnoRepository.findByEstado(EstadoTurno.ABIERTO).orElse(null);
        long unidades = propietario
                ? detalleVentaRepository.totalUnidadesVendidas()
                : (abierto == null ? 0 : detalleVentaRepository.unidadesPorTurno(abierto.getId()));

        model.addAttribute("ventas", ventas);
        model.addAttribute("totalListado", total);
        model.addAttribute("unidadesTurno", unidades);
        model.addAttribute("turnoAbierto", abierto);
        model.addAttribute("propietario", propietario);
        model.addAttribute("puedeVender", actual.tieneRol(RolNombre.PROPIETARIO, RolNombre.BARTENDER));
        return "ventas/listar";
    }

    @GetMapping("/nueva")
    @RolPermitido({RolNombre.PROPIETARIO, RolNombre.BARTENDER})
    public String nueva(Model model, RedirectAttributes flash) {
        Turno abierto = turnoRepository.findByEstado(EstadoTurno.ABIERTO).orElse(null);
        if (abierto == null) {
            flash.addFlashAttribute("error", "No hay turno abierto: abre un turno antes de vender.");
            return "redirect:/turnos";
        }
        cargarCatalogos(model, abierto);
        return "ventas/formulario";
    }

    @PostMapping("/nueva")
    @RolPermitido({RolNombre.PROPIETARIO, RolNombre.BARTENDER})
    public String registrar(@RequestParam(required = false) List<String> productoId,
                            @RequestParam(required = false) List<String> cantidad,
                            @RequestParam(required = false) String observacion,
                            Model model,
                            HttpSession session,
                            RedirectAttributes flash) {
        Turno abierto = turnoRepository.findByEstado(EstadoTurno.ABIERTO).orElse(null);
        if (abierto == null) {
            flash.addFlashAttribute("error", "No hay turno abierto: abre un turno antes de vender.");
            return "redirect:/turnos";
        }

        try {
            List<OperacionDao.LineaVenta> lineas = leerLineas(productoId, cantidad);
            Venta venta = operacionDao.registrarVenta(lineas, usuarioActual(session).getId(), observacion);
            flash.addFlashAttribute("exito",
                    "Venta " + venta.getCodigo() + " registrada por "
                            + DineroUtil.formatear(venta.getTotal()) + ".");
            return "redirect:/ventas/" + venta.getId();
        } catch (OperacionException ex) {
            model.addAttribute("error", ex.getMessage());
            cargarCatalogos(model, abierto);
            return "ventas/formulario";
        }
    }

    @GetMapping("/{id}")
    public String detalle(@PathVariable Long id, Model model, HttpSession session) {
        Venta venta = ventaRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Venta no encontrada"));

        if (!puedeVer(venta, usuarioActual(session))) {
            return "redirect:/acceso-denegado";
        }

        List<DetalleVenta> detalles = detalleVentaRepository.findByVentaIdOrderByIdAsc(id);
        model.addAttribute("venta", venta);
        model.addAttribute("detalles", detalles);
        model.addAttribute("unidades", detalles.stream().mapToInt(DetalleVenta::getCantidad).sum());
        return "ventas/detalle";
    }

    // ------------------------------------------------------------------
    //  Apoyo
    // ------------------------------------------------------------------

    private void cargarCatalogos(Model model, Turno turno) {
        List<Producto> productos = productoRepository.findAllByActivoTrueOrderByNombreAsc().stream()
                .filter(p -> p.getStock() > 0)
                .toList();
        model.addAttribute("productos", productos);
        model.addAttribute("turnoAbierto", turno);
    }

    private List<OperacionDao.LineaVenta> leerLineas(List<String> productos, List<String> cantidades) {
        List<OperacionDao.LineaVenta> lineas = new ArrayList<>();
        if (productos == null || cantidades == null) {
            return lineas;
        }
        int tamano = Math.min(productos.size(), cantidades.size());
        for (int i = 0; i < tamano; i++) {
            Long id = numero(productos.get(i));
            Integer cantidad = entero(cantidades.get(i));
            if (id == null || cantidad == null || cantidad <= 0) {
                continue;
            }
            lineas.add(new OperacionDao.LineaVenta(id, cantidad));
        }
        return lineas;
    }

    private Long numero(String valor) {
        try {
            return valor == null || valor.isBlank() ? null : Long.valueOf(valor.trim());
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    private Integer entero(String valor) {
        try {
            return valor == null || valor.isBlank() ? null : Integer.valueOf(valor.trim());
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    private boolean puedeVer(Venta venta, SesionUsuario actual) {
        if (actual.tieneRol(RolNombre.PROPIETARIO)) {
            return true;
        }
        if (venta.getUsuario() != null && actual.getId().equals(venta.getUsuario().getId())) {
            return true;
        }
        if (venta.getTurno() == null) {
            return false;
        }
        if (venta.getTurno().getResponsable() != null
                && actual.getId().equals(venta.getTurno().getResponsable().getId())) {
            return true;
        }
        return venta.getTurno().getCerradoPor() != null
                && actual.getId().equals(venta.getTurno().getCerradoPor().getId());
    }

    private SesionUsuario usuarioActual(HttpSession session) {
        return (SesionUsuario) session.getAttribute(AuthInterceptor.ATRIBUTO_USUARIO);
    }
}
