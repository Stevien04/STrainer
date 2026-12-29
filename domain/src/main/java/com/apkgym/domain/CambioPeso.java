package com.apkgym.domain;

import java.time.temporal.ChronoUnit;
import java.util.List;

/** Qué tan creíble es un peso nuevo al lado de los registros más cercanos en el tiempo. */
public enum CambioPeso {
    NORMAL, INUSUAL, IMPOSIBLE;

    /** Entre comida, agua y sal el peso ya varía; el resto depende de los días que pasaron. */
    private static final double INUSUAL_BASE = 2.5, INUSUAL_POR_DIA = 0.3;
    private static final double IMPOSIBLE_BASE = 6, IMPOSIBLE_POR_DIA = 1;

    public static CambioPeso revisar(RegistroPeso nuevo, List<RegistroPeso> ordenados) {
        RegistroPeso antes = null, mismoDia = null, despues = null;
        for (RegistroPeso r : ordenados) {
            int orden = r.fecha().compareTo(nuevo.fecha());
            if (orden < 0) antes = r;
            else if (orden == 0) mismoDia = r;
            else if (despues == null) despues = r;
        }
        if (antes == null && despues == null) {
            // Corrige el único registro: puede que el malo fuera el anterior, así que nunca se bloquea.
            return mismoDia == null || comparar(nuevo, mismoDia) == NORMAL ? NORMAL : INUSUAL;
        }
        CambioPeso a = antes == null ? NORMAL : comparar(nuevo, antes);
        CambioPeso d = despues == null ? NORMAL : comparar(nuevo, despues);
        return a.compareTo(d) >= 0 ? a : d;
    }

    private static CambioPeso comparar(RegistroPeso a, RegistroPeso b) {
        double kg = Math.abs(a.kg() - b.kg());
        long dias = Math.abs(ChronoUnit.DAYS.between(a.fecha(), b.fecha()));
        if (kg > IMPOSIBLE_BASE + IMPOSIBLE_POR_DIA * dias) return IMPOSIBLE;
        return kg > INUSUAL_BASE + INUSUAL_POR_DIA * dias ? INUSUAL : NORMAL;
    }
}
