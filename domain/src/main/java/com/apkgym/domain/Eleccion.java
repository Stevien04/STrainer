package com.apkgym.domain;

import java.io.Serializable;

/**
 * Cómo se midió un alimento: qué forma, modo y tamaño (índices de {@link Alimento}) y cuántas veces,
 * o los gramos exactos si se pesó en balanza.
 *
 * @param gramos 0 si no se usó balanza
 * @param crudo  los gramos de la balanza se pesaron antes de cocinar
 */
public record Eleccion(int forma, int modo, int tamano, double cantidad, double gramos, boolean crudo) implements Serializable {
    public static final double GRAMOS_MINIMO = 1, GRAMOS_MAXIMO = 3000;

    public Eleccion {
        if (forma < 0 || modo < 0 || tamano < 0) throw new IllegalArgumentException("Opción negativa");
        if (!Consumo.porcionesValidas(cantidad)) throw new IllegalArgumentException("Cantidad fuera de rango: " + cantidad);
        if (gramos != 0 && !gramosValidos(gramos)) throw new IllegalArgumentException("Gramos fuera de rango: " + gramos);
    }

    public static boolean gramosValidos(double gramos) { return gramos >= GRAMOS_MINIMO && gramos <= GRAMOS_MAXIMO; }

    public boolean conBalanza() { return gramos > 0; }

    public Eleccion conForma(int f) { return new Eleccion(f, modo, tamano, cantidad, gramos, crudo); }

    public Eleccion conModo(int m) { return new Eleccion(forma, m, tamano, cantidad, gramos, crudo); }

    public Eleccion conTamano(int t) { return new Eleccion(forma, modo, t, cantidad, gramos, crudo); }

    public Eleccion conCantidad(double c) { return new Eleccion(forma, modo, tamano, c, gramos, crudo); }

    public Eleccion pesado(double g, boolean enCrudo) { return new Eleccion(forma, modo, tamano, 1, g, enCrudo); }

    public Eleccion sinBalanza() { return new Eleccion(forma, modo, tamano, cantidad, 0, false); }
}
