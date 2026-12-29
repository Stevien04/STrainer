package com.apkgym.domain;

import java.util.Objects;
import java.util.OptionalDouble;

/** Un ejercicio de una rutina: 4 series de 10 repeticiones con 20 kg, 3 de 400 metros… */
public record Ejercicio(String nombre, int series, int cantidad, Medida medida, OptionalDouble kg) {
    public enum Medida { REPETICIONES, SEGUNDOS, MINUTOS, METROS }

    public static final int LARGO_NOMBRE = 40, SERIES_MAXIMAS = 20, CANTIDAD_MAXIMA = 10_000;
    public static final double KG_MAXIMO = 500;

    public Ejercicio {
        nombre = nombre == null ? "" : nombre.trim();
        Objects.requireNonNull(medida);
        Objects.requireNonNull(kg);
        if (!nombreValido(nombre) || !seriesValidas(series) || !cantidadValida(cantidad) || !kgValido(kg)) {
            throw new IllegalArgumentException("Ejercicio no válido: " + nombre);
        }
    }

    public static boolean nombreValido(String nombre) {
        return nombre != null && !nombre.isBlank() && nombre.trim().length() <= LARGO_NOMBRE;
    }

    public static boolean seriesValidas(int series) { return series >= 1 && series <= SERIES_MAXIMAS; }

    public static boolean cantidadValida(int cantidad) { return cantidad >= 1 && cantidad <= CANTIDAD_MAXIMA; }

    /** Sin peso es válido: calistenia, natación, cardio. */
    public static boolean kgValido(OptionalDouble kg) {
        return kg.isEmpty() || (kg.getAsDouble() > 0 && kg.getAsDouble() <= KG_MAXIMO);
    }
}
