package com.discoteca.gestion.repository;

import com.discoteca.gestion.entity.Producto;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface ProductoRepository extends JpaRepository<Producto, Long> {

    List<Producto> findAllByActivoTrueOrderByNombreAsc();

    List<Producto> findAllByOrderByNombreAsc();

    List<Producto> findByNombreContainingIgnoreCaseOrderByNombreAsc(String nombre);

    boolean existsByNombreIgnoreCase(String nombre);

    boolean existsByNombreIgnoreCaseAndIdNot(String nombre, Long id);

    long countByActivoTrue();

    long countByActivoTrueAndStockGreaterThan(int stock);

    /** Productos activos cuyo stock esta en o por debajo del minimo. */
    @Query("select count(p) from Producto p where p.activo = true and p.stock <= p.stockMinimo")
    long contarStockBajo();

    @Query("select p from Producto p where p.activo = true and p.stock <= p.stockMinimo order by p.stock asc, p.nombre asc")
    List<Producto> listarStockBajo();
}
