package com.discoteca.gestion.repository;

import com.discoteca.gestion.entity.EstadoEvento;
import com.discoteca.gestion.entity.Evento;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;

public interface EventoRepository extends JpaRepository<Evento, Long> {

    List<Evento> findAllByOrderByFechaAscHoraInicioAsc();

    List<Evento> findTop5ByFechaGreaterThanEqualAndEstadoNotOrderByFechaAscHoraInicioAsc(
            LocalDate fecha, EstadoEvento estado);

    List<Evento> findByEstadoInOrderByFechaAscHoraInicioAsc(Collection<EstadoEvento> estados);

    long countByEstadoIn(Collection<EstadoEvento> estados);

    boolean existsByNombreIgnoreCaseAndFecha(String nombre, LocalDate fecha);

    boolean existsByNombreIgnoreCaseAndFechaAndIdNot(String nombre, LocalDate fecha, Long id);
}
