package com.example.PortoesDoCeu.util;

public final class CpfUtils {

    private CpfUtils() {
    }

    public static String somenteDigitos(String valor) {
        if (valor == null) {
            return null;
        }

        String digitos = valor.replaceAll("\\D", "");
        return digitos.isEmpty() ? null : digitos;
    }
}
