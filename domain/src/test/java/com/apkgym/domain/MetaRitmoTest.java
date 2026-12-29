package com.apkgym.domain;

import static org.junit.Assert.*;

import com.apkgym.domain.MetaRitmo.Cada;
import java.time.LocalDate;
import org.junit.Test;

public class MetaRitmoTest {
    private static final LocalDate HOY = LocalDate.of(2026, 12, 21);

    @Test public void calculaLaLlegada() {
        assertEquals(HOY.plusWeeks(20), new MetaRitmo(0.5, Cada.SEMANA).llegada(10, HOY));
        assertEquals(HOY.plusYears(1), new MetaRitmo(1, Cada.MES).llegada(12, HOY).minusDays(1));
    }

    @Test public void aceptaMetasAmbiciosasYRechazaErrores() {
        assertTrue(MetaRitmo.esValida(1.5, Cada.SEMANA));
        assertTrue(MetaRitmo.esValida(6, Cada.MES));
        assertFalse(MetaRitmo.esValida(0, Cada.MES));
        assertFalse(MetaRitmo.esValida(20, Cada.SEMANA));
        assertFalse(MetaRitmo.esValida(Double.NaN, Cada.SEMANA));
    }

    @Test public void avisaSiSuperaLoRecomendado() { // 0.4 a 0.9 por semana
        RitmoSemanal r = RitmoSemanal.para(87, new Perfil(new Altura(1.75), 75)).orElseThrow();
        assertFalse(new MetaRitmo(0.9, Cada.SEMANA).masRapidaQue(r));
        assertTrue(new MetaRitmo(1.5, Cada.SEMANA).masRapidaQue(r));
        assertFalse(new MetaRitmo(3.6, Cada.MES).masRapidaQue(r));
        assertTrue(new MetaRitmo(6, Cada.MES).masRapidaQue(r));
    }
}
