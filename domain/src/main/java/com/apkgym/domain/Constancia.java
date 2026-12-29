package com.apkgym.domain;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/** Cuánto se cumple el plan de entrenamiento. */
public final class Constancia {
    private Constancia() { }

    private static Set<DayOfWeek> diasConRutina(List<Rutina> rutinas) {
        Set<DayOfWeek> dias = EnumSet.noneOf(DayOfWeek.class);
        for (Rutina r : rutinas) dias.addAll(r.dias());
        return dias;
    }

    /** Días entre {@code desde} y {@code hasta}, ambos incluidos, que tienen una rutina asignada. */
    public static int planificados(LocalDate desde, LocalDate hasta, List<Rutina> rutinas) {
        Set<DayOfWeek> dias = diasConRutina(rutinas);
        int n = 0;
        for (LocalDate d = desde; !d.isAfter(hasta); d = d.plusDays(1)) if (dias.contains(d.getDayOfWeek())) n++;
        return n;
    }

    /**
     * Sesiones seguidas hasta hoy. Los días de descanso no la cortan, un día con rutina sin hacer sí;
     * hoy todavía no la corta porque el día no ha terminado.
     */
    public static int racha(LocalDate hoy, List<Rutina> rutinas, Set<LocalDate> hechos) {
        Set<DayOfWeek> dias = diasConRutina(rutinas);
        int racha = 0;
        for (int i = 0; i < 366; i++) {
            LocalDate d = hoy.minusDays(i);
            if (hechos.contains(d)) racha++;
            else if (dias.contains(d.getDayOfWeek()) && !d.equals(hoy)) break;
            else if (dias.isEmpty() && !d.equals(hoy)) break;
        }
        return racha;
    }
}
