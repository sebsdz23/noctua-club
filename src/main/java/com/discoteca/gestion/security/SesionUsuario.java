package com.discoteca.gestion.security;

import com.discoteca.gestion.entity.RolNombre;
import com.discoteca.gestion.entity.Usuario;

import java.io.Serializable;

/**
 * Datos minimos del usuario autenticado que viajan en la sesion HTTP.
 * No se guarda la entidad completa para no arrastrar el contexto de JPA.
 */
public class SesionUsuario implements Serializable {

    private static final long serialVersionUID = 1L;

    private final Long id;
    private final String nombre;
    private final String usuario;
    private final RolNombre rol;

    public SesionUsuario(Usuario entidad) {
        this.id = entidad.getId();
        this.nombre = entidad.getNombre();
        this.usuario = entidad.getUsuario();
        this.rol = entidad.getRol().getNombre();
    }

    public Long getId() {
        return id;
    }

    public String getNombre() {
        return nombre;
    }

    public String getUsuario() {
        return usuario;
    }

    public RolNombre getRol() {
        return rol;
    }

    public String getRolEtiqueta() {
        return rol.getEtiqueta();
    }

    public boolean tieneRol(RolNombre... roles) {
        if (roles == null) {
            return false;
        }
        for (RolNombre r : roles) {
            if (r == rol) {
                return true;
            }
        }
        return false;
    }
}
