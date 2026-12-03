package com.discoteca.gestion.repository;

import com.discoteca.gestion.entity.RegistroIngreso;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;

public interface RegistroIngresoRepository extends JpaRepository<RegistroIngreso, Long> {

    boolean existsByReservaId(Long reservaId);

    boolean existsByEntradaId(Long entradaId);

    boolean existsByEventoId(Long eventoId);

    long countByFechaHoraBetween(LocalDateTime desde, LocalDateTime hasta);

    List<RegistroIngreso> findByEventoIdOrderByFechaHoraDesc(Long eventoId);

    List<RegistroIngreso> findAllByOrderByFechaHoraDesc();
}
