package com.apkgym.domain;

import java.time.DayOfWeek;
import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.Objects;
import java.util.OptionalInt;
import java.util.Set;

/**
 * Una rutina que arma la persona, con los días de la semana en que la hace.
 *
 * @param id      0 mientras no se haya guardado
 * @param minutos cuánto demora; vacío si no lo dijo
 */
public record Rutina(long id, String nombre, Set<DayOfWeek> dias, List<Ejercicio> ejercicios, OptionalInt minutos) {
    public static final int LARGO_NOMBRE = 30;

    public Rutina {
        nombre = nombre == null ? "" : nombre.trim();
        dias = Collections.unmodifiableSet(dias.isEmpty() ? EnumSet.noneOf(DayOfWeek.class) : EnumSet.copyOf(dias));
        ejercicios = List.copyOf(ejercicios);
        Objects.requireNonNull(minutos);
        if (minutos.isPresent() && !Sesion.minutosValidos(minutos.getAsInt())) throw new IllegalArgumentException("Minutos fuera de rango");
    }

    /** Sin decir cuánto demora. */
    public Rutina(long id, String nombre, Set<DayOfWeek> dias, List<Ejercicio> ejercicios) { this(id, nombre, dias, ejercicios, OptionalInt.empty()); }

    public static boolean nombreValido(String nombre) {
        return nombre != null && !nombre.isBlank() && nombre.trim().length() <= LARGO_NOMBRE;
    }

    public Rutina conId(long nuevo) { return new Rutina(nuevo, nombre, dias, ejercicios, minutos); }
}
