package com.apkgym.domain;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;

public enum Periodo {
    DIA {
        @Override public LocalDate inicio(LocalDate fecha) { return fecha; }
    },
    SEMANA {
        @Override public LocalDate inicio(LocalDate fecha) { return fecha.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)); }
    },
    MES {
        @Override public LocalDate inicio(LocalDate fecha) { return fecha.withDayOfMonth(1); }
    };

    /** El primer día del periodo en que cae la fecha. */
    public abstract LocalDate inicio(LocalDate fecha);

    /** Dónde empieza el periodo que sigue. */
    public LocalDate siguiente(LocalDate inicio) {
        return this == DIA ? inicio.plusDays(1) : this == SEMANA ? inicio.plusWeeks(1) : inicio.plusMonths(1);
    }
}
