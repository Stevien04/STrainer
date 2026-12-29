package com.apkgym.domain;

import java.util.Objects;

/** Las respuestas de la persona al empezar a entrenar con la app. */
public record PerfilEntreno(Disciplina disciplina, Nivel nivel, int diasPorSemana, Objetivo objetivo, int minutos) {
    public enum Disciplina { GYM, CALISTENIA, NATACION, HIBRIDO }
    public enum Nivel { PRINCIPIANTE, INTERMEDIO, AVANZADO }
    public enum Objetivo { BAJAR_GRASA, GANAR_MUSCULO, FUERZA, RESISTENCIA }

    public static final int DIAS_MINIMO = 2, DIAS_MAXIMO = 6;
    public static final int[] MINUTOS = {30, 45, 60, 90};

    public PerfilEntreno {
        Objects.requireNonNull(disciplina);
        Objects.requireNonNull(nivel);
        Objects.requireNonNull(objetivo);
        if (diasPorSemana < DIAS_MINIMO || diasPorSemana > DIAS_MAXIMO) throw new IllegalArgumentException("Días: " + diasPorSemana);
        if (minutos < 10 || minutos > 240) throw new IllegalArgumentException("Minutos: " + minutos);
    }
}
