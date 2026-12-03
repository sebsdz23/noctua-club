package com.discoteca.gestion.entity;

public enum GravedadIncidencia {

    LEVE("Leve"),
    MEDIA("Media"),
    GRAVE("Grave");

    private final String etiqueta;

    GravedadIncidencia(String etiqueta) {
        this.etiqueta = etiqueta;
    }

    public String getEtiqueta() {
        return etiqueta;
    }
}
