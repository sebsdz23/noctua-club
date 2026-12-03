package com.discoteca.gestion.entity;

public enum TipoMovimiento {

    ENTRADA("Entrada de inventario"),
    SALIDA("Salida de inventario"),
    AJUSTE("Ajuste");

    private final String etiqueta;

    TipoMovimiento(String etiqueta) {
        this.etiqueta = etiqueta;
    }

    public String getEtiqueta() {
        return etiqueta;
    }
}
