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

    /** El peso saludable más cercano al actual, con un decimal; si ya lo es, el mismo. */
    public double metaSugerida(double kg) {
        RangoPeso rango = rangoIndicado();
        if (kg < rango.minimo()) return Math.ceil(rango.minimo() * 10) / 10;
        if (kg > rango.maximo()) return Math.floor(rango.maximo() * 10) / 10;
        return kg;
    }

    public RangoPeso rangoIndicado() {
        return new RangoPeso(pesoParaImc(18.5), pesoParaImc(22), pesoParaImc(24.9));
    }
}
