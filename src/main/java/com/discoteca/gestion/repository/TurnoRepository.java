package com.discoteca.gestion.repository;

import com.discoteca.gestion.entity.EstadoTurno;
import com.discoteca.gestion.entity.Turno;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface TurnoRepository extends JpaRepository<Turno, Long> {

    Optional<Turno> findByEstado(EstadoTurno estado);

    boolean existsByEstado(EstadoTurno estado);

    List<Turno> findTop10ByOrderByFechaAperturaDesc();

    List<Turno> findAllByOrderByFechaAperturaDesc();

    /** Turnos que el usuario abrio o cerro: base del reporte del administrador. */
    @Query("""
            select t from Turno t
            left join t.cerradoPor c
            where t.responsable.id = :usuarioId
               or c.id = :usuarioId
            order by t.fechaApertura desc
            """)
    List<Turno> visiblesPara(@Param("usuarioId") Long usuarioId);
}
