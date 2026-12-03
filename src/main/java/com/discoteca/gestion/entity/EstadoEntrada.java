package com.discoteca.gestion.entity;

public enum EstadoEntrada {

    VIGENTE("Vigente"),
    UTILIZADA("Utilizada"),
    ANULADA("Anulada");

    private final String etiqueta;

    EstadoEntrada(String etiqueta) {
        this.etiqueta = etiqueta;
    }

    public String getEtiqueta() {
        return etiqueta;
    }
}
