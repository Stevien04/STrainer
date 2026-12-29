package com.apkgym.domain;

/** Energía en kcal y macronutrientes en gramos. */
public record Nutrientes(double kcal, double proteina, double carbos, double grasa) {
    public static final Nutrientes CERO = new Nutrientes(0, 0, 0, 0);

    public Nutrientes {
        if (kcal < 0 || proteina < 0 || carbos < 0 || grasa < 0) throw new IllegalArgumentException("Nutrientes negativos");
    }

    public Nutrientes mas(Nutrientes otro) {
        return new Nutrientes(kcal + otro.kcal, proteina + otro.proteina, carbos + otro.carbos, grasa + otro.grasa);
    }

    public Nutrientes por(double factor) {
        return new Nutrientes(kcal * factor, proteina * factor, carbos * factor, grasa * factor);
    }
}
