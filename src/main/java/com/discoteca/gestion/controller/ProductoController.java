package com.discoteca.gestion.controller;

import com.discoteca.gestion.entity.CategoriaProducto;
import com.discoteca.gestion.entity.Producto;
import com.discoteca.gestion.entity.RolNombre;
import com.discoteca.gestion.repository.ProductoRepository;
import com.discoteca.gestion.security.AuthInterceptor;
import com.discoteca.gestion.security.RolPermitido;
import com.discoteca.gestion.security.SesionUsuario;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Min;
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

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Catalogo de productos. El propietario crea y edita; el administrador de turno
 * y el bartender consultan. Las existencias no se editan aqui: se modifican
 * unicamente con movimientos de inventario para conservar la trazabilidad.
 */
@Controller
@RequestMapping("/productos")
@RolPermitido({RolNombre.PROPIETARIO, RolNombre.ADMIN_TURNO, RolNombre.BARTENDER})
public class ProductoController {

    private final ProductoRepository productoRepository;

    public ProductoController(ProductoRepository productoRepository) {
        this.productoRepository = productoRepository;
    }

    @GetMapping
    public String listar(@RequestParam(required = false) String q,
                         @RequestParam(required = false) CategoriaProducto categoria,
                         Model model,
                         HttpSession session) {
        String texto = q == null ? null : q.trim();
        List<Producto> productos = (texto == null || texto.isEmpty())
                ? productoRepository.findAllByOrderByNombreAsc()
                : productoRepository.findByNombreContainingIgnoreCaseOrderByNombreAsc(texto);

        if (categoria != null) {
            productos = productos.stream().filter(p -> p.getCategoria() == categoria).toList();
        }

        model.addAttribute("productos", productos);
        model.addAttribute("busqueda", q);
        model.addAttribute("categoriaSeleccionada", categoria);
        model.addAttribute("categorias", CategoriaProducto.values());
        model.addAttribute("total", productos.size());
        model.addAttribute("bajos", productos.stream().filter(Producto::isStockBajo).count());
        model.addAttribute("gestiona", soloPropietario(session));
        model.addAttribute("puedeInventario", puedeInventario(session));
        return "productos/listar";
    }

    @GetMapping("/nuevo")
    @RolPermitido(RolNombre.PROPIETARIO)
    public String nuevo(Model model) {
        model.addAttribute("formulario", new FormularioProducto());
        model.addAttribute("edicion", false);
        model.addAttribute("categorias", CategoriaProducto.values());
        return "productos/formulario";
    }

    @PostMapping("/nuevo")
    @RolPermitido(RolNombre.PROPIETARIO)
    public String crear(@Valid @ModelAttribute("formulario") FormularioProducto formulario,
                        BindingResult resultado,
                        Model model,
                        RedirectAttributes flash) {
        validarNombre(formulario, null, resultado);
        if (resultado.hasErrors()) {
            model.addAttribute("edicion", false);
            model.addAttribute("categorias", CategoriaProducto.values());
            return "productos/formulario";
        }

        Producto producto = new Producto();
        aplicar(producto, formulario, true);
        producto.setActivo(true);
        producto.setCreadoEn(LocalDateTime.now());
        productoRepository.save(producto);

        flash.addFlashAttribute("exito", "Producto registrado con " + producto.getStock() + " unidades iniciales.");
        return "redirect:/productos";
    }

    @GetMapping("/{id}/editar")
    @RolPermitido(RolNombre.PROPIETARIO)
    public String editar(@PathVariable Long id, Model model) {
        Producto producto = buscar(id);
        model.addAttribute("formulario", FormularioProducto.desde(producto));
        model.addAttribute("edicion", true);
        model.addAttribute("categorias", CategoriaProducto.values());
        return "productos/formulario";
    }

    @PostMapping("/{id}/editar")
    @RolPermitido(RolNombre.PROPIETARIO)
    public String actualizar(@PathVariable Long id,
                             @Valid @ModelAttribute("formulario") FormularioProducto formulario,
                             BindingResult resultado,
                             Model model,
                             RedirectAttributes flash) {
        Producto producto = buscar(id);
        validarNombre(formulario, id, resultado);
        if (resultado.hasErrors()) {
            model.addAttribute("edicion", true);
            model.addAttribute("categorias", CategoriaProducto.values());
            return "productos/formulario";
        }

        // El stock no se toca en la edicion: solo cambia con movimientos.
        aplicar(producto, formulario, false);
        productoRepository.save(producto);

        flash.addFlashAttribute("exito", "Producto actualizado. Las existencias se gestionan desde Inventario.");
        return "redirect:/productos";
    }

