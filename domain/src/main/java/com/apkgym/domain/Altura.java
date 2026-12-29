package com.apkgym.domain;

/** Altura de una persona adulta, en metros. */
public record Altura(double metros) {
    public Altura {
        if (!esValida(metros)) throw new IllegalArgumentException("Altura fuera de rango: " + metros);
    }

    public static boolean esValida(double metros) {
        return metros >= 1.2 && metros <= 2.3;
    }

    /** Peso que corresponde a un IMC dado con esta altura. */
    public double pesoParaImc(double imc) {
        return imc * metros * metros;
    }

    public RangoPeso rangoIndicado() {
        return new RangoPeso(pesoParaImc(18.5), pesoParaImc(22), pesoParaImc(24.9));
    }
}
