package com.apkgym.domain;

import static org.junit.Assert.*;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.Test;

public class CatalogoTest {
    @Test public void cadaGrupoTieneEjerciciosYNingunoSeRepite() {
        Set<String> nombres = new HashSet<>();
        for (Catalogo.Base b : Catalogo.todos()) {
            assertTrue("repetido: " + b.nombre(), nombres.add(Catalogo.plano(b.nombre())));
            assertTrue("se puede guardar tal cual: " + b.nombre(), Ejercicio.nombreValido(b.nombre()));
            assertFalse(b.nombre(), b.principales().isEmpty());
            assertEquals("3 pasos: " + b.nombre(), 3, b.pasos().size());
            assertFalse(b.nombre(), b.consejo().isBlank());
            for (Musculo m : b.secundarios()) assertFalse("principal y secundario a la vez: " + b.nombre(), b.principales().contains(m));
        }
        for (Catalogo.Grupo g : Catalogo.Grupo.values()) {
            assertTrue(g.name(), Catalogo.de(g, PerfilEntreno.Disciplina.GYM).size() >= 5);
        }
    }

    @Test public void pechoEmpiezaPorPressBancaYEnCalisteniaPorFlexiones() {
        assertEquals("Press banca", Catalogo.de(Catalogo.Grupo.PECHO, PerfilEntreno.Disciplina.GYM).get(0).nombre());
        assertEquals("Flexiones", Catalogo.de(Catalogo.Grupo.PECHO, PerfilEntreno.Disciplina.CALISTENIA).get(0).nombre());
        assertEquals(Catalogo.Grupo.NATACION, Catalogo.grupoInicial(PerfilEntreno.Disciplina.NATACION));
    }

    @Test public void buscaSinTildes() {
        List<Catalogo.Base> r = Catalogo.buscar("PRESS INCLINADO");
        assertEquals(3, r.size());
        assertEquals("Elíptica", Catalogo.buscar("eliptica").get(0).nombre());
        assertTrue(Catalogo.buscar("  ").isEmpty());
        assertEquals(Ejercicio.Medida.METROS, Catalogo.buscar("crol").get(0).medida());
        assertEquals(Set.of(Musculo.PECTORAL), Catalogo.conNombre(" press BANCA").orElseThrow().principales());
        assertTrue(Catalogo.conNombre("Mi ejercicio").isEmpty());
    }
}
