package com.apkgym.domain;

import static org.junit.Assert.*;

import java.time.LocalDate;
import java.util.List;
import org.junit.Test;

public class ReglasPesoTest {
    private static final Altura ALTURA = new Altura(1.75);

    @Test public void imcYEstado() {
        assertEquals(new Imc(28.5, EstadoImc.SOBREPESO), Imc.de(87.3, ALTURA));
        assertEquals(EstadoImc.BAJO_PESO, EstadoImc.de(18.4));
        assertEquals(EstadoImc.SALUDABLE, EstadoImc.de(18.5));
        assertEquals(EstadoImc.SOBREPESO, EstadoImc.de(25));
        assertEquals(EstadoImc.OBESIDAD, EstadoImc.de(30));
    }

    @Test public void rangoIndicadoSegunAltura() {
        RangoPeso r = ALTURA.rangoIndicado();
        assertEquals(56.7, r.minimo(), 0.05);
        assertEquals(67.4, r.ideal(), 0.05);
        assertEquals(76.3, r.maximo(), 0.05);
    }

    @Test public void ritmoParaBajarConSobrepeso() {
        RitmoSemanal r = RitmoSemanal.para(87.3, new Perfil(ALTURA, 75)).orElseThrow();
        assertTrue(r.bajar());
        assertEquals(0.4, r.minimoKg(), 1e-9);
        assertEquals(0.9, r.maximoKg(), 1e-9);
        assertEquals(12.3, r.faltaKg(), 1e-9);
        assertEquals(14, r.semanasMinimo());
        assertEquals(31, r.semanasMaximo());
    }

    @Test public void ritmoMasSuaveConPesoSaludableYNuncaMasDeUnKilo() {
        RitmoSemanal suave = RitmoSemanal.para(74, new Perfil(ALTURA, 70)).orElseThrow();
        assertEquals(0.4, suave.maximoKg(), 1e-9);
        RitmoSemanal tope = RitmoSemanal.para(180, new Perfil(ALTURA, 90)).orElseThrow();
        assertEquals(1, tope.maximoKg(), 1e-9);
    }

    @Test public void ritmoParaSubirYMetaAlcanzada() {
        assertFalse(RitmoSemanal.para(60, new Perfil(ALTURA, 68)).orElseThrow().bajar());
        assertTrue(RitmoSemanal.para(75, new Perfil(ALTURA, 75)).isEmpty());
    }

    @Test public void semanasExactasNoSeRedondeanDeMas() {
        // 74.0 a 72.8: faltan 1.2 kg a 0.4 por semana
        assertEquals(3, RitmoSemanal.para(74, new Perfil(ALTURA, 72.8)).orElseThrow().semanasMinimo());
    }

    @Test public void metaDemasiadoBajaSoloAlBajar() {
        assertTrue(new Perfil(ALTURA, 50).metaDemasiadoBaja(87.3));
        assertFalse(new Perfil(ALTURA, 50).metaDemasiadoBaja(45));
        assertFalse(new Perfil(ALTURA, 57).metaDemasiadoBaja(87.3));
    }

    @Test public void metaDemasiadoAltaSoloAlSubir() { // 35 de IMC son 107.2 kg
        assertTrue(new Perfil(ALTURA, 150).metaDemasiadoAlta(87));
        assertFalse(new Perfil(ALTURA, 100).metaDemasiadoAlta(87));
        assertFalse(new Perfil(ALTURA, 120).metaDemasiadoAlta(140));
    }

    @Test public void avanceEntreCeroYUno() {
        Perfil p = new Perfil(ALTURA, 75);
        assertEquals(4.7 / 17, p.avance(92, 87.3), 1e-9);
        assertEquals(0, p.avance(92, 95), 0);
        assertEquals(1, p.avance(92, 70), 0);
        assertEquals(0.5, new Perfil(ALTURA, 70).avance(60, 65), 1e-9);
        assertEquals(1, p.avance(75, 75), 0);
    }

    @Test public void agrupaPorDiaSemanaYMes() {
        List<RegistroPeso> r = List.of(
                new RegistroPeso(LocalDate.of(2026, 11, 29), 90),  // domingo
                new RegistroPeso(LocalDate.of(2026, 11, 30), 89),  // lunes
                new RegistroPeso(LocalDate.of(2026, 12, 2), 87));
        assertEquals(3, PuntoProgreso.agrupar(r, Periodo.DIA).size());
        List<PuntoProgreso> semanas = PuntoProgreso.agrupar(r, Periodo.SEMANA);
        assertEquals(LocalDate.of(2026, 11, 30), semanas.get(1).inicio());
        assertEquals(88, semanas.get(1).kg(), 1e-9);
        assertEquals(-2, semanas.get(1).cambio().orElseThrow(), 1e-9);
        List<PuntoProgreso> meses = PuntoProgreso.agrupar(r, Periodo.MES);
        assertEquals(2, meses.size());
        assertTrue(meses.get(0).cambio().isEmpty());
    }

    @Test public void rechazaValoresImposibles() {
        assertFalse(Altura.esValida(Double.NaN));
        assertFalse(RegistroPeso.esValido(Double.NaN));
        assertThrows(IllegalArgumentException.class, () -> new Altura(175));
        assertThrows(IllegalArgumentException.class, () -> new RegistroPeso(LocalDate.EPOCH, 20));
    }
}
