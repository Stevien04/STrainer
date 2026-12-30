package com.apkgym.domain;

import static org.junit.Assert.*;

import java.time.LocalDate;
import java.util.HashSet;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;
import org.junit.Test;

public class NutricionTest {
    private static final PerfilNutricion HOMBRE_30 = new PerfilNutricion(PerfilNutricion.Sexo.HOMBRE, 30, OptionalInt.empty());
    private static PerfilEntreno entreno(int dias, PerfilEntreno.Objetivo o) {
        return new PerfilEntreno(PerfilEntreno.Disciplina.GYM, PerfilEntreno.Nivel.INTERMEDIO, dias, o, 60);
    }

    @Test public void metaConMifflinStJeor() {
        // reposo = 10·80 + 6,25·175 − 5·30 + 5 = 1748,75; ×1,55 (4 días) = 2710,6; +10 % = 2981,7 → 2980
        MetaNutricion m = MetaNutricion.calcular(HOMBRE_30, 80, new Altura(1.75), 85,
                Optional.of(entreno(4, PerfilEntreno.Objetivo.GANAR_MUSCULO)));
        assertEquals(2980, m.kcal());
        assertEquals(144, m.proteina());          // 1,8 g por kg
        assertEquals(83, m.grasa());              // 25 % de 2980 / 9
        assertEquals((2980 - 144 * 4 - 83 * 9) / 4, m.carbos(), 1);
        assertEquals(13, m.vasos());              // 80·35 = 2800 ml → 12 vasos, +1 por entrenar
        assertFalse(m.propia());
    }

    @Test public void bajarGrasaNoBajaDelMinimo() {
        PerfilNutricion mujer = new PerfilNutricion(PerfilNutricion.Sexo.MUJER, 70, OptionalInt.empty());
        MetaNutricion m = MetaNutricion.calcular(mujer, 45, new Altura(1.50), 45, Optional.of(entreno(2, PerfilEntreno.Objetivo.BAJAR_GRASA)));
        assertEquals(1200, m.kcal());
        assertEquals(8, m.vasos());               // 45·35 = 1575 ml → 7 vasos, +1
    }

    @Test public void sinEntrenoUsaLaMetaDePesoYConObesidadLaProteinaVaPorPesoSano() {
        MetaNutricion m = MetaNutricion.calcular(HOMBRE_30, 120, new Altura(1.70), 90, Optional.empty());
        // 1,6 g por el peso de IMC 25 (72,25 kg) = 115,6
        assertEquals(116, m.proteina());
        double reposo = 10 * 120 + 6.25 * 170 - 150 + 5;
        assertEquals(Math.round(reposo * 1.375 * 0.85 / 10) * 10, m.kcal());
    }

    @Test public void kcalPropiasReemplazanElCalculo() {
        PerfilNutricion propio = new PerfilNutricion(PerfilNutricion.Sexo.HOMBRE, 30, OptionalInt.of(2200));
        MetaNutricion m = MetaNutricion.calcular(propio, 80, new Altura(1.75), 80, Optional.empty());
        assertEquals(2200, m.kcal());
        assertTrue(m.propia());
    }

    @Test public void validaciones() {
        assertThrows(IllegalArgumentException.class, () -> new PerfilNutricion(PerfilNutricion.Sexo.MUJER, 13, OptionalInt.empty()));
        assertThrows(IllegalArgumentException.class, () -> new PerfilNutricion(PerfilNutricion.Sexo.MUJER, 30, OptionalInt.of(900)));
        Alimento huevo = CatalogoAlimentos.conNombre("huevo").orElseThrow();
        assertThrows(IllegalArgumentException.class, () -> Consumo.de(LocalDate.of(2026, 1, 1), Comida.DESAYUNO, huevo, 0.1));
        Consumo dos = Consumo.de(LocalDate.of(2026, 1, 1), Comida.DESAYUNO, huevo, 2);
        assertEquals(88 * 1.43, dos.nutrientes().kcal(), 0.01);
        assertEquals(88 * 0.126, dos.nutrientes().proteina(), 0.01);
    }

