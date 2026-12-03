package com.discoteca.gestion.repository;

import com.discoteca.gestion.entity.MovimientoInventario;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface MovimientoInventarioRepository extends JpaRepository<MovimientoInventario, Long> {

    List<MovimientoInventario> findTop20ByOrderByFechaHoraDesc();

    List<MovimientoInventario> findTop50ByOrderByFechaHoraDesc();

    List<MovimientoInventario> findAllByOrderByFechaHoraDesc();

    List<MovimientoInventario> findByProductoIdOrderByFechaHoraDesc(Long productoId);

    List<MovimientoInventario> findByTurnoIdOrderByFechaHoraDesc(Long turnoId);

    long countByTurnoId(Long turnoId);
}
