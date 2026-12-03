package com.discoteca.gestion.dao;

import com.discoteca.gestion.entity.Cliente;
import com.discoteca.gestion.entity.DetalleVenta;
import com.discoteca.gestion.entity.Entrada;
import com.discoteca.gestion.entity.EstadoEntrada;
import com.discoteca.gestion.entity.EstadoEvento;
import com.discoteca.gestion.entity.EstadoReserva;
import com.discoteca.gestion.entity.EstadoTurno;
import com.discoteca.gestion.entity.Evento;
import com.discoteca.gestion.entity.Incidencia;
import com.discoteca.gestion.entity.MovimientoInventario;
import com.discoteca.gestion.entity.Producto;
import com.discoteca.gestion.entity.RegistroIngreso;
import com.discoteca.gestion.entity.Reserva;
import com.discoteca.gestion.entity.TipoEntrada;
import com.discoteca.gestion.entity.TipoMovimiento;
import com.discoteca.gestion.entity.Turno;
import com.discoteca.gestion.entity.Usuario;
import com.discoteca.gestion.entity.Venta;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.PersistenceException;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Operaciones compuestas del Sprint 2: reservas, venta de entradas e ingreso.
 *
 * <p>Todas las escrituras se ejecutan dentro de una transaccion y bloquean el
 * registro critico con {@link LockModeType#PESSIMISTIC_WRITE}: el evento para
 * el control de aforo y la reserva/entrada para impedir el doble ingreso cuando
 * dos usuarios de taquilla trabajan a la vez.</p>
 *
 * <p>No es una capa service: es el DAO transaccional previsto por el diseno.
 * Los controladores lo llaman directamente igual que a un repositorio.</p>
 */
@Repository
public class OperacionDao {

    /** Estados de reserva que ocupan aforo. */
    public static final List<EstadoReserva> RESERVAS_QUE_OCUPAN =
            List.of(EstadoReserva.PENDIENTE, EstadoReserva.CONFIRMADA, EstadoReserva.INGRESADA);

    /** Estados de entrada que ocupan aforo. */
    public static final List<EstadoEntrada> ENTRADAS_QUE_OCUPAN =
            List.of(EstadoEntrada.VIGENTE, EstadoEntrada.UTILIZADA);

    @PersistenceContext
    private EntityManager em;

    // ==================================================================
    //  Reservas
    // ==================================================================

    @Transactional
    public Reserva crearReserva(Long clienteId, Long eventoId, int personas,
                                String observaciones, Long usuarioId) {
        Evento evento = bloquearEvento(eventoId);
        validarEventoParaOperar(evento);

        Cliente cliente = clienteId == null ? null : em.find(Cliente.class, clienteId);
        if (cliente == null) {
            throw new OperacionException("El cliente seleccionado no existe.");
        }
        if (!cliente.isActivo()) {
            throw new OperacionException("El cliente esta inactivo: activalo antes de registrar una reserva.");
        }
        if (personas < 1) {
            throw new OperacionException("La reserva debe ser para al menos una persona.");
        }

        Long vigentes = em.createQuery("""
                        select count(r)
                        from Reserva r
                        where r.cliente.id = :cliente
                          and r.evento.id = :evento
                          and r.estado <> :cancelada
                        """, Long.class)
                .setParameter("cliente", clienteId)
                .setParameter("evento", eventoId)
                .setParameter("cancelada", EstadoReserva.CANCELADA)
                .getSingleResult();
        if (vigentes != null && vigentes > 0) {
            throw new OperacionException(
                    "El cliente ya tiene una reserva vigente para este evento. Cancela la anterior antes de crear otra.");
        }

        long disponible = disponible(evento);
        if (personas > disponible) {
            throw new OperacionException("No hay aforo suficiente: solo quedan "
                    + disponible + " cupos para este evento.");
        }

        Reserva reserva = new Reserva();
        reserva.setCliente(cliente);
        reserva.setEvento(evento);
        reserva.setCantidadPersonas(personas);
        reserva.setObservaciones(limpiar(observaciones));
        reserva.setEstado(EstadoReserva.PENDIENTE);
        reserva.setFechaReserva(LocalDateTime.now());
        reserva.setRegistradaPor(usuario(usuarioId));
        em.persist(reserva);
        return reserva;
    }

    @Transactional
    public Reserva confirmarReserva(Long reservaId) {
        Reserva reserva = bloquearReserva(reservaId);
        if (reserva.getEstado() == EstadoReserva.CANCELADA) {
            throw new OperacionException("La reserva esta cancelada: no se puede confirmar.");
        }
        if (reserva.getEstado() == EstadoReserva.INGRESADA) {
            throw new OperacionException("El cliente ya ingreso con esta reserva.");
        }
        if (reserva.getEstado() == EstadoReserva.CONFIRMADA) {
            throw new OperacionException("La reserva ya estaba confirmada.");
        }
        reserva.setEstado(EstadoReserva.CONFIRMADA);
        return reserva;
    }

    @Transactional
    public Reserva cancelarReserva(Long reservaId) {
        Reserva reserva = bloquearReserva(reservaId);
        if (reserva.getEstado() == EstadoReserva.INGRESADA) {
            throw new OperacionException("El cliente ya ingreso con esta reserva: no se puede cancelar.");
        }
        if (reserva.getEstado() == EstadoReserva.CANCELADA) {
            throw new OperacionException("La reserva ya estaba cancelada.");
        }
        reserva.setEstado(EstadoReserva.CANCELADA);
        return reserva;
    }

    // ==================================================================
    //  Taquilla
    // ==================================================================

    @Transactional
    public Entrada venderEntradas(Long eventoId, Long clienteId, int cantidad,
                                  boolean cortesia, Long usuarioId) {
        Evento evento = bloquearEvento(eventoId);
        validarEventoParaOperar(evento);
        Turno turno = bloquearTurnoAbierto();

        if (cantidad < 1) {
            throw new OperacionException("La cantidad de entradas debe ser mayor que cero.");
        }
        if (cantidad > 1000) {
            throw new OperacionException("La cantidad maxima por venta es 1000 entradas.");
        }

        long disponible = disponible(evento);
        if (cantidad > disponible) {
            throw new OperacionException("No hay aforo suficiente: solo quedan "
                    + disponible + " cupos para este evento.");
        }

        Cliente cliente = null;
        if (clienteId != null) {
            cliente = em.find(Cliente.class, clienteId);
            if (cliente == null) {
                throw new OperacionException("El cliente seleccionado no existe.");
            }
            if (!cliente.isActivo()) {
                throw new OperacionException("El cliente esta inactivo: no se le pueden emitir entradas.");
            }
        }

        BigDecimal precio = cortesia ? BigDecimal.ZERO
                : (evento.getPrecioEntrada() == null ? BigDecimal.ZERO : evento.getPrecioEntrada());

        Entrada entrada = new Entrada();
        entrada.setEvento(evento);
        entrada.setCliente(cliente);
        entrada.setTipo(cortesia ? TipoEntrada.CORTESIA : TipoEntrada.TAQUILLA);
        entrada.setCantidad(cantidad);
        entrada.setPrecioUnitario(precio);
        entrada.setTotal(precio.multiply(BigDecimal.valueOf(cantidad)));
        entrada.setEstado(EstadoEntrada.VIGENTE);
        entrada.setTurno(turno);
        entrada.setEmitidaPor(usuario(usuarioId));
        entrada.setEmitidaEn(LocalDateTime.now());
        em.persist(entrada);
        return entrada;
    }

    @Transactional
    public Entrada anularEntrada(Long entradaId) {
        Entrada entrada = bloquearEntrada(entradaId);
        if (entrada.getEstado() == EstadoEntrada.UTILIZADA) {
            throw new OperacionException("La entrada ya fue utilizada: no se puede anular.");
        }
        if (entrada.getEstado() == EstadoEntrada.ANULADA) {
            throw new OperacionException("La entrada ya estaba anulada.");
        }
        entrada.setEstado(EstadoEntrada.ANULADA);
        return entrada;
    }

    // ==================================================================
    //  Control de ingreso
    // ==================================================================

    @Transactional
    public RegistroIngreso registrarIngresoPorReserva(Long reservaId, Long usuarioId) {
        Reserva reserva = bloquearReserva(reservaId);

        if (reserva.getEstado() == EstadoReserva.CANCELADA) {
            throw new OperacionException("La reserva esta cancelada: no permite el ingreso.");
        }
        if (reserva.getEstado() == EstadoReserva.INGRESADA) {
            throw new OperacionException("Esta reserva ya tiene un ingreso registrado.");
        }
        if (reserva.getEstado() == EstadoReserva.PENDIENTE) {
            throw new OperacionException("La reserva esta pendiente: confirmala antes de registrar el ingreso.");
        }
        Long existentes = em.createQuery(
                        "select count(i) from RegistroIngreso i where i.reserva.id = :id", Long.class)
                .setParameter("id", reservaId)
                .getSingleResult();
        if (existentes != null && existentes > 0) {
            throw new OperacionException("Esta reserva ya tiene un ingreso registrado.");
        }

        RegistroIngreso ingreso = new RegistroIngreso();
        ingreso.setEvento(reserva.getEvento());
        ingreso.setReserva(reserva);
        ingreso.setTipo(TipoEntrada.RESERVA);
        ingreso.setPersonas(reserva.getCantidadPersonas());
        ingreso.setRegistradoPor(usuario(usuarioId));
        ingreso.setFechaHora(LocalDateTime.now());
        em.persist(ingreso);

        reserva.setEstado(EstadoReserva.INGRESADA);
        return ingreso;
    }

    @Transactional
    public RegistroIngreso registrarIngresoPorEntrada(Long entradaId, Long usuarioId) {
        Entrada entrada = bloquearEntrada(entradaId);

        if (entrada.getReserva() != null) {
            throw new OperacionException(
                    "Esta entrada pertenece a una reserva: registra el ingreso con el codigo de la reserva.");
        }
        if (entrada.getEstado() == EstadoEntrada.ANULADA) {
            throw new OperacionException("La entrada esta anulada: no permite el ingreso.");
        }
        if (entrada.getEstado() == EstadoEntrada.UTILIZADA) {
            throw new OperacionException("Esta entrada ya fue utilizada.");
        }
        Long existentes = em.createQuery(
                        "select count(i) from RegistroIngreso i where i.entrada.id = :id", Long.class)
                .setParameter("id", entradaId)
                .getSingleResult();
        if (existentes != null && existentes > 0) {
            throw new OperacionException("Esta entrada ya tiene un ingreso registrado.");
        }

        RegistroIngreso ingreso = new RegistroIngreso();
        ingreso.setEvento(entrada.getEvento());
        ingreso.setEntrada(entrada);
        ingreso.setTipo(entrada.getTipo());
        ingreso.setPersonas(entrada.getCantidad());
        ingreso.setRegistradoPor(usuario(usuarioId));
        ingreso.setFechaHora(LocalDateTime.now());
        em.persist(ingreso);

        entrada.setEstado(EstadoEntrada.UTILIZADA);
        return ingreso;
    }

    // ==================================================================
    //  Turnos
    // ==================================================================

    /** Turno abierto actual, o {@code null} si no hay ninguno. */
    public Turno turnoAbierto() {
        List<Turno> abiertos = em.createQuery("""
                        select t from Turno t
                        where t.estado = :estado
                        order by t.fechaApertura desc
                        """, Turno.class)
                .setParameter("estado", EstadoTurno.ABIERTO)
                .setMaxResults(1)
                .getResultList();
        return abiertos.isEmpty() ? null : abiertos.get(0);
    }

    @Transactional
    public Turno abrirTurno(Long usuarioId) {
        if (turnoAbierto() != null) {
            throw new OperacionException("Ya hay un turno abierto. Cierralo antes de abrir otro.");
        }
        Turno turno = new Turno();
        turno.setResponsable(usuarioRequerido(usuarioId));
        turno.setFechaApertura(LocalDateTime.now());
        turno.setEstado(EstadoTurno.ABIERTO);
        turno.setAbierto(Boolean.TRUE);
        em.persist(turno);
        try {
            // El indice unico de la columna abierto es la ultima barrera
            // frente a dos aperturas simultaneas.
            em.flush();
        } catch (PersistenceException ex) {
            throw new OperacionException("Ya hay un turno abierto. Cierralo antes de abrir otro.");
        }
        return turno;
    }

    @Transactional
    public Turno cerrarTurno(Long turnoId, Long usuarioId, String observaciones) {
        Turno turno = bloquearTurno(turnoId);
        if (!turno.estaAbierto() || turno.getAbierto() == null) {
            throw new OperacionException("El turno ya estaba cerrado.");
        }

        LocalDateTime cierre = LocalDateTime.now();
        LocalDateTime apertura = turno.getFechaApertura() == null ? cierre : turno.getFechaApertura();

        BigDecimal totalProductos = em.createQuery("""
                        select coalesce(sum(v.total), 0)
                        from Venta v
                        where v.turno.id = :turno
                        """, BigDecimal.class)
                .setParameter("turno", turnoId)
                .getSingleResult();
        BigDecimal totalEntradas = em.createQuery("""
                        select coalesce(sum(e.total), 0)
                        from Entrada e
                        where e.turno.id = :turno
                          and e.estado <> :anulada
                        """, BigDecimal.class)
                .setParameter("turno", turnoId)
                .setParameter("anulada", EstadoEntrada.ANULADA)
                .getSingleResult();
        Long ingresos = em.createQuery("""
                        select count(i)
                        from RegistroIngreso i
                        where i.fechaHora between :desde and :hasta
                        """, Long.class)
                .setParameter("desde", apertura)
                .setParameter("hasta", cierre)
                .getSingleResult();
        Long incidencias = em.createQuery("""
                        select count(i)
                        from Incidencia i
                        where i.turno.id = :turno
                        """, Long.class)
                .setParameter("turno", turnoId)
                .getSingleResult();

        BigDecimal productos = totalProductos == null ? BigDecimal.ZERO : totalProductos;
        BigDecimal entradas = totalEntradas == null ? BigDecimal.ZERO : totalEntradas;

        turno.setTotalProductos(productos);
        turno.setTotalEntradas(entradas);
        turno.setTotalRecaudado(productos.add(entradas));
        turno.setTotalIngresos(ingresos == null ? 0 : ingresos.intValue());
        turno.setTotalIncidencias(incidencias == null ? 0 : incidencias.intValue());
        turno.setFechaCierre(cierre);
        turno.setCerradoPor(usuarioRequerido(usuarioId));
        turno.setEstado(EstadoTurno.CERRADO);
        turno.setAbierto(null);
        turno.setObservaciones(limpiar(observaciones));
        return turno;
    }

    // ==================================================================
    //  Venta de productos
    // ==================================================================

    /** Linea solicitada por la vista de ventas antes de validar existencias. */
    public record LineaVenta(Long productoId, int cantidad) {
    }

    @Transactional
    public Venta registrarVenta(List<LineaVenta> lineas, Long usuarioId, String observacion) {
        if (lineas == null || lineas.isEmpty()) {
            throw new OperacionException("Agrega al menos un producto a la venta.");
        }

        // Une lineas repetidas del mismo producto y las ordena por id para
        // bloquear siempre en el mismo orden y evitar interbloqueos.
        Map<Long, Integer> cantidades = new TreeMap<>();
        for (LineaVenta linea : lineas) {
            if (linea == null || linea.productoId() == null || linea.cantidad() <= 0) {
                continue;
            }
            cantidades.merge(linea.productoId(), linea.cantidad(), Integer::sum);
        }
        if (cantidades.isEmpty()) {
            throw new OperacionException("Agrega al menos un producto con cantidad mayor que cero.");
        }
        if (cantidades.size() > 50) {
            throw new OperacionException("Una venta admite maximo 50 productos diferentes.");
        }

        Turno turno = bloquearTurnoAbierto();
        Usuario vendedor = usuarioRequerido(usuarioId);

        BigDecimal total = BigDecimal.ZERO;
        List<DetalleVenta> detalles = new ArrayList<>();

        for (Map.Entry<Long, Integer> entrada : cantidades.entrySet()) {
            Producto producto = em.find(Producto.class, entrada.getKey(), LockModeType.PESSIMISTIC_WRITE);
            if (producto == null) {
                throw new OperacionException("El producto seleccionado ya no existe.");
            }
            if (!producto.isActivo()) {
                throw new OperacionException("El producto " + producto.getNombre() + " esta inactivo.");
            }

            int cantidad = entrada.getValue();
            if (cantidad > producto.getStock()) {
                throw new OperacionException("Stock insuficiente de " + producto.getNombre()
                        + ": solo quedan " + producto.getStock() + " unidades.");
            }

            BigDecimal precio = producto.getPrecio() == null ? BigDecimal.ZERO : producto.getPrecio();
            DetalleVenta detalle = new DetalleVenta();
            detalle.setProducto(producto);
            detalle.setCantidad(cantidad);
            detalle.setPrecioUnitario(precio);
            detalle.recalcularSubtotal();
            detalles.add(detalle);

            total = total.add(detalle.getSubtotal());
        }

        Venta venta = new Venta();
        venta.setTurno(turno);
        venta.setUsuario(vendedor);
        venta.setFechaHora(LocalDateTime.now());
        venta.setTotal(total);
        venta.setObservacion(limpiar(observacion));
        for (DetalleVenta detalle : detalles) {
            venta.agregarDetalle(detalle);
        }

        em.persist(venta);
        em.flush();

        for (DetalleVenta detalle : detalles) {
            Producto producto = detalle.getProducto();
            producto.setStock(producto.getStock() - detalle.getCantidad());

            MovimientoInventario movimiento = new MovimientoInventario();
            movimiento.setProducto(producto);
            movimiento.setTipo(TipoMovimiento.SALIDA);
            movimiento.setCantidad(detalle.getCantidad());
            movimiento.setStockResultante(producto.getStock());
            movimiento.setMotivo("Venta " + venta.getCodigo());
            movimiento.setUsuario(vendedor);
            movimiento.setTurno(turno);
            movimiento.setFechaHora(venta.getFechaHora());
            em.persist(movimiento);
        }
        return venta;
    }

    // ==================================================================
    //  Inventario
    // ==================================================================

    @Transactional
    public MovimientoInventario registrarMovimiento(Long productoId, TipoMovimiento tipo,
                                                    int cantidad, String motivo, Long usuarioId) {
        if (tipo == null) {
            throw new OperacionException("Debe indicar el tipo de movimiento.");
        }
        if (cantidad < 1) {
            throw new OperacionException("La cantidad del movimiento debe ser mayor que cero.");
        }
        if (cantidad > 100000) {
            throw new OperacionException("La cantidad del movimiento excede el limite permitido.");
        }
        String texto = limpiar(motivo);
        if (texto == null) {
            throw new OperacionException("El motivo del movimiento es obligatorio.");
        }
        if (productoId == null) {
            throw new OperacionException("Debe seleccionar un producto.");
        }

        Turno turno = bloquearTurnoAbierto();
        Producto producto = em.find(Producto.class, productoId, LockModeType.PESSIMISTIC_WRITE);
        if (producto == null) {
            throw new OperacionException("El producto seleccionado no existe.");
        }
        if (!producto.isActivo()) {
            throw new OperacionException("El producto " + producto.getNombre() + " esta inactivo.");
        }

        int nuevoStock;
        switch (tipo) {
            case ENTRADA -> nuevoStock = producto.getStock() + cantidad;
            case SALIDA -> {
                if (cantidad > producto.getStock()) {
                    throw new OperacionException("No puedes sacar " + cantidad + " unidades de "
                            + producto.getNombre() + ": solo hay " + producto.getStock() + ".");
                }
                nuevoStock = producto.getStock() - cantidad;
            }
            case AJUSTE -> {
                // El ajuste fija la existencia en la cantidad indicada.
                nuevoStock = cantidad;
            }
            default -> throw new OperacionException("Tipo de movimiento no soportado.");
        }

        if (nuevoStock < 0 || nuevoStock > 1000000) {
            throw new OperacionException("La existencia resultante no es valida.");
        }
        producto.setStock(nuevoStock);

        MovimientoInventario movimiento = new MovimientoInventario();
        movimiento.setProducto(producto);
        movimiento.setTipo(tipo);
        movimiento.setCantidad(cantidad);
        movimiento.setStockResultante(nuevoStock);
        movimiento.setMotivo(texto);
        movimiento.setUsuario(usuarioRequerido(usuarioId));
        movimiento.setTurno(turno);
        movimiento.setFechaHora(LocalDateTime.now());
        em.persist(movimiento);
        return movimiento;
    }

    // ==================================================================
    //  Apoyo interno
    // ==================================================================

    private Evento bloquearEvento(Long eventoId) {
        if (eventoId == null) {
            throw new OperacionException("Debe seleccionar un evento.");
        }
        Evento evento = em.find(Evento.class, eventoId, LockModeType.PESSIMISTIC_WRITE);
        if (evento == null) {
            throw new OperacionException("El evento seleccionado ya no existe.");
        }
        return evento;
    }

    private Reserva bloquearReserva(Long reservaId) {
        if (reservaId == null) {
            throw new OperacionException("Debe indicar la reserva.");
        }
        Reserva reserva = em.find(Reserva.class, reservaId, LockModeType.PESSIMISTIC_WRITE);
        if (reserva == null) {
            throw new OperacionException("La reserva no existe.");
        }
        return reserva;
    }

    private Entrada bloquearEntrada(Long entradaId) {
        if (entradaId == null) {
            throw new OperacionException("Debe indicar la entrada.");
        }
        Entrada entrada = em.find(Entrada.class, entradaId, LockModeType.PESSIMISTIC_WRITE);
        if (entrada == null) {
            throw new OperacionException("La entrada no existe.");
        }
        return entrada;
    }

    private Turno bloquearTurno(Long turnoId) {
        if (turnoId == null) {
            throw new OperacionException("Debe indicar el turno.");
        }
        Turno turno = em.find(Turno.class, turnoId, LockModeType.PESSIMISTIC_WRITE);
        if (turno == null) {
            throw new OperacionException("El turno no existe.");
        }
        return turno;
    }

    /**
     * Bloquea el turno abierto antes de una operacion de caja. Si el turno se
     * cierra mientras se registra la operacion, una de las dos transacciones
     * espera a la otra y no quedan ventas asociadas a un turno ya cerrado.
     */
    private Turno bloquearTurnoAbierto() {
        List<Turno> abiertos = em.createQuery("""
                        select t from Turno t
                        where t.estado = :estado
                        order by t.fechaApertura desc
                        """, Turno.class)
                .setParameter("estado", EstadoTurno.ABIERTO)
                .setLockMode(LockModeType.PESSIMISTIC_WRITE)
                .setMaxResults(1)
                .getResultList();
        if (abiertos.isEmpty()) {
            throw new OperacionException("No hay turno abierto: abre un turno antes de operar.");
        }
        return abiertos.get(0);
    }

    private void validarEventoParaOperar(Evento evento) {
        if (evento.getEstado() == EstadoEvento.CANCELADO) {
            throw new OperacionException("El evento esta cancelado: no admite reservas ni ventas.");
        }
        if (evento.getEstado() == EstadoEvento.FINALIZADO) {
            throw new OperacionException("El evento ya finalizo: no admite reservas ni ventas.");
        }
        if (evento.getFecha() != null && evento.getFecha().isBefore(LocalDate.now())) {
            throw new OperacionException("El evento ya paso: no admite reservas ni ventas.");
        }
    }

    private long disponible(Evento evento) {
        return Math.max(0, evento.getAforo() - ocupado(evento.getId()));
    }

    /** Personas que ocupan aforo: reservas vigentes + entradas sin reserva vigentes o usadas. */
    public long ocupado(Long eventoId) {
        Long porReservas = em.createQuery("""
                        select coalesce(sum(r.cantidadPersonas), 0)
                        from Reserva r
                        where r.evento.id = :evento
                          and r.estado in :estados
                        """, Long.class)
                .setParameter("evento", eventoId)
                .setParameter("estados", RESERVAS_QUE_OCUPAN)
                .getSingleResult();

        Long porEntradas = em.createQuery("""
                        select coalesce(sum(e.cantidad), 0)
                        from Entrada e
                        where e.evento.id = :evento
                          and e.reserva is null
                          and e.estado in :estados
                        """, Long.class)
                .setParameter("evento", eventoId)
                .setParameter("estados", ENTRADAS_QUE_OCUPAN)
                .getSingleResult();

        long reservas = porReservas == null ? 0 : porReservas;
        long entradas = porEntradas == null ? 0 : porEntradas;
        return reservas + entradas;
    }

    public long disponibleDeEvento(Evento evento) {
        return Math.max(0, evento.getAforo() - ocupado(evento.getId()));
    }

    private Usuario usuario(Long usuarioId) {
        return usuarioId == null ? null : em.find(Usuario.class, usuarioId);
    }

    private Usuario usuarioRequerido(Long usuarioId) {
        Usuario usuario = usuario(usuarioId);
        if (usuario == null) {
            throw new OperacionException("El usuario de la sesion ya no existe.");
        }
        return usuario;
    }

    private static String limpiar(String valor) {
        if (valor == null) {
            return null;
        }
        String texto = valor.trim();
        return texto.isEmpty() ? null : texto;
    }
}
