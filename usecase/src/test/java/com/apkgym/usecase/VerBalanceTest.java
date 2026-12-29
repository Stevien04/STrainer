package com.apkgym.usecase;

import static org.junit.Assert.*;

import com.apkgym.domain.Altura;
import com.apkgym.domain.CatalogoAlimentos;
import com.apkgym.domain.Comida;
import com.apkgym.domain.Consumo;
import com.apkgym.domain.Perfil;
import com.apkgym.domain.PerfilEntreno;
import com.apkgym.domain.PerfilNutricion;
import com.apkgym.domain.Periodo;
import com.apkgym.domain.RegistroPeso;
import com.apkgym.domain.Sesion;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.OptionalInt;
import org.junit.Test;

public class VerBalanceTest {
    private static final LocalDate JUEVES = LocalDate.of(2026, 12, 24);
    /** 80 kg, 1.80 m, 30 años, hombre: 1780 kcal en reposo y 2447,5 en un día normal. */
    private static final double NORMAL = 1780 * 1.375, PLATO = 2.82 * 174;
    private final Clock reloj = Clock.fixed(JUEVES.atTime(12, 0).toInstant(ZoneOffset.UTC), ZoneOffset.UTC);
    private final PesoEnMemoria peso = new PesoEnMemoria();
    private final EntrenamientoTest.EntrenoEnMemoria entreno = new EntrenamientoTest.EntrenoEnMemoria();
    private final NutricionCasosTest.NutricionEnMemoria comida = new NutricionCasosTest.NutricionEnMemoria();
    private final VerBalance balance = new VerBalance(peso, entreno, comida, reloj);

    private void datos() {
        peso.guardar(new Perfil(new Altura(1.80), 75), new RegistroPeso(JUEVES.minusDays(3), 80));
        comida.guardar(new PerfilNutricion(PerfilNutricion.Sexo.HOMBRE, 30, OptionalInt.empty()));
    }

    private void come(LocalDate dia, double platos) {
        comida.agregar(Consumo.de(dia, Comida.ALMUERZO, CatalogoAlimentos.conNombre("Arroz con pollo").orElseThrow(), platos));
    }

    @Test public void sinEdadNiSexoNoCalcula() {
        peso.guardar(new Perfil(new Altura(1.80), 75), new RegistroPeso(JUEVES, 80));
        assertTrue(balance.ver(Periodo.DIA).isEmpty());
    }

    @Test public void hoySumaComidaYEntrenamiento() {
        datos();
        come(JUEVES, 2);
        double sinEntrenar = balance.ver(Periodo.DIA).orElseThrow().hoy().kg();
        assertEquals((2 * PLATO - NORMAL) / 7700, sinEntrenar, 1e-6);
        entreno.guardar(new PerfilEntreno(PerfilEntreno.Disciplina.GYM, PerfilEntreno.Nivel.INTERMEDIO, 3, PerfilEntreno.Objetivo.FUERZA, 60));
        entreno.guardar(new Sesion(JUEVES, "Tirón", 60));
        var hoy = balance.ver(Periodo.DIA).orElseThrow().hoy();
        assertEquals((5 - 1.375) * 80, hoy.entreno(), 1e-6);
        assertTrue("entrenar baja más", hoy.kg() < sinEntrenar);
    }

    @Test public void losDiasSinAnotarNoCuentan() {
        datos();
        come(JUEVES.minusDays(3), 4);
        come(JUEVES.minusDays(2), 4);
        come(JUEVES.minusDays(1), 0.5);      // 245 kcal: faltan comidas por anotar
        come(JUEVES, 1);                     // hoy no ha terminado
        ResumenBalance r = balance.ver(Periodo.SEMANA).orElseThrow();
        double unDia = (4 * PLATO - NORMAL) / 7700;
        assertEquals(2, r.dias().size());
        assertEquals(2 * unDia, r.periodo().kg(), 1e-6);
        assertEquals(2, r.periodo().contados());
        assertEquals(3, r.periodo().pasados());
        assertEquals(80 + 2 * unDia, r.pesoHoy().orElseThrow().kg(), 1e-6);
        assertEquals(r.periodo(), r.porPunto().get(JUEVES.minusDays(3)));
    }

    @Test public void soloEntrenarSinAnotarComidaNoCuenta() {
        datos();
        entreno.guardar(new Sesion(JUEVES.minusDays(1), "Tirón", 60));
        peso.guardar(new RegistroPeso(JUEVES, 79.5));
        ResumenBalance r = balance.ver(Periodo.DIA).orElseThrow();
        assertTrue(r.porPunto().isEmpty());
        assertTrue("ya se pesó hoy", r.pesoHoy().isEmpty());
        assertTrue(balance.ver(Periodo.SEMANA).orElseThrow().dias().isEmpty());

        come(JUEVES.minusDays(1), 4);        // con su comida, ese día cuenta con lo entrenado
        var e = balance.ver(Periodo.DIA).orElseThrow().porPunto().get(JUEVES);
        assertEquals((4 * PLATO - NORMAL - (5 - 1.375) * 80) / 7700, e.kg(), 1e-6);
        assertEquals(1, e.contados());
        assertTrue(e.faltanDias());
    }
}
