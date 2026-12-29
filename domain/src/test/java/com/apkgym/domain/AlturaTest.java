package com.apkgym.domain;

import static org.junit.Assert.*;

import org.junit.Test;

public class AlturaTest {
    @Test public void sugiereLoMasCercanoDentroDeLoSaludable() {
        Altura a = new Altura(1.70); // de 53.5 a 72.0 kg
        assertEquals("ya está bien: se queda igual", 65, a.metaSugerida(65), 0);
        assertEquals(71.9, a.metaSugerida(90), 0.001);
        assertEquals(53.5, a.metaSugerida(48), 0.001);
        for (double kg : new double[]{45, 53.4, 65, 72, 90, 150}) {
            Perfil p = new Perfil(a, a.metaSugerida(kg));
            assertFalse(p.metaDemasiadoBaja(kg) || p.metaDemasiadoAlta(kg));
        }
    }
}
