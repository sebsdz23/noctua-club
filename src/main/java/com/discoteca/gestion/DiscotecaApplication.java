package com.discoteca.gestion;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Aplicacion monolito Spring MVC del sistema de gestion de la discoteca.
 * No existe capa service ni API REST: los controladores usan repositorios
 * y el DAO transaccional directamente.
 */
@SpringBootApplication
public class DiscotecaApplication {

    public static void main(String[] args) {
        SpringApplication.run(DiscotecaApplication.class, args);
    }
}
