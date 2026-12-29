package com.apkgym.domain;

import java.time.LocalDate;
import java.util.Objects;

/** El peso de un día. Hay como máximo uno por fecha. */
public record RegistroPeso(LocalDate fecha, double kg) {
    public RegistroPeso {
        Objects.requireNonNull(fecha);
        if (!esValido(kg)) throw new IllegalArgumentException("Peso fuera de rango: " + kg);
    }

    public static boolean esValido(double kg) {
        return kg >= 30 && kg <= 300;
    }
}
