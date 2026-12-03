package com.discoteca.gestion.repository;

import com.discoteca.gestion.entity.RolNombre;
import com.discoteca.gestion.entity.Usuario;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface UsuarioRepository extends JpaRepository<Usuario, Long> {

    Optional<Usuario> findByUsuario(String usuario);

    boolean existsByUsuario(String usuario);

    boolean existsByUsuarioAndIdNot(String usuario, Long id);

    boolean existsByCorreo(String correo);

    boolean existsByCorreoAndIdNot(String correo, Long id);

    List<Usuario> findAllByOrderByNombreAsc();

    long countByActivoTrue();

    long countByRolNombreAndActivoTrue(RolNombre nombre);
}
