package com.discoteca.gestion.entity;

public enum EstadoTurno {

    ABIERTO("Abierto"),
    CERRADO("Cerrado");

    private final String etiqueta;

    EstadoTurno(String etiqueta) {
        this.etiqueta = etiqueta;
    }

    public String getEtiqueta() {
        return etiqueta;
    }
}