    @Test public void preguntaLoQueCambiaElResultado() {
        Alimento pollo = CatalogoAlimentos.conNombre("Pollo asado").orElseThrow();
        Medida pierna = pollo.medir(pollo.inicial()), pecho = pollo.medir(pollo.inicial().conForma(1)), noSe = pollo.medir(pollo.inicial().conForma(2));
        assertEquals("1/4 de pierna, con piel, mediano (138 g)", pierna.descripcion());
        assertEquals(78 * 2.33 + 60 * 2.15, pierna.nutrientes().kcal(), 0.01);
        assertTrue(pecho.nutrientes().proteina() > pierna.nutrientes().proteina() + 9);
        assertTrue(pollo.medir(pollo.inicial().conModo(1)).nutrientes().kcal() < pierna.nutrientes().kcal() * 0.75);
        // Sin saber la parte: el punto medio, avisando que el rango es amplio y abarcando ambas.
        assertEquals((pierna.nutrientes().kcal() + pecho.nutrientes().kcal()) / 2, noSe.nutrientes().kcal(), 0.01);
        assertTrue(noSe.amplia());
        assertFalse(pierna.amplia());
        assertTrue(noSe.nutrientes().proteina() * (1 + noSe.margen()) > pecho.nutrientes().proteina());
        assertTrue(noSe.nutrientes().proteina() * (1 - noSe.margen()) < pierna.nutrientes().proteina());
        assertEquals("Pollo asado", CatalogoAlimentos.conNombre("Muslo de pollo sin piel").orElseThrow().nombre());
    }

    @Test public void platosPeruanosComoSePiden() {
        String[][] pedidos = {{"adobo de res", "Adobo"}, {"tallarin rojo", "Tallarines rojos"}, {"tallarin verde", "Tallarines verdes"}, {"arroz tapado", "Arroz tapado"},
                {"seco de res", "Seco de res"}, {"aji de gallina", "Ají de gallina"}, {"frijoles", "Frijoles"}, {"arroz chaufa", "Arroz chaufa"}, {"escabeche", "Escabeche"},
                {"bistec a la olla", "Bistec a la olla"}, {"oyoquito", "Olluquito"}, {"papa rebosada", "Papa rebozada"}, {"pollo sillado", "Pollo al sillao"},
                {"picante a la tacneña", "Picante a la tacneña"}, {"trucha", "Trucha"}, {"cebiche", "Ceviche"}, {"pollo al horno", "Pollo al horno"},
                {"pollo a la brasa", "Pollo a la brasa"}, {"arroz de pato", "Arroz con pato"}};
        for (String[] p : pedidos) assertEquals(p[0], p[1], CatalogoAlimentos.buscar(p[0]).stream().findFirst().map(Alimento::nombre).orElse("nada"));
        for (Alimento a : CatalogoAlimentos.de(CatalogoAlimentos.Categoria.PERUANOS)) {
            Nutrientes n = a.nutrientes();
            assertTrue(a.nombre() + " " + n.kcal(), n.kcal() > 200 && n.kcal() < 1000);
        }
        assertEquals("Con pollo, plato mediano (430 g)", CatalogoAlimentos.conNombre("Tallarines rojos").orElseThrow().porcion());
        Alimento seco = CatalogoAlimentos.conNombre("Seco de res").orElseThrow();
        double conArroz = seco.nutrientes().kcal(), solo = seco.medir(seco.inicial().conForma(2)).nutrientes().kcal();
        assertEquals("la diferencia es el arroz", 160 * 1.3, conArroz - solo, 0.01);
    }

