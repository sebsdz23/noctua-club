package com.discoteca.gestion.repository;

import com.discoteca.gestion.entity.Cliente;
import com.discoteca.gestion.entity.EstadoReserva;
import com.discoteca.gestion.entity.Reserva;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface ReservaRepository extends JpaRepository<Reserva, Long> {

    List<Reserva> findAllByOrderByFechaReservaDesc();

    Optional<Reserva> findFirstByClienteIdAndEventoIdAndEstadoNot(Long clienteId, Long eventoId, EstadoReserva estado);

    long countByEstadoIn(Collection<EstadoReserva> estados);

    boolean existsByEventoId(Long eventoId);

    long countByEventoIdAndEstadoIn(Long eventoId, Collection<EstadoReserva> estados);

    List<Reserva> findByCliente(Cliente cliente);

    List<Reserva> findByEventoIdOrderByFechaReservaDesc(Long eventoId);

    long countByEventoIdAndEstado(Long eventoId, EstadoReserva estado);

    long countByEstado(EstadoReserva estado);

    /** Busqueda libre por nombre, apellido o documento del cliente. */
    @Query("""
            select r from Reserva r
            where lower(r.cliente.nombre) like lower(concat('%', :texto, '%'))
               or lower(r.cliente.apellido) like lower(concat('%', :texto, '%'))
               or lower(r.cliente.documento) like lower(concat('%', :texto, '%'))
            order by r.fechaReserva desc
            """)
    List<Reserva> buscarPorCliente(@Param("texto") String texto);

    /** Personas que ocupan aforo por reservas vigentes del evento. */
    @Query("""
            select coalesce(sum(r.cantidadPersonas), 0)
            from Reserva r
            where r.evento.id = :eventoId
              and r.estado in :estados
            """)
    long sumarPersonasPorEvento(@Param("eventoId") Long eventoId,
                                @Param("estados") Collection<EstadoReserva> estados);
}
