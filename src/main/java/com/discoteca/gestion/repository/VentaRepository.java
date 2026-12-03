package com.discoteca.gestion.repository;

import com.discoteca.gestion.entity.Venta;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.List;

public interface VentaRepository extends JpaRepository<Venta, Long> {

    List<Venta> findTop20ByOrderByFechaHoraDesc();

    List<Venta> findAllByOrderByFechaHoraDesc();

    List<Venta> findByTurnoIdOrderByFechaHoraDesc(Long turnoId);

    long countByTurnoId(Long turnoId);

    /** Ventas propias del usuario o de los turnos que abrio o cerro. */
    @Query("""
            select v from Venta v
            join v.turno t
            left join t.cerradoPor c
            where v.usuario.id = :usuarioId
               or t.responsable.id = :usuarioId
               or c.id = :usuarioId
            order by v.fechaHora desc
            """)
    List<Venta> visiblesPara(@Param("usuarioId") Long usuarioId);

    @Query("select coalesce(sum(v.total), 0) from Venta v where v.turno.id = :turnoId")
    BigDecimal sumarTotalPorTurno(@Param("turnoId") Long turnoId);

    @Query("select coalesce(sum(v.total), 0) from Venta v")
    BigDecimal sumarTotalGeneral();
}
