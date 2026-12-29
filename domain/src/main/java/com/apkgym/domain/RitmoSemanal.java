package com.apkgym.domain;

import java.util.Optional;

/** Cambio de peso recomendado por semana según el peso y el IMC de la persona. */
public record RitmoSemanal(boolean bajar, double minimoKg, double maximoKg, double faltaKg,
                           int semanasMinimo, int semanasMaximo) {
    private static final int SEMANAS_POR_MES = 4;

    /** Vacío si ya está en su meta. */
    public static Optional<RitmoSemanal> para(double actualKg, Perfil perfil) {
        double falta = Math.abs(actualKg - perfil.metaKg());
        if (falta < 0.05) return Optional.empty();

        boolean bajar = perfil.metaKg() < actualKg;
        boolean conExceso = Imc.de(actualKg, perfil.altura()).valor() >= 25;
        double desde = bajar && conExceso ? 0.005 : 0.0025;
        double minimo = Math.max(0.1, unDecimal(actualKg * desde));
        double maximo = Math.max(minimo, Math.min(1, unDecimal(actualKg * desde * 2)));
        return Optional.of(new RitmoSemanal(bajar, minimo, maximo, falta, semanas(falta, maximo), semanas(falta, minimo)));
    }

    public double minimoAlMes() { return minimoKg * SEMANAS_POR_MES; }

    public double maximoAlMes() { return maximoKg * SEMANAS_POR_MES; }

    private static double unDecimal(double n) { return Math.round(n * 10) / 10.0; }

    private static int semanas(double falta, double ritmo) { return (int) Math.ceil(falta / ritmo - 1e-9); }
}
