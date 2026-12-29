package com.apkgym.domain;

import java.time.LocalDate;
import java.util.Objects;

/** Un entrenamiento hecho. Hay como máximo uno por día. */
public record Sesion(LocalDate fecha, String rutina, int minutos) {
    public Sesion {
        Objects.requireNonNull(fecha);
        if (rutina == null || rutina.isBlank()) throw new IllegalArgumentException("Sin rutina");
        if (minutos < 1 || minutos > 600) throw new IllegalArgumentException("Minutos fuera de rango: " + minutos);
    }
}
