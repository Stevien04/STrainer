package com.apkgym.domain;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.OptionalDouble;
import java.util.TreeMap;

/** Peso promedio de un periodo y su cambio respecto al anterior. */
public record PuntoProgreso(LocalDate inicio, double kg, OptionalDouble cambio) {

    /** Agrupa los registros, del periodo más antiguo al más reciente. */
    public static List<PuntoProgreso> agrupar(List<RegistroPeso> registros, Periodo periodo) {
        Map<LocalDate, List<Double>> grupos = new TreeMap<>();
        for (RegistroPeso r : registros) {
            grupos.computeIfAbsent(periodo.inicio(r.fecha()), k -> new ArrayList<>()).add(r.kg());
        }
        List<PuntoProgreso> puntos = new ArrayList<>();
        for (Map.Entry<LocalDate, List<Double>> g : grupos.entrySet()) {
            double kg = g.getValue().stream().mapToDouble(Double::doubleValue).average().getAsDouble();
            OptionalDouble cambio = puntos.isEmpty() ? OptionalDouble.empty()
                    : OptionalDouble.of(kg - puntos.get(puntos.size() - 1).kg());
            puntos.add(new PuntoProgreso(g.getKey(), kg, cambio));
        }
        return puntos;
    }
}
