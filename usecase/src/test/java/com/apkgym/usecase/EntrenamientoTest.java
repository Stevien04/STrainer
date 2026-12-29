package com.apkgym.usecase;

import static java.time.DayOfWeek.*;
import static org.junit.Assert.*;

import com.apkgym.domain.Ejercicio;
import com.apkgym.domain.PerfilEntreno;
import com.apkgym.domain.Rutina;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.OptionalDouble;
import java.util.Set;
import org.junit.Test;

public class EntrenamientoTest {
    private static final LocalDate LUNES = LocalDate.of(2026, 12, 21);
    private static final Ejercicio DOMINADAS = new Ejercicio("Dominadas", 4, 8, Ejercicio.Medida.REPETICIONES, OptionalDouble.empty());
    private static final PerfilEntreno PERFIL = new PerfilEntreno(PerfilEntreno.Disciplina.CALISTENIA,
            PerfilEntreno.Nivel.INTERMEDIO, 4, PerfilEntreno.Objetivo.GANAR_MUSCULO, 45);

    static final class EntrenoEnMemoria implements EntrenoRepository {
        PerfilEntreno perfil;
        final List<Rutina> rutinas = new ArrayList<>();
        long siguiente = 1;
        @Override public Optional<PerfilEntreno> perfil() { return Optional.ofNullable(perfil); }
        @Override public void guardar(PerfilEntreno p) { perfil = p; }
        @Override public List<Rutina> rutinas() { return List.copyOf(rutinas); }
        @Override public long guardar(Rutina r) {
            if (r.id() == 0) r = r.conId(siguiente++);
            long id = r.id();
            rutinas.removeIf(x -> x.id() == id);
            rutinas.add(r);
            return id;
        }
        @Override public void borrarRutina(long id) { rutinas.removeIf(x -> x.id() == id); }
        final java.util.TreeMap<LocalDate, com.apkgym.domain.Sesion> sesiones = new java.util.TreeMap<>();
        @Override public List<com.apkgym.domain.Sesion> sesiones(LocalDate desde, LocalDate hasta) {
            return List.copyOf(sesiones.subMap(desde, true, hasta, true).values());
        }
        @Override public void guardar(com.apkgym.domain.Sesion s) { sesiones.put(s.fecha(), s); }
        @Override public void borrarSesion(LocalDate f) { sesiones.remove(f); }
    }

    @Test public void marcarHechoSoloSiHoyTocaRutina() {
        assertFalse("sin perfil ni rutina", entreno.marcarHecho());
        repo.guardar(PERFIL);
        repo.guardar(new Rutina(0, "Tirón", Set.of(MONDAY), List.of(DOMINADAS)));
        assertTrue(entreno.marcarHecho());
        assertEquals(new com.apkgym.domain.Sesion(LUNES, "Tirón", 45), entreno.resumen().get().hechaHoy().get());
        entreno.desmarcarHecho();
        assertTrue(entreno.resumen().get().hechaHoy().isEmpty());
    }

    private final EntrenoEnMemoria repo = new EntrenoEnMemoria();
    private final Entrenamiento entreno = new Entrenamiento(repo,
            Clock.fixed(LUNES.atTime(12, 0).toInstant(ZoneOffset.UTC), ZoneOffset.UTC));

    @Test public void sinRespuestasNoHayResumen() {
        assertTrue(entreno.resumen().isEmpty());
        entreno.guardarPerfil(PERFIL);
        ResumenEntreno r = entreno.resumen().orElseThrow();
        assertEquals(PERFIL, r.perfil());
        assertTrue(r.rutinas().isEmpty());
        assertTrue(r.hoy().isEmpty());
    }

    @Test public void validaYGuardaRutinas() {
        entreno.guardarPerfil(PERFIL);
        assertEquals(Set.of(ErrorEntreno.NOMBRE_INVALIDO, ErrorEntreno.SIN_EJERCICIOS),
                entreno.guardarRutina(new Rutina(0, " ", Set.of(MONDAY), List.of())));
        assertTrue(entreno.guardarRutina(new Rutina(0, "Tirón", Set.of(MONDAY, THURSDAY), List.of(DOMINADAS))).isEmpty());
        assertEquals(Set.of(ErrorEntreno.DIA_OCUPADO), entreno.guardarRutina(new Rutina(0, "Piernas", Set.of(THURSDAY), List.of(DOMINADAS))));
        assertEquals(Set.of(THURSDAY), entreno.diasOcupados(new Rutina(0, "Piernas", Set.of(THURSDAY, FRIDAY), List.of())));
        assertTrue("editar la misma no choca consigo", entreno.guardarRutina(repo.rutinas.get(0)).isEmpty());

        ResumenEntreno r = entreno.resumen().orElseThrow();
        assertEquals("Tirón", r.hoy().orElseThrow().nombre());
        assertEquals(LUNES.plusDays(3), r.siguiente().orElseThrow().fecha());
        entreno.borrarRutina(r.rutinas().get(0).id());
        assertTrue(entreno.resumen().orElseThrow().rutinas().isEmpty());
    }

    @Test public void laSesionGuardaLoQueDemoro() {
        repo.guardar(PERFIL);
        repo.guardar(new Rutina(0, "Tirón", Set.of(MONDAY), List.of(DOMINADAS), java.util.OptionalInt.of(150)));
        assertEquals("lo de la rutina, no lo del perfil", 150, entreno.resumen().get().minutosHoy());
        assertTrue(entreno.marcarHecho());
        assertEquals(150, entreno.resumen().get().hechaHoy().get().minutos());
        assertTrue(entreno.marcarHecho(95));
        assertEquals(95, entreno.resumen().get().hechaHoy().get().minutos());
        assertFalse(entreno.marcarHecho(0));
        assertFalse(entreno.marcarHecho(601));
        assertEquals("lo que no vale no cambia nada", 95, entreno.resumen().get().hechaHoy().get().minutos());
    }
}
