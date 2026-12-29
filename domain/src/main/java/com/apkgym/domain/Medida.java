package com.apkgym.domain;

/**
 * Lo que sale de una {@link Eleccion}: el valor más probable y cuánto puede desviarse.
 *
 * @param descripcion lo elegido, para una unidad: «Mediano, frito (44 g)»
 * @param gramos      peso comido en total
 * @param margen      desviación relativa: 0,12 es ±12 %
 */
public record Medida(String descripcion, double gramos, Nutrientes nutrientes, double margen) {
    /** Desde aquí el rango es tan ancho que conviene afinar la elección. */
    public static final double MARGEN_AMPLIO = 0.25;

    public boolean amplia() { return margen >= MARGEN_AMPLIO - 1e-9; }
}
