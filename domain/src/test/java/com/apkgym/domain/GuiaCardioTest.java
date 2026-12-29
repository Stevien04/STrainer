package com.apkgym.domain;

import static org.junit.Assert.*;

import com.apkgym.domain.PerfilEntreno.Disciplina;
import com.apkgym.domain.PerfilEntreno.Nivel;
import com.apkgym.domain.PerfilEntreno.Objetivo;
import org.junit.Test;

public class GuiaCardioTest {
    private static PerfilEntreno perfil(Nivel n, Objetivo o, int minutos) {
        return new PerfilEntreno(Disciplina.HIBRIDO, n, 4, o, minutos);
    }

    @Test public void correrSegunElNivel() {
        GuiaCardio g = GuiaCardio.para("Correr al aire libre", perfil(Nivel.INTERMEDIO, Objetivo.GANAR_MUSCULO, 60)).orElseThrow();
        assertEquals(GuiaCardio.Tipo.CORRER, g.tipo());
        assertEquals(3000, g.metrosMin());
        assertEquals(5000, g.metrosMax());
        assertEquals(345, g.ritmoMin());
        assertEquals(405, g.ritmoMax());
        assertEquals("5 km a 6:45", 2025, g.segundos(5000, 405));
    }

    @Test public void laDistanciaCabeEnLaSesion() {
        GuiaCardio g = GuiaCardio.para("Cinta de correr", perfil(Nivel.AVANZADO, Objetivo.RESISTENCIA, 30)).orElseThrow();
        assertTrue("24 min útiles a 5:30 el km", g.metrosMax() <= 4500);
        assertTrue(g.metrosMin() <= g.metrosMax());
    }

    @Test public void nadarYEstilos() {
        PerfilEntreno p = perfil(Nivel.PRINCIPIANTE, Objetivo.BAJAR_GRASA, 45);
        GuiaCardio crol = GuiaCardio.para("Crol", p).orElseThrow();
        GuiaCardio mariposa = GuiaCardio.para("Mariposa", p).orElseThrow();
        assertEquals(GuiaCardio.Tipo.NADAR, crol.tipo());
        assertEquals(0, crol.metrosMin() % 50);
        assertTrue(mariposa.metrosMax() < crol.metrosMax());
        assertTrue(mariposa.ritmoMax() > crol.ritmoMax());
        assertTrue(GuiaCardio.para("Press banca", p).isEmpty());
    }
}
