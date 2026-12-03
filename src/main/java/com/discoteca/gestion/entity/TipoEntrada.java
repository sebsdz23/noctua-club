package com.discoteca.gestion.entity;

public enum TipoEntrada {

    RESERVA("Reserva"),
    TAQUILLA("Taquilla"),
    CORTESIA("Cortesia / autorizada");

    private final String etiqueta;

    TipoEntrada(String etiqueta) {
        this.etiqueta = etiqueta;
    }

    public String getEtiqueta() {
        return etiqueta;
    }
}
