package com.discoteca.gestion.repository;

import com.discoteca.gestion.entity.EstadoIncidencia;
import com.discoteca.gestion.entity.Incidencia;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface IncidenciaRepository extends JpaRepository<Incidencia, Long> {

    long countByEstado(EstadoIncidencia estado);

    long countByTurnoId(Long turnoId);

    boolean existsByEventoId(Long eventoId);

    List<Incidencia> findAllByOrderByFechaHoraDesc();

    List<Incidencia> findByUsuarioIdOrderByFechaHoraDesc(Long usuarioId);

    List<Incidencia> findByTurnoIdOrderByFechaHoraDesc(Long turnoId);
}