    @PostMapping("/{id}/estado")
    @RolPermitido(RolNombre.PROPIETARIO)
    public String cambiarEstado(@PathVariable Long id, RedirectAttributes flash) {
        Producto producto = buscar(id);
        producto.setActivo(!producto.isActivo());
        productoRepository.save(producto);
        flash.addFlashAttribute("exito",
                producto.isActivo() ? "Producto activado." : "Producto desactivado. Ya no aparece en ventas.");
        return "redirect:/productos";
    }

    // ------------------------------------------------------------------
    //  Apoyo
    // ------------------------------------------------------------------

    private Producto buscar(Long id) {
        return productoRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Producto no encontrado"));
    }

    private void validarNombre(FormularioProducto formulario, Long id, BindingResult resultado) {
        if (resultado.hasFieldErrors("nombre") || formulario.getNombre() == null) {
            return;
        }
        String nombre = formulario.getNombre().trim();
        boolean duplicado = id == null
                ? productoRepository.existsByNombreIgnoreCase(nombre)
                : productoRepository.existsByNombreIgnoreCaseAndIdNot(nombre, id);
        if (duplicado) {
            resultado.rejectValue("nombre", "duplicado", "Ya existe un producto con ese nombre");
        }
    }

    private void aplicar(Producto producto, FormularioProducto formulario, boolean incluirStock) {
        producto.setNombre(formulario.getNombre().trim());
        producto.setCategoria(formulario.getCategoria());
        producto.setPrecio(formulario.getPrecio());
        producto.setStockMinimo(formulario.getStockMinimo());
        if (incluirStock) {
            producto.setStock(formulario.getStock());
        }
    }

    private boolean soloPropietario(HttpSession session) {
        return rol(session) == RolNombre.PROPIETARIO;
    }

    private boolean puedeInventario(HttpSession session) {
        RolNombre rol = rol(session);
        return rol == RolNombre.PROPIETARIO || rol == RolNombre.BARTENDER;
    }

    private RolNombre rol(HttpSession session) {
        SesionUsuario actual = (SesionUsuario) session.getAttribute(AuthInterceptor.ATRIBUTO_USUARIO);
        return actual == null ? null : actual.getRol();
    }

    // ------------------------------------------------------------------
    //  Formulario
    // ------------------------------------------------------------------

    public static class FormularioProducto {

        private Long id;

        @NotBlank(message = "El nombre del producto es obligatorio")
        @Size(max = 80, message = "El nombre admite maximo 80 caracteres")
        private String nombre;

        @NotNull(message = "La categoria es obligatoria")
        private CategoriaProducto categoria = CategoriaProducto.BEBIDA;

        @NotNull(message = "El precio es obligatorio")
        @DecimalMin(value = "0.00", message = "El precio no puede ser negativo")
        @Digits(integer = 8, fraction = 2, message = "El precio admite maximo dos decimales")
        private BigDecimal precio = BigDecimal.ZERO;

        @Min(value = 0, message = "Las existencias no pueden ser negativas")
        private int stock;

        @Min(value = 0, message = "El stock minimo no puede ser negativo")
        private int stockMinimo;

        public static FormularioProducto desde(Producto producto) {
            FormularioProducto f = new FormularioProducto();
            f.id = producto.getId();
            f.nombre = producto.getNombre();
            f.categoria = producto.getCategoria();
            f.precio = producto.getPrecio();
            f.stock = producto.getStock();
            f.stockMinimo = producto.getStockMinimo();
            return f;
        }

        public Long getId() {
            return id;
        }

        public void setId(Long id) {
            this.id = id;
        }

        public String getNombre() {
            return nombre;
        }

        public void setNombre(String nombre) {
            this.nombre = nombre;
        }

        public CategoriaProducto getCategoria() {
            return categoria;
        }

        public void setCategoria(CategoriaProducto categoria) {
            this.categoria = categoria;
        }

        public BigDecimal getPrecio() {
            return precio;
        }

        public void setPrecio(BigDecimal precio) {
            this.precio = precio;
        }

        public int getStock() {
            return stock;
        }

        public void setStock(int stock) {
            this.stock = stock;
        }

        public int getStockMinimo() {
            return stockMinimo;
        }

        public void setStockMinimo(int stockMinimo) {
            this.stockMinimo = stockMinimo;
        }
    }
}
