package com.discoteca.gestion.entity;

public enum EstadoIncidencia {

    ABIERTA("Abierta"),
    REVISADA("Revisada");

    private final String etiqueta;

    EstadoIncidencia(String etiqueta) {
        this.etiqueta = etiqueta;
    }

    public String getEtiqueta() {
        return etiqueta;
    }
}
