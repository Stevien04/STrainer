package com.apkgym.domain;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/** Qué rutina toca un día dado. */
public final class Semana {
    private Semana() { }

    public record Siguiente(Rutina rutina, LocalDate fecha) { }

    public static Optional<Rutina> de(LocalDate dia, List<Rutina> rutinas) {
        DayOfWeek d = dia.getDayOfWeek();
        return rutinas.stream().filter(r -> r.dias().contains(d)).findFirst();
    }

    /** La primera rutina después de hoy, dentro de la próxima semana. */
    public static Optional<Siguiente> siguiente(LocalDate hoy, List<Rutina> rutinas) {
        for (int i = 1; i <= 7; i++) {
            LocalDate dia = hoy.plusDays(i);
            Optional<Rutina> r = de(dia, rutinas);
            if (r.isPresent()) return Optional.of(new Siguiente(r.get(), dia));
        }
        return Optional.empty();
    }
}
