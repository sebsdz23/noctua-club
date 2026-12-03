package com.discoteca.gestion.controller;

import com.discoteca.gestion.dao.OperacionDao;
import com.discoteca.gestion.dao.OperacionException;
import com.discoteca.gestion.entity.MovimientoInventario;
import com.discoteca.gestion.entity.EstadoTurno;
import com.discoteca.gestion.entity.Producto;
import com.discoteca.gestion.entity.RolNombre;
import com.discoteca.gestion.entity.TipoMovimiento;
import com.discoteca.gestion.entity.Turno;
import com.discoteca.gestion.repository.MovimientoInventarioRepository;
import com.discoteca.gestion.repository.ProductoRepository;
import com.discoteca.gestion.repository.TurnoRepository;
import com.discoteca.gestion.security.AuthInterceptor;
import com.discoteca.gestion.security.RolPermitido;
import com.discoteca.gestion.security.SesionUsuario;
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
 * Inventario: entradas, salidas y ajustes de existencias. Cada movimiento
 * queda asociado al turno abierto y al usuario que lo ejecuto. Las salidas
 * nunca pueden dejar el stock en negativo.
 */
@Controller
@RequestMapping("/inventario")
@RolPermitido({RolNombre.PROPIETARIO, RolNombre.ADMIN_TURNO, RolNombre.BARTENDER})
public class InventarioController {

    private final ProductoRepository productoRepository;
    private final MovimientoInventarioRepository movimientoRepository;
    private final TurnoRepository turnoRepository;
    private final OperacionDao operacionDao;

    public InventarioController(ProductoRepository productoRepository,
                                MovimientoInventarioRepository movimientoRepository,
                                TurnoRepository turnoRepository,
                                OperacionDao operacionDao) {
        this.productoRepository = productoRepository;
        this.movimientoRepository = movimientoRepository;
        this.turnoRepository = turnoRepository;
        this.operacionDao = operacionDao;
    }

    @GetMapping
    public String panel(@RequestParam(required = false) Long productoId,
                        Model model,
                        HttpSession session) {
        Producto seleccionado = productoId == null ? null : productoRepository.findById(productoId).orElse(null);
        List<MovimientoInventario> movimientos = seleccionado == null
                ? movimientoRepository.findTop50ByOrderByFechaHoraDesc()
                : movimientoRepository.findByProductoIdOrderByFechaHoraDesc(seleccionado.getId());

        Turno abierto = turnoRepository.findByEstado(EstadoTurno.ABIERTO)
                .orElse(null);

        model.addAttribute("productos", productoRepository.findAllByOrderByNombreAsc());
        model.addAttribute("movimientos", movimientos);
        model.addAttribute("productoSeleccionado", seleccionado);
        model.addAttribute("turnoAbierto", abierto);
        model.addAttribute("tipos", TipoMovimiento.values());
        model.addAttribute("puedeMover", puedeMover(session));
        model.addAttribute("stockBajo", productoRepository.listarStockBajo());
        model.addAttribute("totalMovimientos", movimientoRepository.count());
        return "inventario/index";
    }

    @PostMapping("/movimiento")
    @RolPermitido({RolNombre.PROPIETARIO, RolNombre.BARTENDER})
    public String registrar(@RequestParam Long productoId,
                            @RequestParam TipoMovimiento tipo,
                            @RequestParam int cantidad,
                            @RequestParam(required = false) String motivo,
                            HttpSession session,
                            RedirectAttributes flash) {
        try {
            MovimientoInventario movimiento = operacionDao.registrarMovimiento(
                    productoId, tipo, cantidad, motivo, usuarioActual(session).getId());
            flash.addFlashAttribute("exito",
                    "Movimiento registrado: " + movimiento.getTipo().getEtiqueta()
                            + " de " + movimiento.getCantidad() + " unidades de "
                            + movimiento.getProducto().getNombre()
                            + ". Existencia actual: " + movimiento.getStockResultante() + ".");
        } catch (OperacionException ex) {
            flash.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/inventario?productoId=" + productoId;
    }

    private boolean puedeMover(HttpSession session) {
        SesionUsuario actual = (SesionUsuario) session.getAttribute(AuthInterceptor.ATRIBUTO_USUARIO);
        return actual != null && actual.tieneRol(RolNombre.PROPIETARIO, RolNombre.BARTENDER);
    }

    private SesionUsuario usuarioActual(HttpSession session) {
        return (SesionUsuario) session.getAttribute(AuthInterceptor.ATRIBUTO_USUARIO);
    }
}
