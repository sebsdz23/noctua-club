package com.discoteca.gestion.repository;

import com.discoteca.gestion.entity.Rol;
import com.discoteca.gestion.entity.RolNombre;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface RolRepository extends JpaRepository<Rol, Long> {

    Optional<Rol> findByNombre(RolNombre nombre);

    List<Rol> findAllByOrderByNombreAsc();
}
