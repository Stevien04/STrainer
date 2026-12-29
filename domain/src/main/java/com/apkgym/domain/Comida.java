package com.apkgym.domain;

/** Los momentos del día en que se anota lo que se come, en orden. Los snacks son opcionales. */
public enum Comida {
    DESAYUNO, SNACK_MANANA, ALMUERZO,
    /** El de la tarde. Conserva el nombre con que se guardaba cuando había uno solo. */
    SNACK,
    CENA;

    public boolean opcional() { return this == SNACK_MANANA || this == SNACK; }
}
