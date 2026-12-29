package com.apkgym.domain;

import static java.time.DayOfWeek.*;
import static org.junit.Assert.*;

import java.time.LocalDate;
import java.util.List;
import java.util.OptionalDouble;
import java.util.Set;
import org.junit.Test;

public class EntrenoTest {
    private static final LocalDate LUNES = LocalDate.of(2026, 12, 21);
    private static final Ejercicio FLEXIONES = new Ejercicio(" Flexiones ", 4, 12, Ejercicio.Medida.REPETICIONES, OptionalDouble.empty());

    @Test public void validaEjercicios() {
        assertEquals("Flexiones", FLEXIONES.nombre());
        assertTrue(Ejercicio.kgValido(OptionalDouble.of(20)));
        assertFalse(Ejercicio.kgValido(OptionalDouble.of(0)));
        assertFalse(Ejercicio.nombreValido("   "));
        assertFalse(Ejercicio.seriesValidas(0));
        assertFalse(Ejercicio.cantidadValida(20_000));
        assertThrows(IllegalArgumentException.class, () -> new Ejercicio("Sentadilla", 50, 10, Ejercicio.Medida.REPETICIONES, OptionalDouble.empty()));
    }

    @Test public void validaElPerfil() {
        assertThrows(IllegalArgumentException.class, () -> new PerfilEntreno(PerfilEntreno.Disciplina.GYM,
                PerfilEntreno.Nivel.INTERMEDIO, 7, PerfilEntreno.Objetivo.FUERZA, 60));
    }

    @Test public void rutinaDeHoyYSiguiente() {
        Rutina empuje = new Rutina(1, "Empuje", Set.of(MONDAY, THURSDAY), List.of(FLEXIONES));
        Rutina piernas = new Rutina(2, "Piernas", Set.of(WEDNESDAY), List.of(FLEXIONES));
        List<Rutina> todas = List.of(empuje, piernas);
        assertEquals("Empuje", Semana.de(LUNES, todas).orElseThrow().nombre());
        assertTrue(Semana.de(LUNES.plusDays(1), todas).isEmpty());
        assertEquals(new Semana.Siguiente(piernas, LUNES.plusDays(2)), Semana.siguiente(LUNES, todas).orElseThrow());
        Rutina soloLunes = new Rutina(4, "Lunes", Set.of(MONDAY), List.of(FLEXIONES));
        assertEquals("la del lunes siguiente", LUNES.plusDays(7), Semana.siguiente(LUNES, List.of(soloLunes)).orElseThrow().fecha());
        assertTrue(Semana.siguiente(LUNES, List.of(new Rutina(3, "Libre", Set.of(), List.of()))).isEmpty());
    }

    @Test public void lasZonasAgrupanPorParteDelCuerpo() {
        List<Ejercicio> lista = new java.util.ArrayList<>();
        for (String n : List.of("Sentadilla", "Mi invento", "Press banca", "Dominadas", "Prensa de piernas"))
            lista.add(new Ejercicio(n, 3, 10, Ejercicio.Medida.REPETICIONES, java.util.OptionalDouble.empty()));
        assertEquals(List.of(new Zona(java.util.Optional.of(Catalogo.Grupo.PECHO), List.of(2)),
                new Zona(java.util.Optional.of(Catalogo.Grupo.ESPALDA), List.of(3)),
                new Zona(java.util.Optional.of(Catalogo.Grupo.PIERNAS), List.of(0, 4)),
                new Zona(java.util.Optional.empty(), List.of(1))), Zona.de(lista));
        assertTrue(Zona.de(List.of()).isEmpty());
    }

    @Test(expected = IllegalArgumentException.class) public void unaRutinaNoDemoraOnceHoras() {
        new Rutina(0, "Larga", Set.of(), List.of(FLEXIONES), java.util.OptionalInt.of(660));
    }
}
