package com.apkgym.domain;

import static com.apkgym.domain.CambioPeso.*;
import static org.junit.Assert.*;

import java.time.LocalDate;
import java.util.List;
import org.junit.Test;

public class CambioPesoTest {
    private static final LocalDate HOY = LocalDate.of(2026, 12, 21);

    private static RegistroPeso hace(int dias, double kg) { return new RegistroPeso(HOY.minusDays(dias), kg); }

    @Test public void comparaConElRegistroAnterior() {
        List<RegistroPeso> ayer = List.of(hace(1, 87.4));
        assertEquals(NORMAL, revisar(hace(0, 86.1), ayer));
        assertEquals(INUSUAL, revisar(hace(0, 83.4), ayer));
        assertEquals(IMPOSIBLE, revisar(hace(0, 57.4), ayer));
        assertEquals(IMPOSIBLE, revisar(hace(0, 117.4), ayer));
    }

    @Test public void masTiempoPermiteMasCambio() {
        assertEquals(NORMAL, revisar(hace(0, 80), List.of(hace(60, 95))));
        assertEquals(INUSUAL, revisar(hace(0, 60), List.of(hace(60, 95))));
    }

    @Test public void unDiaPasadoTambienSeComparaConElSiguiente() {
        assertEquals(IMPOSIBLE, revisar(hace(5, 60), List.of(hace(0, 87))));
        assertEquals(IMPOSIBLE, revisar(hace(5, 60), List.of(hace(300, 65), hace(0, 87))));
    }

    @Test public void corregirElMismoDiaMiraLosOtrosDias() {
        assertEquals(NORMAL, revisar(hace(0, 87), List.of(hace(1, 87.4), hace(0, 57))));
        assertEquals(INUSUAL, revisar(hace(0, 30), List.of(hace(0, 87))));
        assertEquals(NORMAL, revisar(hace(0, 87), List.of()));
    }
}
