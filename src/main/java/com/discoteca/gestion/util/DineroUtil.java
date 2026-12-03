package com.discoteca.gestion.util;

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.util.Locale;

/** Formato de moneda usado en mensajes y reportes. */
public final class DineroUtil {

    private DineroUtil() {
    }

    public static String formatear(BigDecimal valor) {
        BigDecimal monto = valor == null ? BigDecimal.ZERO : valor;
        NumberFormat formato = NumberFormat.getCurrencyInstance(Locale.of("es", "CO"));
        return formato.format(monto);
    }
}
