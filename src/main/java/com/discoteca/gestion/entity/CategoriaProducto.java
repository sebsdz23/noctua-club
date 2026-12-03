package com.discoteca.gestion.entity;

public enum CategoriaProducto {

    BEBIDA("Bebida"),
    COCTEL("Coctel"),
    SNACK("Snack"),
    OTRO("Otro");

    private final String etiqueta;

    CategoriaProducto(String etiqueta) {
        this.etiqueta = etiqueta;
    }

    public String getEtiqueta() {
        return etiqueta;
    }
}
