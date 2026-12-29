package com.apkgym.domain;

import java.util.Objects;
import java.util.OptionalInt;

/** Lo que falta, además del peso y la estatura, para calcular la meta del día. Las kcal propias reemplazan el cálculo. */
public record PerfilNutricion(Sexo sexo, int edad, OptionalInt kcalPropias) {
    public enum Sexo { HOMBRE, MUJER }

    public static final int EDAD_MINIMA = 14, EDAD_MAXIMA = 90, KCAL_MINIMAS = 1000, KCAL_MAXIMAS = 6000;

    public PerfilNutricion {
        Objects.requireNonNull(sexo);
        Objects.requireNonNull(kcalPropias);
        if (!edadValida(edad)) throw new IllegalArgumentException("Edad fuera de rango: " + edad);
        if (kcalPropias.isPresent() && !kcalValidas(kcalPropias.getAsInt())) throw new IllegalArgumentException("Kcal fuera de rango");
    }

    public static boolean edadValida(int edad) { return edad >= EDAD_MINIMA && edad <= EDAD_MAXIMA; }

    public static boolean kcalValidas(int kcal) { return kcal >= KCAL_MINIMAS && kcal <= KCAL_MAXIMAS; }
}
