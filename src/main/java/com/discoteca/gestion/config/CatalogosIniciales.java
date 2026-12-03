package com.discoteca.gestion.config;

import com.discoteca.gestion.entity.Rol;
import com.discoteca.gestion.entity.RolNombre;
import com.discoteca.gestion.repository.RolRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

/**
 * Inicializa UNICAMENTE el catalogo de los cinco roles del sistema.
 * No se cargan clientes, eventos, reservas, productos, ventas ni incidencias:
 * el resto de la informacion se crea desde la interfaz.
 */
@Component
public class CatalogosIniciales implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(CatalogosIniciales.class);

    private final RolRepository rolRepository;

    public CatalogosIniciales(RolRepository rolRepository) {
        this.rolRepository = rolRepository;
    }

    @Override
    public void run(String... args) {
        if (rolRepository.count() > 0) {
            return;
        }
        for (RolNombre nombre : RolNombre.values()) {
            rolRepository.save(new Rol(nombre));
        }
        log.info("Catalogo de roles inicializado con {} roles", RolNombre.values().length);
    }
}
