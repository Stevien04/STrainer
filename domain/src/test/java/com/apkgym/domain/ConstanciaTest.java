package com.apkgym.domain;

import static java.time.DayOfWeek.*;
import static org.junit.Assert.*;

import java.time.LocalDate;
import java.util.List;
import java.util.OptionalDouble;
import java.util.Set;
import org.junit.Test;

public class ConstanciaTest {
    // 2026-12-21 es lunes
    private static final LocalDate LUNES = LocalDate.of(2026, 12, 21);
    private static final List<Rutina> LUNES_Y_JUEVES = List.of(new Rutina(1, "Tirón", Set.of(MONDAY, THURSDAY),
            List.of(new Ejercicio("Dominadas", 4, 8, Ejercicio.Medida.REPETICIONES, OptionalDouble.empty()))));

    @Test public void planificadosEnUnaSemana() {
        assertEquals(2, Constancia.planificados(LUNES.minusDays(6), LUNES, LUNES_Y_JUEVES));
        assertEquals(9, Constancia.planificados(LUNES.minusDays(29), LUNES, LUNES_Y_JUEVES));
    }

    @Test public void rachaSaltaDescansosYHoyPendiente() {
        // jueves 17 y lunes 14 hechos; hoy lunes 21 aún no
        assertEquals(2, Constancia.racha(LUNES, LUNES_Y_JUEVES, Set.of(LUNES.minusDays(4), LUNES.minusDays(7))));
        // con hoy hecho, 3; un sábado extra también suma
        assertEquals(4, Constancia.racha(LUNES, LUNES_Y_JUEVES, Set.of(LUNES, LUNES.minusDays(2), LUNES.minusDays(4), LUNES.minusDays(7))));
        // faltó el jueves 17: se corta
        assertEquals(0, Constancia.racha(LUNES, LUNES_Y_JUEVES, Set.of(LUNES.minusDays(7))));
        assertEquals(0, Constancia.racha(LUNES, List.of(), Set.of()));
    }

    @Test public void rango() {
        assertEquals(LocalDate.of(2026, 12, 15), Rango.SEMANA.desde(LUNES));
        assertEquals(90, Rango.TRIMESTRE.dias);
    }
}
