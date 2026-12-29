package com.apkgym.domain;

import java.time.LocalDate;
import java.util.Objects;
import java.util.Optional;

/**
 * Lo que se comió un día frente a lo que se gastó, y cuánto peso supone. Es una aproximación: el agua y la sal
 * mueven la balanza de un día a otro mucho más que esto.
 *
 * @param reposo  kcal que gasta el cuerpo sin moverse
 * @param entreno kcal de más por el entrenamiento hecho ese día
 */
public record BalanceDiario(LocalDate fecha, double comido, double reposo, double entreno) {
    /** Energía de un kilo de peso corporal. */
    public static final double KCAL_POR_KG = 7700;
    /** Con menos de la mitad del gasto en reposo, lo más probable es que falten comidas por anotar. */
    private static final double PARTE_MINIMA = 0.5;

    public BalanceDiario { Objects.requireNonNull(fecha); }

    /** @param sesion el entrenamiento marcado como hecho ese día, si lo hay */
    public static BalanceDiario de(LocalDate fecha, double comido, PerfilNutricion perfil, double pesoKg, Altura altura,
                                   Optional<Sesion> sesion, Optional<PerfilEntreno> entreno) {
        double extra = sesion.map(s -> (met(entreno) - MetaNutricion.ACTIVIDAD_DIARIA) * pesoKg * s.minutos() / 60).orElse(0.0);
        return new BalanceDiario(fecha, comido, MetaNutricion.reposo(perfil, pesoKg, altura), extra);
    }

    /** Todo lo gastado: el día normal y el entrenamiento. */
    public double gastado() { return reposo * MetaNutricion.ACTIVIDAD_DIARIA + entreno; }

    /** Kilos aproximados que suma o quita el día; negativo si baja. */
    public double kg() { return (comido - gastado()) / KCAL_POR_KG; }

    public boolean completo() { return comido >= reposo * PARTE_MINIMA; }

    /** Veces el gasto en reposo durante una sesión con sus descansos (Compendio de Actividades Físicas). */
    private static double met(Optional<PerfilEntreno> entreno) {
        if (entreno.isEmpty()) return 5;
        switch (entreno.get().disciplina()) {
            case NATACION: return 6;
            case HIBRIDO: return 5.5;
            default: return 5;
        }
    }
}
