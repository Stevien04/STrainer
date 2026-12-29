package com.apkgym.app;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/** Texto y números tal como se ven y se escriben en pantalla. */
final class Formato {
    static final Locale ES = Locale.forLanguageTag("es");

    private Formato() { }

    static String decimal(double n) { return String.format(Locale.ROOT, "%.1f", n); }

    /** 75 en vez de 75.0. */
    static String corto(double n) { return decimal(n).replaceAll("\\.0$", ""); }

    /** Hasta dos decimales, tal como se escribió: 0.25, 0.5, 2. */
    static String exacto(double n) {
        return BigDecimal.valueOf(n).setScale(2, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString();
    }

    static String altura(double metros) { return String.format(Locale.ROOT, "%.2f", metros); }

    static String conSigno(double n) {
        String valor = decimal(Math.abs(n));
        return valor.equals("0.0") ? valor : (n < 0 ? "-" : "+") + valor;
    }

    static String rango(double a, double b) {
        String desde = decimal(a), hasta = decimal(b);
        return (desde.equals(hasta) ? desde : desde + " a " + hasta) + " kg";
    }

    static String fecha(LocalDate fecha, String patron) {
        return DateTimeFormatter.ofPattern(patron, ES).format(fecha).replace(".", "");
    }

    static String mayuscula(String texto) { return texto.isEmpty() ? texto : texto.substring(0, 1).toUpperCase(ES) + texto.substring(1); }

    /** 150 → «2 h 30 min», 120 → «2 h», 45 → «45 min». */
    static String duracion(int minutos) {
        int h = minutos / 60, m = minutos % 60;
        return h == 0 ? m + " min" : m == 0 ? h + " h" : h + " h " + m + " min";
    }

    static String letraDia(LocalDate fecha) { return String.valueOf("LMXJVSD".charAt(fecha.getDayOfWeek().getValue() - 1)); }

    /** Acepta coma o punto. NaN si no es un número. */
    static double numero(CharSequence texto) {
        String t = texto == null ? "" : texto.toString().trim().replace(',', '.');
        return t.matches("\\d+(\\.\\d+)?") ? Double.parseDouble(t) : Double.NaN;
    }

    /** Se pide en metros; 175 se entiende como centímetros. */
    static double metros(CharSequence texto) {
        double n = numero(texto);
        return n > 3 ? n / 100 : n;
    }
}
