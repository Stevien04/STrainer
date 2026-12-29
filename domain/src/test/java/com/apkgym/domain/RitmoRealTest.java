package com.apkgym.domain;

import static org.junit.Assert.*;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.junit.Test;

public class RitmoRealTest {
    private static final LocalDate HOY = LocalDate.of(2026, 12, 21);
    private static final Perfil BAJAR = new Perfil(new Altura(1.75), 75);

    /** Cinco registros semanales que terminan hoy en {@code actual}. */
    private static List<RegistroPeso> semanal(double actual, double porSemana) {
        List<RegistroPeso> r = new ArrayList<>();
        for (int i = 4; i >= 0; i--) r.add(new RegistroPeso(HOY.minusWeeks(i), actual - porSemana * i));
        return r;
    }

    private static RitmoReal real(double actual, double porSemana, Perfil perfil) { return real(actual, porSemana, perfil, 0.5); }

    private static RitmoReal real(double actual, double porSemana, Perfil perfil, double elegido) {
        return RitmoReal.de(semanal(actual, porSemana), RitmoSemanal.para(actual, perfil).orElseThrow(), meta(elegido), HOY).orElseThrow();
    }

    private static Optional<MetaRitmo> meta(double kg) { return Optional.of(new MetaRitmo(kg, MetaRitmo.Cada.SEMANA)); }

    @Test public void clasificaAlBajar() { // elegido: 0.5; recomendado: 0.4 a 0.9
        assertEquals(RitmoReal.Estado.CUMPLE, real(87, -0.5, BAJAR).estado());
        assertEquals(RitmoReal.Estado.CUMPLE, real(87, -0.9, BAJAR).estado());
        assertEquals(RitmoReal.Estado.LENTO, real(87, -0.2, BAJAR).estado());
        assertEquals(RitmoReal.Estado.RAPIDO, real(87, -1.5, BAJAR).estado());
        assertEquals(RitmoReal.Estado.ESTANCADO, real(87, 0.02, BAJAR).estado());
        assertEquals(RitmoReal.Estado.CONTRARIO, real(87, 0.5, BAJAR).estado());
    }

    @Test public void sinMetaNoJuzgaSalvoQueVayaDemasiadoRapido() {
        RitmoSemanal rec = RitmoSemanal.para(87, BAJAR).orElseThrow();
        assertEquals(RitmoReal.Estado.SIN_META, RitmoReal.de(semanal(87, -0.2), rec, Optional.empty(), HOY).orElseThrow().estado());
        assertEquals(RitmoReal.Estado.RAPIDO, RitmoReal.de(semanal(87, -1.5), rec, Optional.empty(), HOY).orElseThrow().estado());
    }

    @Test public void casiCumplirLaMetaCuentaYSeVeEnSuUnidad() {
        RitmoSemanal rec = RitmoSemanal.para(87, BAJAR).orElseThrow();
        RitmoReal r = RitmoReal.de(semanal(87, -0.44), rec, Optional.of(new MetaRitmo(2, MetaRitmo.Cada.MES)), HOY).orElseThrow();
        assertEquals(RitmoReal.Estado.CUMPLE, r.estado());
        assertEquals(-1.9, r.kg(MetaRitmo.Cada.MES), 0);
        assertEquals(-0.4, r.kg(MetaRitmo.Cada.SEMANA), 0);
    }

    @Test public void parteCumplidaDeLaMeta() {
        MetaRitmo meta = new MetaRitmo(1, MetaRitmo.Cada.SEMANA);
        assertEquals(0.5, real(87, -0.5, BAJAR).cumplido(meta, true), 1e-9);
        assertEquals(1, real(87, -1.5, BAJAR).cumplido(meta, true), 0);
        assertEquals(0, real(87, 0.5, BAJAR).cumplido(meta, true), 0);
    }

    @Test public void respetaUnaMetaAmbiciosa() {
        assertEquals(RitmoReal.Estado.CUMPLE, real(87, -1.5, BAJAR, 1.5).estado());
        assertEquals(RitmoReal.Estado.LENTO, real(87, -0.9, BAJAR, 1.5).estado());
    }

    @Test public void clasificaAlSubir() {
        Perfil subir = new Perfil(new Altura(1.75), 68);
        assertEquals(RitmoReal.Estado.CUMPLE, real(60, 0.2, subir, 0.2).estado());
        assertEquals(RitmoReal.Estado.CONTRARIO, real(60, -0.3, subir).estado());
    }

    @Test public void fechaDeLlegadaSoloSiSeAcercaSinPasarse() {
        assertEquals(Optional.of(HOY.plusWeeks(24)), real(87, -0.5, BAJAR).llegada());
        assertTrue(real(87, -1.5, BAJAR).llegada().isEmpty());
        assertTrue(real(87, 0.5, BAJAR).llegada().isEmpty());
        assertTrue("más de dos años", real(87, -0.1, BAJAR).llegada().isEmpty());
    }

    @Test public void unDiaRaroNoCambiaElSigno() {
        List<RegistroPeso> r = semanal(87, -0.5);
        r.set(4, new RegistroPeso(HOY, 88));
        assertTrue(RitmoReal.de(r, RitmoSemanal.para(88, BAJAR).orElseThrow(), Optional.empty(), HOY).orElseThrow().tendencia() < 0);
    }

    @Test public void pideDatosSuficientesYRecientes() {
        RitmoSemanal rec = RitmoSemanal.para(87, BAJAR).orElseThrow();
        List<RegistroPeso> r = semanal(87, -0.5);
        assertTrue(RitmoReal.de(r.subList(3, 5), rec, Optional.empty(), HOY).isEmpty());
        assertTrue(RitmoReal.de(r, rec, Optional.empty(), HOY.plusDays(60)).isEmpty());
        assertTrue("tres registros en pocos días", RitmoReal.de(List.of(new RegistroPeso(HOY.minusDays(5), 88),
                new RegistroPeso(HOY.minusDays(2), 87.5), new RegistroPeso(HOY, 87)), rec, Optional.empty(), HOY).isEmpty());
    }
}
