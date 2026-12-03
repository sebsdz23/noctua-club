package com.discoteca.gestion.entity;

/**
 * Catalogo cerrado de roles del sistema. Una cuenta de usuario siempre
 * referencia exactamente uno de estos cinco valores.
 */
public enum RolNombre {

    PROPIETARIO("Propietario / Administrador"),
    ADMIN_TURNO("Administrador de turno"),
    TAQUILLA("Taquilla"),
    BARTENDER("Bartender"),
    SEGURIDAD("Seguridad");

    private final String etiqueta;

    RolNombre(String etiqueta) {
        this.etiqueta = etiqueta;
    }

    public String getEtiqueta() {
        return etiqueta;
    }
}
