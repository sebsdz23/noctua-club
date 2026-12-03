package com.discoteca.gestion.repository;

import com.discoteca.gestion.entity.DetalleVenta;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.List;

public interface DetalleVentaRepository extends JpaRepository<DetalleVenta, Long> {

    List<DetalleVenta> findByVentaIdOrderByIdAsc(Long ventaId);

    @Query("select coalesce(sum(d.cantidad), 0) from DetalleVenta d")
    long totalUnidadesVendidas();

    @Query("select coalesce(sum(d.cantidad), 0) from DetalleVenta d where d.venta.turno.id = :turnoId")
    long unidadesPorTurno(@Param("turnoId") Long turnoId);

    @Query("""
            select d.producto.nombre as nombre,
                   sum(d.cantidad) as cantidad,
                   sum(d.subtotal) as total
            from DetalleVenta d
            group by d.producto.id, d.producto.nombre
            order by sum(d.cantidad) desc
            """)
    List<ProductoVendido> masVendidos(Pageable pagina);

    @Query("""
            select d.producto.nombre as nombre,
                   sum(d.cantidad) as cantidad,
                   sum(d.subtotal) as total
            from DetalleVenta d
            where d.venta.turno.id = :turnoId
            group by d.producto.id, d.producto.nombre
            order by sum(d.cantidad) desc
            """)
    List<ProductoVendido> masVendidosPorTurno(@Param("turnoId") Long turnoId, Pageable pagina);

    /** Proyeccion de solo lectura para los reportes de productos mas vendidos. */
    interface ProductoVendido {

        String getNombre();

        Long getCantidad();

        BigDecimal getTotal();
    }
}
