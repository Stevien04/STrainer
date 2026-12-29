package com.apkgym.usecase;

import static java.time.DayOfWeek.*;
import static org.junit.Assert.*;

import com.apkgym.domain.Altura;
import com.apkgym.domain.CatalogoAlimentos;
import com.apkgym.domain.Comida;
import com.apkgym.domain.Consumo;
import com.apkgym.domain.Ejercicio;
import com.apkgym.domain.Perfil;
import com.apkgym.domain.PerfilEntreno;
import com.apkgym.domain.PerfilNutricion;
import com.apkgym.domain.Rango;
import com.apkgym.domain.RegistroPeso;
import com.apkgym.domain.Rutina;
import com.apkgym.domain.Sesion;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.OptionalDouble;
import java.util.OptionalInt;
import java.util.Set;
import org.junit.Test;

public class VerProgresoTest {
    private static final LocalDate LUNES = LocalDate.of(2026, 12, 21);
    private final Clock reloj = Clock.fixed(LUNES.atTime(12, 0).toInstant(ZoneOffset.UTC), ZoneOffset.UTC);
    private final PesoEnMemoria peso = new PesoEnMemoria();
    private final EntrenamientoTest.EntrenoEnMemoria entreno = new EntrenamientoTest.EntrenoEnMemoria();
    private final NutricionCasosTest.NutricionEnMemoria comida = new NutricionCasosTest.NutricionEnMemoria();
    private final VerProgreso progreso = new VerProgreso(peso, entreno, comida, new Nutricion(comida, peso, entreno, reloj), reloj);

    @Test public void semanaConTodo() {
        peso.guardar(new Perfil(new Altura(1.75), 75), new RegistroPeso(LUNES.minusDays(10), 82));
        peso.guardar(new RegistroPeso(LUNES.minusDays(6), 81));
        peso.guardar(new RegistroPeso(LUNES, 80.2));
        entreno.guardar(new PerfilEntreno(PerfilEntreno.Disciplina.GYM, PerfilEntreno.Nivel.INTERMEDIO, 2, PerfilEntreno.Objetivo.FUERZA, 60));
        entreno.guardar(new Rutina(0, "Tirón", Set.of(MONDAY, THURSDAY),
                List.of(new Ejercicio("Dominadas", 4, 8, Ejercicio.Medida.REPETICIONES, OptionalDouble.empty()))));
        entreno.guardar(new Sesion(LUNES.minusDays(7), "Tirón", 60));
        entreno.guardar(new Sesion(LUNES.minusDays(4), "Tirón", 60));
        entreno.guardar(new Sesion(LUNES, "Tirón", 60));
        comida.guardar(new PerfilNutricion(PerfilNutricion.Sexo.HOMBRE, 30, OptionalInt.of(2000)));
        var arroz = CatalogoAlimentos.conNombre("Arroz con pollo").orElseThrow();
        comida.agregar(Consumo.de(LUNES.minusDays(1), Comida.ALMUERZO, arroz, 4));       // 1963 kcal: en meta
        comida.agregar(Consumo.de(LUNES.minusDays(2), Comida.ALMUERZO, arroz, 2));       // 981: fuera
        comida.guardarVasos(LUNES.minusDays(1), 13);              // meta: 80,2·35/250 → 12, +1 por entrenar
        comida.guardarVasos(LUNES, 3);

        ResumenProgreso r = progreso.ver(Rango.SEMANA);
        assertEquals(LUNES.minusDays(6), r.desde());
        assertEquals(2, r.peso().registros().size());
        assertEquals(-0.8, r.peso().cambioKg().getAsDouble(), 1e-9);

        assertEquals(List.of(LUNES.minusDays(4), LUNES), r.entreno().hechos());
        assertEquals(2, r.entreno().planificados());
        assertEquals(3, r.entreno().racha());
        assertEquals(120, r.entreno().minutos());
        assertEquals(2, r.entreno().porSemana().size());                // semana del 14 y semana del 21
        assertEquals(2, r.entreno().porSemana().get(0).valor(), 0);   // lunes 14 y jueves 17
        assertEquals(2, r.entreno().metaSemanal());

        assertEquals(2, r.comida().diasAnotados());
        assertEquals(1, r.comida().diasEnMeta());
        assertEquals(3 * 282 * 1.74, r.comida().promedioKcal(), 0.01);
        assertEquals(7, r.comida().kcal().size());
        assertEquals(4 * 282 * 1.74, r.comida().kcal().get(5).valor(), 0.01);
        assertEquals(2000, r.comida().metaKcal().getAsInt());

        assertEquals(1, r.agua().diasCumplidos());
        assertEquals(13, r.agua().metaVasos());
        assertEquals(16 / 7.0, r.agua().promedioVasos(), 1e-9);
    }

