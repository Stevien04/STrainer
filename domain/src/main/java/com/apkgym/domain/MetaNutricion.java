package com.apkgym.domain;

import java.util.Optional;

/**
 * La meta de un día: kcal, macronutrientes en gramos y vasos de agua de 250 ml.
 *
 * <p>Gasto en reposo con Mifflin-St Jeor, por la actividad que dan los días de entrenamiento, y ajustado
 * según el objetivo. La proteína va por kilo de peso (con IMC sobre 30, por el peso de IMC 25), la grasa es
 * un 25 % de las kcal y los carbohidratos el resto.
 */
public record MetaNutricion(int kcal, int proteina, int carbos, int grasa, int vasos, boolean propia) {
    public static final int ML_POR_VASO = 250, VASOS_POR_DEFECTO = 8;
    /** Veces el gasto en reposo de un día normal, sin entrenar. */
    static final double ACTIVIDAD_DIARIA = 1.375;

    public static MetaNutricion calcular(PerfilNutricion perfil, double pesoKg, Altura altura, double metaKg,
                                         Optional<PerfilEntreno> entreno) {
        double gasto = reposo(perfil, pesoKg, altura) * actividad(entreno);

        double ajuste;
        double proteinaPorKg;
        if (entreno.isPresent()) {
            switch (entreno.get().objetivo()) {
                case BAJAR_GRASA: ajuste = 0.80; proteinaPorKg = 2.0; break;
                case GANAR_MUSCULO: ajuste = 1.10; proteinaPorKg = 1.8; break;
                case FUERZA: ajuste = 1.05; proteinaPorKg = 1.8; break;
                default: ajuste = 1.0; proteinaPorKg = 1.4; break;
            }
        } else {
            // Sin entrenamiento, el objetivo sale de la meta de peso.
            ajuste = metaKg < pesoKg - 1 ? 0.85 : metaKg > pesoKg + 1 ? 1.10 : 1.0;
            proteinaPorKg = 1.6;
        }
        int minimo = perfil.sexo() == PerfilNutricion.Sexo.HOMBRE ? 1500 : 1200;
        int kcal = perfil.kcalPropias().orElse(redondear(Math.max(minimo, gasto * ajuste), 10));

        double pesoProteina = pesoKg / (altura.metros() * altura.metros()) > 30 ? altura.pesoParaImc(25) : pesoKg;
        int proteina = (int) Math.round(Math.min(pesoProteina * proteinaPorKg, kcal * 0.35 / 4));
        int grasa = (int) Math.round(kcal * 0.25 / 9);
        int carbos = (int) Math.max(0, Math.round((kcal - proteina * 4 - grasa * 9) / 4.0));

        return new MetaNutricion(kcal, proteina, carbos, grasa, vasosAlDia(pesoKg, entreno.isPresent()), perfil.kcalPropias().isPresent());
    }

    /** Kcal que gasta el cuerpo en un día sin moverse (Mifflin-St Jeor). */
    static double reposo(PerfilNutricion perfil, double pesoKg, Altura altura) {
        return 10 * pesoKg + 6.25 * altura.metros() * 100 - 5 * perfil.edad() + (perfil.sexo() == PerfilNutricion.Sexo.HOMBRE ? 5 : -161);
    }

    /** El agua solo depende del peso: 35 ml por kilo y un vaso más si entrena, entre 6 y 16 vasos. */
    public static int vasosAlDia(double pesoKg, boolean entrena) {
        int vasos = (int) Math.ceil(pesoKg * 35 / ML_POR_VASO) + (entrena ? 1 : 0);
        return Math.max(6, Math.min(16, vasos));
    }

    /** Factor de actividad por días de entrenamiento a la semana. */
    static double actividad(Optional<PerfilEntreno> entreno) {
        if (entreno.isEmpty()) return ACTIVIDAD_DIARIA;
        int dias = entreno.get().diasPorSemana();
        return dias <= 3 ? ACTIVIDAD_DIARIA : dias <= 5 ? 1.55 : 1.725;
    }

    private static int redondear(double valor, int paso) { return (int) (Math.round(valor / paso) * paso); }
}
