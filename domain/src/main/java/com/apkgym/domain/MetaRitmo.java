package com.apkgym.domain;

import java.time.LocalDate;
import java.util.Objects;

/** Lo que la persona quiere cambiar cada semana o cada mes. La decide ella; la recomendación es solo una ayuda. */
public record MetaRitmo(double kg, Cada cada) {
    public enum Cada {
        SEMANA(7), MES(365.25 / 12);

        private final double dias;

        Cada(double dias) { this.dias = dias; }

        double desdeSemanal(double kg) { return kg * dias / 7; }
    }

    private static final double MINIMO_SEMANAL = 0.02;
    private static final double MAXIMO_SEMANAL = 2;

    public MetaRitmo {
        Objects.requireNonNull(cada);
        if (!esValida(kg, cada)) throw new IllegalArgumentException("Meta fuera de rango: " + kg);
    }

    /** Admite metas ambiciosas, pero no las que nadie puede cumplir. */
    public static boolean esValida(double kg, Cada cada) {
        double semanal = semanal(kg, cada);
        return semanal >= MINIMO_SEMANAL && semanal <= MAXIMO_SEMANAL;
    }

    public double kgPorSemana() { return semanal(kg, cada); }

    public boolean masRapidaQue(RitmoSemanal recomendado) { return kgPorSemana() > recomendado.maximoKg() + 0.05; }

    /** Cuándo se completaría lo que falta cumpliendo esta meta. */
    public LocalDate llegada(double faltaKg, LocalDate hoy) {
        return hoy.plusDays((long) Math.ceil(faltaKg / kg * cada.dias - 1e-6));
    }

    private static double semanal(double kg, Cada cada) { return kg * 7 / cada.dias; }
}
