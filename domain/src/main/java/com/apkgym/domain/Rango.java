package com.apkgym.domain;

import java.time.LocalDate;

/** Cuánto hacia atrás mira Progreso, contando hoy. */
public enum Rango {
    SEMANA(7), MES(30), TRIMESTRE(90);

    public final int dias;

    Rango(int dias) { this.dias = dias; }

    public LocalDate desde(LocalDate hoy) { return hoy.minusDays(dias - 1); }
}
