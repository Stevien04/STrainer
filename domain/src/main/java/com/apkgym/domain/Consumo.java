package com.apkgym.domain;

import java.time.LocalDate;
import java.util.Objects;
import java.util.Optional;

/**
 * Lo que se comió en un momento del día. Guarda los nutrientes ya calculados,
 * así el historial no cambia si el catálogo se corrige.
 *
 * @param porcion  lo que se eligió, para una unidad
 * @param margen   desviación relativa posible: 0,12 es ±12 %
 * @param eleccion para volver a abrirlo y corregirlo; vacía en lo anotado con versiones anteriores
 */
public record Consumo(long id, LocalDate fecha, Comida comida, String alimento, String porcion, double porciones,
                      Nutrientes nutrientes, double margen, Optional<Eleccion> eleccion) {
    public static final double PORCIONES_MINIMO = 0.25, PORCIONES_MAXIMO = 20;

    public Consumo {
        Objects.requireNonNull(fecha);
        Objects.requireNonNull(comida);
        Objects.requireNonNull(nutrientes);
        Objects.requireNonNull(eleccion);
        if (alimento == null || alimento.isBlank()) throw new IllegalArgumentException("Sin alimento");
        if (!porcionesValidas(porciones)) throw new IllegalArgumentException("Porciones fuera de rango: " + porciones);
        if (margen < 0 || margen >= 1) throw new IllegalArgumentException("Margen fuera de rango: " + margen);
    }

    public static boolean porcionesValidas(double porciones) {
        return porciones >= PORCIONES_MINIMO && porciones <= PORCIONES_MAXIMO;
    }

    /** Lo que suma un alimento del catálogo medido así. */
    public static Consumo de(LocalDate fecha, Comida comida, Alimento alimento, Eleccion e) {
        Medida m = alimento.medir(e);
        return new Consumo(0, fecha, comida, alimento.nombre(), m.descripcion(), e.cantidad(), m.nutrientes(), m.margen(), Optional.of(e));
    }

    /** {@code porciones} veces la opción que viene marcada. */
    public static Consumo de(LocalDate fecha, Comida comida, Alimento alimento, double porciones) {
        return de(fecha, comida, alimento, alimento.inicial().conCantidad(porciones));
    }

    public Consumo conId(long nuevo) { return new Consumo(nuevo, fecha, comida, alimento, porcion, porciones, nutrientes, margen, eleccion); }

    /**
     * Cuántas kcal puede desviarse la suma. Los errores de cada alimento van en ambos sentidos y en parte se compensan,
     * por eso se combinan en cuadratura y no se suman tal cual.
     */
    public static double margenKcal(Iterable<Consumo> consumos) {
        double suma = 0;
        for (Consumo c : consumos) suma += Math.pow(c.nutrientes.kcal() * c.margen, 2);
        return Math.sqrt(suma);
    }
}
