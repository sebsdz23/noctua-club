package com.discoteca.gestion.repository;

import com.discoteca.gestion.entity.Cliente;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ClienteRepository extends JpaRepository<Cliente, Long> {

    boolean existsByDocumento(String documento);

    boolean existsByDocumentoAndIdNot(String documento, Long id);

    Optional<Cliente> findByDocumento(String documento);

    List<Cliente> findAllByActivoTrueOrderByApellidoAscNombreAsc();

    List<Cliente> findAllByOrderByApellidoAscNombreAsc();

    long countByActivoTrue();

    List<Cliente> findByApellidoContainingIgnoreCaseOrNombreContainingIgnoreCaseOrDocumentoContainingIgnoreCase(
            String apellido, String nombre, String documento);

    /** Busqueda libre por nombre, apellido o documento (incluye inactivos). */
    @Query("""
            select c from Cliente c
            where lower(c.nombre) like lower(concat('%', :texto, '%'))
               or lower(c.apellido) like lower(concat('%', :texto, '%'))
               or lower(c.documento) like lower(concat('%', :texto, '%'))
            order by c.apellido asc, c.nombre asc
            """)
    List<Cliente> buscar(@Param("texto") String texto);
}
