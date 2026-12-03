package com.discoteca.gestion.repository;

import com.discoteca.gestion.entity.Entrada;
import com.discoteca.gestion.entity.EstadoEntrada;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.Collection;
import java.util.List;

public interface EntradaRepository extends JpaRepository<Entrada, Long> {

    long countByEstadoIn(Collection<EstadoEntrada> estados);

    long countByEventoIdAndEstadoIn(Long eventoId, Collection<EstadoEntrada> estados);

    long countByTurnoId(Long turnoId);

    boolean existsByReservaId(Long reservaId);

    boolean existsByEventoId(Long eventoId);

    List<Entrada> findByEventoIdOrderByEmitidaEnDesc(Long eventoId);

    List<Entrada> findAllByOrderByEmitidaEnDesc();

    List<Entrada> findByTurnoIdOrderByEmitidaEnDesc(Long turnoId);

    List<Entrada> findByEventoIdAndEstadoOrderByEmitidaEnDesc(Long eventoId, EstadoEntrada estado);

    /** Personas que ocupan aforo por entradas vigentes o ya utilizadas del evento. */
    @Query("""
            select coalesce(sum(e.cantidad), 0)
            from Entrada e
            where e.evento.id = :eventoId
              and e.reserva is null
              and e.estado in :estados
            """)
    long sumarPersonasPorEvento(@Param("eventoId") Long eventoId,
                                @Param("estados") Collection<EstadoEntrada> estados);

    /** Recaudacion de entradas del turno, sin contar las anuladas. */
    @Query("""
            select coalesce(sum(e.total), 0)
            from Entrada e
            where e.turno.id = :turnoId
              and e.estado <> :anulada
            """)
    BigDecimal sumarTotalPorTurno(@Param("turnoId") Long turnoId,
                                  @Param("anulada") EstadoEntrada anulada);
}