    @Test public void caldosSinPapaNiFideos() {
        String[][] pedidos = {{"caldo de semola", "Caldo de sémola"}, {"sopa de semola", "Caldo de sémola"}, {"gelatina", "Gelatina"}, {"caldo de gallina", "Caldo de gallina"},
                {"dieta de pollo", "Caldo de pollo"}, {"caldo de pollo sin papa", "Caldo de pollo"}, {"patasca", "Caldo de mote"}, {"sopa de pollo", "Caldo de pollo"},
                {"chilcano", "Chilcano de pescado"}, {"wantan", "Sopa wantán"}, {"menestron", "Menestrón"}, {"zapallo", "Zapallo"}, {"pollo", "Pollo asado"}};
        for (String[] p : pedidos) assertEquals(p[0], p[1], CatalogoAlimentos.buscar(p[0]).stream().findFirst().map(Alimento::nombre).orElse("nada"));
        assertEquals(15, CatalogoAlimentos.de(CatalogoAlimentos.Categoria.SOPAS).size());
        for (Alimento a : CatalogoAlimentos.de(CatalogoAlimentos.Categoria.SOPAS)) {
            double kcal = a.nutrientes().kcal();
            assertTrue(a.nombre() + " " + kcal, kcal > 60 && kcal < 700);
        }
        Alimento caldo = CatalogoAlimentos.conNombre("Caldo de pollo").orElseThrow();
        assertEquals("Sin papa ni fideos, una presa, plato mediano (450 g)", caldo.porcion());
        assertEquals("solo caldo y pollo", 350 * 0.36 + 100 * 2.19, caldo.nutrientes().kcal(), 0.01);
        assertEquals("la diferencia es la papa", 86, caldo.medir(caldo.inicial().conForma(1)).nutrientes().kcal() - caldo.nutrientes().kcal(), 0.01);
        assertEquals("solo el caldo", 350 * 0.36, caldo.medir(caldo.inicial().conModo(3)).nutrientes().kcal(), 0.01);
        Alimento gelatina = CatalogoAlimentos.conNombre("Gelatina").orElseThrow();
        assertEquals(120, gelatina.nutrientes().kcal(), 0.01);
        assertEquals(40, gelatina.medir(gelatina.inicial().conModo(1)).nutrientes().kcal(), 0.01);
    }

    @Test public void desayunosConLecheOConAgua() {
        String[][] pedidos = {{"cuaquer", "Cuáquer (avena)"}, {"api", "Api morado"}, {"cañihua", "Cañihua"}, {"canihua", "Cañihua"}, {"kiwicha", "Kiwicha"},
                {"pan con palta", "Pan con palta"}, {"quinua", "Quinua"}, {"huevo", "Huevo"}, {"chocolate", "Chocolate"}};
        for (String[] p : pedidos) assertEquals(p[0], p[1], CatalogoAlimentos.buscar(p[0]).stream().findFirst().map(Alimento::nombre).orElse("nada"));
        assertEquals(16, CatalogoAlimentos.de(CatalogoAlimentos.Categoria.DESAYUNOS).size());
        Alimento cuaquer = CatalogoAlimentos.conNombre("Cuáquer (avena)").orElseThrow();
        double leche = cuaquer.nutrientes().kcal(), agua = cuaquer.medir(cuaquer.inicial().conModo(2)).nutrientes().kcal();
        assertEquals("la diferencia es la leche", 220 * 0.61, leche - agua, 0.01);
    }

    @Test public void ensaladasSegunElAderezo() {
        String[][] pedidos = {{"cebolla con tomate", "Ensalada de cebolla y tomate"}, {"lechuga con tomate", "Ensalada de lechuga y tomate"}, {"sarsa", "Salsa criolla"},
                {"ensalada rusa", "Ensalada rusa"}, {"remolacha", "Ensalada de beterraga y zanahoria"}, {"cesar", "Ensalada César"}, {"tomate", "Tomate"}};
        for (String[] p : pedidos) assertEquals(p[0], p[1], CatalogoAlimentos.buscar(p[0]).stream().findFirst().map(Alimento::nombre).orElse("nada"));
        assertEquals(15, CatalogoAlimentos.de(CatalogoAlimentos.Categoria.ENSALADAS).size());
        Alimento tomate = CatalogoAlimentos.conNombre("Ensalada de cebolla y tomate").orElseThrow();
        double sin = tomate.nutrientes().kcal(), con = tomate.medir(tomate.inicial().conModo(2)).nutrientes().kcal();
        assertEquals("la diferencia es la cucharada de aceite", 13.5 * 8.84, con - sin, 0.01);
    }

