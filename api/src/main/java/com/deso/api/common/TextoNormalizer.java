package com.deso.api.common;

import java.util.Locale;

/**
 * Utilitario transversal para cumplir la regla de entrada en MAYÚSCULAS del sistema Capit@l Humano.
 */
public final class TextoNormalizer {

    private TextoNormalizer() {
    }

    /**
     * Normaliza un texto literal recortando espacios extremos y convirtiéndolo a MAYÚSCULAS.
     *
     * @param valor cadena original (puede ser null)
     * @return cadena normalizada o null si la entrada era null
     */
    public static String aMayusculas(String valor) {
        if (valor == null) {
            return null;
        }
        return valor.trim().toUpperCase(Locale.ROOT);
    }
}
