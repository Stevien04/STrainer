package com.apkgym.domain;

import java.util.Objects;

/** Altura y peso destinado de la persona. */
public record Perfil(Altura altura, double metaKg) {
    public static final double IMC_MAXIMO_AL_SUBIR = 35;
    private static final double TOLERANCIA = 0.05;

    public Perfil {
        Objects.requireNonNull(altura);
        if (!RegistroPeso.esValido(metaKg)) throw new IllegalArgumentException("Meta fuera de rango: " + metaKg);
    }

    /** Bajar hasta un peso por debajo del saludable no se admite; subir hacia él, sí. */
    public boolean metaDemasiadoBaja(double actualKg) {
        return metaKg < actualKg && metaKg < altura.rangoIndicado().minimo() - TOLERANCIA;
    }

    /** Subir hasta un IMC de 35 o más no se admite; bajar hacia él, sí. */
    public boolean metaDemasiadoAlta(double actualKg) {
        return metaKg > actualKg && metaKg > altura.pesoParaImc(IMC_MAXIMO_AL_SUBIR) + TOLERANCIA;
    }

    /** Avance desde el peso inicial hasta la meta, entre 0 y 1. */
    public double avance(double inicialKg, double actualKg) {
        if (Math.abs(inicialKg - metaKg) < TOLERANCIA) return Math.abs(actualKg - metaKg) < TOLERANCIA ? 1 : 0;
        return Math.min(1, Math.max(0, (inicialKg - actualKg) / (inicialKg - metaKg)));
    }
}
