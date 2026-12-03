package com.discoteca.gestion.util;

import java.util.Locale;

/**
 * Conversion de los codigos legibles que se muestran en pantalla
 * (RES-00001, ENT-00012) al identificador numerico de la base de datos.
 * Acepta tambien el numero solo, para que taquilla pueda teclearlo rapido.
 */
public final class CodigoUtil {

    private CodigoUtil() {
    }

    public static Long idReserva(String codigo) {
        return id(codigo, "RES-");
    }

    public static Long idEntrada(String codigo) {
        return id(codigo, "ENT-");
    }

    private static Long id(String codigo, String prefijo) {
        if (codigo == null) {
            return null;
        }
        String texto = codigo.trim().toUpperCase(Locale.ROOT);
        if (texto.startsWith(prefijo)) {
            texto = texto.substring(prefijo.length());
        }
        texto = texto.replaceAll("^0+(?=\\d)", "");
        if (texto.isEmpty() || !texto.matches("\\d{1,12}")) {
            return null;
        }
        return Long.valueOf(texto);
    }
}
