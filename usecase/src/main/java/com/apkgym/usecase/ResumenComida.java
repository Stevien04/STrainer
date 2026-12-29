package com.apkgym.usecase;

import com.apkgym.domain.Comida;
import com.apkgym.domain.Consumo;
import com.apkgym.domain.MetaNutricion;
import com.apkgym.domain.Nutrientes;
import com.apkgym.domain.PerfilNutricion;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Todo lo que las pantallas muestran sobre la comida de un día. Sin meta mientras falte el perfil de comida
 * o el peso y la estatura; {@code faltaPeso} dice cuál de los dos. {@code margenKcal} es cuánto puede desviarse el total.
 */
public record ResumenComida(
        LocalDate fecha,
        Optional<PerfilNutricion> perfil,
        Optional<MetaNutricion> meta,
        boolean faltaPeso,
        Map<Comida, List<Consumo>> porComida,
        Nutrientes total,
        double margenKcal,
        int vasos,
        int metaVasos,
        List<String> recientes) {

    public boolean anotada(Comida comida) { return !porComida.get(comida).isEmpty(); }

    public Nutrientes de(Comida comida) {
        Nutrientes suma = Nutrientes.CERO;
        for (Consumo c : porComida.get(comida)) suma = suma.mas(c.nutrientes());
        return suma;
    }
}