    @Test public void tresMesesAgrupaPorSemanaYSinDatosNoFalla() {
        ResumenProgreso r = progreso.ver(Rango.TRIMESTRE);
        assertEquals(13, r.comida().kcal().size());
        assertTrue(r.peso().cambioKg().isEmpty());
        assertFalse(r.entreno().hayPerfil());
        assertEquals(0, r.entreno().racha());
        assertTrue(r.comida().metaKcal().isEmpty());
        assertEquals(0, r.agua().promedioVasos(), 0);
    }

    @Test public void elReporteTraeSoloLasPartesPedidas() {
        entreno.guardar(new PerfilEntreno(PerfilEntreno.Disciplina.GYM, PerfilEntreno.Nivel.INTERMEDIO, 2, PerfilEntreno.Objetivo.FUERZA, 60));
        entreno.guardar(new Rutina(0, "Tirón", Set.of(MONDAY), List.of(new Ejercicio("Dominadas", 4, 8, Ejercicio.Medida.REPETICIONES, OptionalDouble.empty()))));
        entreno.guardar(new Sesion(LUNES, "Tirón", 90));
        entreno.guardar(new Sesion(LUNES.minusDays(20), "Tirón", 60));
        var arroz = CatalogoAlimentos.conNombre("Arroz con pollo").orElseThrow();
        comida.agregar(Consumo.de(LUNES, Comida.CENA, arroz, 1));
        comida.agregar(Consumo.de(LUNES, Comida.DESAYUNO, arroz, 2));
        comida.agregar(Consumo.de(LUNES.minusDays(1), Comida.ALMUERZO, arroz, 1));
        comida.agregar(Consumo.de(LUNES.minusDays(20), Comida.ALMUERZO, arroz, 1));
        UsuarioRepository nadie = new UsuarioRepository() {
            @Override public java.util.Optional<com.apkgym.domain.Usuario> usuario() { return java.util.Optional.empty(); }
            @Override public void guardar(com.apkgym.domain.Usuario u) { }
        };
        VerReporte reporte = new VerReporte(peso, entreno, comida, new Nutricion(comida, peso, entreno, reloj), progreso, new DatosUsuario(nadie, peso, comida));

        DatosReporte todo = reporte.ver(Rango.SEMANA, java.util.EnumSet.allOf(DatosReporte.Parte.class));
        assertEquals(List.of(Comida.ALMUERZO, Comida.DESAYUNO, Comida.CENA), todo.consumos().stream().map(Consumo::comida).toList());
        assertEquals(List.of(new Sesion(LUNES, "Tirón", 90)), todo.sesiones());
        assertEquals(1, todo.rutinas().size());
        assertTrue(todo.ultimoPeso().isEmpty());

        DatosReporte soloComida = reporte.ver(Rango.MES, Set.of(DatosReporte.Parte.COMIDA));
        assertEquals(4, soloComida.consumos().size());
        assertTrue(soloComida.rutinas().isEmpty() && soloComida.sesiones().isEmpty());
        assertTrue(reporte.ver(Rango.MES, Set.of(DatosReporte.Parte.PROGRESO)).consumos().isEmpty());
    }
}