    @Test public void ensaladaDeFrutasComoSnack() {
        assertEquals("Ensalada de frutas", CatalogoAlimentos.snacks().get(0).nombre());
        Alimento e = CatalogoAlimentos.snacks().get(0);
        assertEquals(180 * 0.57, e.nutrientes().kcal(), 0.01);
        assertEquals(180 * 0.57 + 60 * 0.61 + 21 * 3.04, e.medir(e.inicial().conModo(2)).nutrientes().kcal(), 0.01);
        assertTrue(Comida.SNACK.opcional());
        assertFalse(Comida.CENA.opcional());
    }

    @Test public void balanzaCrudoYCocido() {
        Alimento arroz = CatalogoAlimentos.conNombre("Arroz blanco").orElseThrow();
        Medida cocido = arroz.medir(arroz.inicial().pesado(100, false)), crudo = arroz.medir(arroz.inicial().pesado(100, true));
        assertEquals(130, cocido.nutrientes().kcal(), 0.01);
        assertEquals(364, crudo.nutrientes().kcal(), 0.01);              // USDA: 365 por 100 g crudos
        assertEquals("100 g en crudo", crudo.descripcion());
        assertTrue(cocido.margen() < arroz.medir(arroz.inicial()).margen());
        Alimento huevo = CatalogoAlimentos.conNombre("Huevo").orElseThrow();
        assertFalse("el huevo no pregunta crudo", huevo.admite(huevo.inicial().pesado(50, true)));
        assertThrows(IllegalArgumentException.class, () -> huevo.inicial().pesado(5000, false));
    }

    /** Eligiendo bien, ningún alimento queda con un rango más ancho que ±25 %. */
    @Test public void ningunPromedioEsAbismal() {
        for (Alimento a : CatalogoAlimentos.todos())
            for (int f = 0; f < a.formas().size(); f++)
                if (a.formas().get(f).margenExtra() == 0) assertTrue(a.nombre(), a.medir(a.inicial().conForma(f)).margen() <= 0.25);
    }

    @Test public void catalogoCoherente() {
        Set<String> nombres = new HashSet<>();
        for (Alimento a : CatalogoAlimentos.todos()) {
            assertTrue("repetido: " + a.nombre(), nombres.add(Catalogo.plano(a.nombre())));
            // Las kcal declaradas cuadran con 4/4/9 (±25 %; en verduras la fibra lo descuadra, por eso desde 60 kcal; la cerveza lleva alcohol, 7 kcal/g).
            for (int f = 0; f < a.formas().size(); f++) for (int m = 0; m < a.modos().size(); m++) {
                Nutrientes n = a.medir(a.inicial().conForma(f).conModo(m)).nutrientes();
                double calculadas = n.proteina() * 4 + n.carbos() * 4 + n.grasa() * 9;
                if (n.kcal() > 60 && !a.nombre().equals("Cerveza")) assertEquals(a.nombre() + " " + f + " " + m, 1, calculadas / n.kcal(), 0.25);
            }
        }
        for (CatalogoAlimentos.Categoria c : CatalogoAlimentos.Categoria.values()) assertFalse(CatalogoAlimentos.de(c).isEmpty());
        assertEquals("Pechuga de pollo", CatalogoAlimentos.buscar("POLLO pech").get(0).nombre());
        assertEquals("Plátano", CatalogoAlimentos.buscar("platano").get(0).nombre());
    }
}
