package com.apkgym.usecase;

import static com.apkgym.domain.Aviso.Motivo.*;
import static org.junit.Assert.*;

import com.apkgym.domain.Altura;
import com.apkgym.domain.Aviso;
import com.apkgym.domain.CatalogoAlimentos;
import com.apkgym.domain.Comida;
import com.apkgym.domain.Consumo;
import com.apkgym.domain.Ejercicio;
import com.apkgym.domain.MetaRitmo;
import com.apkgym.domain.Perfil;
import com.apkgym.domain.PerfilEntreno;
import com.apkgym.domain.RegistroPeso;
import com.apkgym.domain.Rutina;
import com.apkgym.domain.Sesion;
import java.time.Clock;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.OptionalDouble;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.Test;

public class AvisosTest {
    private static final LocalDate LUNES = LocalDate.of(2026, 12, 28);
    private final PesoEnMemoria peso = new PesoEnMemoria();
    private final EntrenamientoTest.EntrenoEnMemoria entreno = new EntrenamientoTest.EntrenoEnMemoria();
    private final NutricionCasosTest.NutricionEnMemoria comida = new NutricionCasosTest.NutricionEnMemoria();
    private final Avisos avisos = new Avisos(peso, entreno, comida, Clock.fixed(LUNES.atTime(20, 0).toInstant(ZoneOffset.UTC), ZoneOffset.UTC));

    private List<Aviso.Motivo> motivos(Aviso.Tipo... tipos) {
        return avisos.deHoy(EnumSet.copyOf(List.of(tipos)), Aviso.Momento.NOCHE).stream().map(Aviso::motivo).collect(Collectors.toList());
    }

    private void rutina(String nombre, DayOfWeek dia) {
        entreno.guardar(new PerfilEntreno(PerfilEntreno.Disciplina.GYM, PerfilEntreno.Nivel.INTERMEDIO, 3, PerfilEntreno.Objetivo.FUERZA, 60));
        entreno.guardar(new Rutina(0, nombre, Set.of(dia), List.of(new Ejercicio("Dominadas", 4, 8, Ejercicio.Medida.REPETICIONES, OptionalDouble.empty()))));
    }

    private void come(LocalDate dia) {
        comida.agregar(Consumo.de(dia, Comida.ALMUERZO, CatalogoAlimentos.conNombre("Arroz con pollo").orElseThrow(), 1));
    }

    @Test public void entrenamientoSinMarcarYElDeManana() {
        assertEquals("sin rutinas no hay nada que recordar", List.of(), motivos(Aviso.Tipo.ENTRENAMIENTO));
        rutina("Tirón", DayOfWeek.MONDAY);
        assertEquals(List.of(new Aviso(ENTRENO_SIN_MARCAR, "Tirón")), avisos.deHoy(Set.of(Aviso.Tipo.ENTRENAMIENTO), Aviso.Momento.NOCHE));
        entreno.guardar(new Sesion(LUNES, "Tirón", 60));
        assertEquals("ya lo marcó", List.of(), motivos(Aviso.Tipo.ENTRENAMIENTO));
        rutina("Pierna", DayOfWeek.TUESDAY);
        assertEquals("un día antes", List.of(new Aviso(ENTRENO_MANANA, "Pierna")), avisos.deHoy(Set.of(Aviso.Tipo.ENTRENAMIENTO), Aviso.Momento.NOCHE));
    }

    @Test public void comidaDeHoyODeAyer() {
        assertEquals(List.of(COMIDA_HOY), motivos(Aviso.Tipo.COMIDA));
        come(LUNES);
        assertEquals("a quien empieza hoy no se le reclama ayer", List.of(), motivos(Aviso.Tipo.COMIDA));
        come(LUNES.minusDays(3));
        assertEquals(List.of(COMIDA_AYER), motivos(Aviso.Tipo.COMIDA));
        come(LUNES.minusDays(1));
        assertEquals(List.of(), motivos(Aviso.Tipo.COMIDA));
    }

    private void pesado(LocalDate dia) { peso.guardar(new Perfil(new Altura(1.80), 75), new RegistroPeso(dia, 80)); }

    @Test public void pesajeUnDiaAntesCadaSemana() {
        assertEquals(List.of(), motivos(Aviso.Tipo.PESAJE));
        pesado(LUNES.minusDays(13));
        assertEquals("también si se saltó el anterior", List.of(PESAJE_MANANA), motivos(Aviso.Tipo.PESAJE));
        pesado(LUNES.minusDays(6));
        assertEquals(List.of(PESAJE_MANANA), motivos(Aviso.Tipo.PESAJE));
        pesado(LUNES);
        assertEquals(List.of(), motivos(Aviso.Tipo.PESAJE));
        assertEquals(Optional.of(LUNES.plusDays(7)), avisos.estado().proximoPesaje());
    }

    @Test public void pesajeCadaMesSiLaMetaEsMensual() {
        peso.guardar(new MetaRitmo(2, MetaRitmo.Cada.MES));
        pesado(LUNES.minusDays(6));
        assertEquals(List.of(), motivos(Aviso.Tipo.PESAJE));
        assertEquals(Optional.of(LocalDate.of(2027, 1, 22)), avisos.estado().proximoPesaje());
        peso.registros().forEach(r -> peso.borrar(r.fecha()));
        pesado(LocalDate.of(2026, 11, 29));
        assertEquals(List.of(PESAJE_MANANA), motivos(Aviso.Tipo.PESAJE));
    }

    @Test public void enLaMananaRecuerdaHoyYReclamaAyer() {
        Set<Aviso.Tipo> todos = EnumSet.allOf(Aviso.Tipo.class);
        rutina("Tirón", DayOfWeek.MONDAY);
        come(LUNES.minusDays(1));
        assertEquals("la comida de hoy recién empieza", List.of(new Aviso(ENTRENO_HOY, "Tirón")), avisos.deHoy(todos, Aviso.Momento.MANANA));
        comida.borrarConsumo(comida.consumos(LUNES.minusDays(1)).get(0).id());
        come(LUNES.minusDays(2));
        assertEquals(List.of(new Aviso(ENTRENO_HOY, "Tirón"), new Aviso(COMIDA_AYER)), avisos.deHoy(todos, Aviso.Momento.MANANA));
        assertEquals(List.of(new Aviso(ENTRENO_SIN_MARCAR, "Tirón"), new Aviso(COMIDA_HOY)), avisos.deHoy(todos, Aviso.Momento.TARDE));
    }

    @Test public void soloLosTiposActivos() {
        rutina("Tirón", DayOfWeek.MONDAY);
        pesado(LUNES.minusDays(6));
        assertEquals(List.of(), avisos.deHoy(Set.of(), Aviso.Momento.NOCHE));
        assertEquals(List.of(ENTRENO_SIN_MARCAR, COMIDA_HOY, PESAJE_MANANA), motivos(Aviso.Tipo.values()));
    }
}
