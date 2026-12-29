package com.apkgym.domain;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;

public enum Periodo {
    DIA {
        @Override LocalDate inicio(LocalDate fecha) { return fecha; }
    },
    SEMANA {
        @Override LocalDate inicio(LocalDate fecha) { return fecha.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)); }
    },
    MES {
        @Override LocalDate inicio(LocalDate fecha) { return fecha.withDayOfMonth(1); }
    };

    abstract LocalDate inicio(LocalDate fecha);
}
