package com.apkgym.domain;

import java.time.LocalDate;
import java.util.Objects;

/** Un entrenamiento hecho. Hay como máximo uno por día. */
public record Sesion(LocalDate fecha, String rutina, int minutos) {
    public static final int MINUTOS_MAXIMO = 600;

    public Sesion {
        Objects.requireNonNull(fecha);
        if (rutina == null || rutina.isBlank()) throw new IllegalArgumentException("Sin rutina");
        if (!minutosValidos(minutos)) throw new IllegalArgumentException("Minutos fuera de rango: " + minutos);
    }

    public static boolean minutosValidos(int minutos) { return minutos >= 1 && minutos <= MINUTOS_MAXIMO; }
}
