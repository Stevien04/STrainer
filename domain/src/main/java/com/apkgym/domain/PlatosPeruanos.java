package com.apkgym.domain;

import com.apkgym.domain.Alimento.Forma;
import com.apkgym.domain.Alimento.Tamano;
import com.apkgym.domain.Alimento.Variante;
import java.util.ArrayList;
import java.util.List;

/**
 * Platos caseros peruanos. No tienen un valor único: cada uno es la suma de lo que lleva un plato mediano, ya cocido,
 * con la composición del USDA de cada ingrediente. Por eso todos llevan el margen de una receta.
 */
final class PlatosPeruanos {
    private PlatosPeruanos() { }

    private static final double RECETA = 0.25;
    private static final String CON_QUE = "¿Con qué lo comiste?", CARNE = "¿Con qué carne?";
    private static final List<Tamano> PLATOS = List.of(new Tamano("Plato chico", 0.75), new Tamano("Plato mediano", 1), new Tamano("Plato grande", 1.35));

    /* Ingredientes: gramos en el plato mediano. */
    private static Variante arroz(double g) { return v(g, 130, 2.7, 28.2, 0.3); }
    private static Variante papa(double g) { return v(g, 86, 1.7, 20, 0.1); }
    private static Variante camote(double g) { return v(g, 76, 1.4, 17.7, 0.1); }
    private static Variante pasta(double g) { return v(g, 158, 5.8, 30.9, 0.9); }
    private static Variante frijoles(double g) { return v(g, 132, 8.9, 23.7, 0.5); }
    private static Variante aceite(double g) { return v(g, 884, 0, 0, 100); }
    /** Cebolla, tomate, ají y hierbas, ya cocidos. */
    private static Variante aderezo(double g) { return v(g, 38, 1.3, 8, 0.3); }
    private static Variante caldo(double g) { return v(g, 5, 0.6, 0.3, 0.1); }
    private static Variante res(double g) { return v(g, 235, 29.5, 0, 12.5); }
    private static Variante pollo(double g) { return v(g, 205, 25, 0, 11.3); }
    private static Variante cerdo(double g) { return v(g, 245, 27, 0, 14.5); }
    private static Variante pechuga(double g) { return v(g, 165, 31, 0, 3.6); }
    private static Variante bistec(double g) { return v(g, 243, 27, 0, 14.2); }
    private static Variante huevo(double g) { return v(g, 143, 12.6, 0.7, 9.5); }
    private static Variante huevoFrito() { return v(46, 196, 13.6, 0.8, 14.8); }
    private static Variante quesoFresco(double g) { return v(g, 299, 18.1, 3, 23.8); }
    private static Variante lecheEvaporada(double g) { return v(g, 134, 6.8, 10, 7.6); }
    private static Variante aceitunas(double g) { return v(g, 115, 0.8, 6.3, 10.7); }

    static List<Alimento> todos(Alimento polloAsado) {
        List<Alimento> l = new ArrayList<>();

        l.add(guiso("Adobo", CARNE, List.of("Res", "Pollo", "Cerdo"),
                List.of(res(120), pollo(120), cerdo(120)), suma(aderezo(90), caldo(30), aceite(8))));

        Variante rojos = suma(pasta(220), aderezo(110), aceite(10));
        l.add(plato("Tallarines rojos", "¿Con qué?", List.of("Con pollo", "Con carne", "Sin carne"),
                List.of(rojos.mas(pollo(90)), rojos.mas(res(90)), rojos)));
        Variante verdes = suma(pasta(220), v(40, 23, 3, 3.7, 0.4), quesoFresco(25), lecheEvaporada(25), aceite(12));
        l.add(plato("Tallarines verdes", "¿Con qué?", List.of("Con bistec", "Con pollo", "Solos"),
                List.of(verdes.mas(bistec(100)), verdes.mas(pechuga(100)), verdes)));

        Variante tapado = suma(arroz(220), v(70, 270, 25.8, 0, 17.8), aderezo(30), huevo(20), v(8, 299, 3.1, 79, 0.5), aceitunas(8), aceite(8));
        l.add(plato("Arroz tapado", "¿Con algo más?", List.of("Solo", "Con huevo frito", "Con huevo y plátano frito"),
                List.of(tapado, tapado.mas(huevoFrito()), suma(tapado, huevoFrito(), v(80, 236, 1.4, 40.8, 7.5)))));

        Variante seco = suma(aderezo(80), v(30, 70, 3.5, 13, 0.3), aceite(8));
        l.add(new Alimento("Seco de res", CatalogoAlimentos.Categoria.PERUANOS, new Alimento.Unidad("plato", "platos"), CON_QUE,
                formas(List.of(res(120).mas(seco), pollo(120).mas(seco)), "Con arroz", arroz(160), "Con arroz y frijoles", arroz(120).mas(frijoles(120)), "Solo el guiso", null),
                0, CARNE, List.of("Res", "Pollo"), "¿Qué tamaño de plato?", PLATOS, 1, RECETA, 0));

        l.add(guiso("Ají de gallina", "", List.of(""), List.of(pechuga(90)),
                suma(v(30, 266, 8.9, 49.4, 3.3), lecheEvaporada(50), v(6, 392, 35.8, 3.2, 25.8), v(6, 654, 15.2, 13.7, 65.2), aceite(10),
                        aderezo(40), caldo(40), papa(80), huevo(22), aceitunas(5))));

        Variante conFrijoles = suma(frijoles(170), arroz(160), aderezo(20), aceite(8));
        l.add(plato("Frijoles con arroz", "¿Con algo más?", List.of("Solo", "Con huevo frito", "Con bistec o seco"),
                List.of(conFrijoles, conFrijoles.mas(huevoFrito()), conFrijoles.mas(res(100)))));

        Variante chaufa = suma(arroz(230), huevo(35), aderezo(25), v(12, 53, 8.1, 4.9, 0.6), aceite(14));
        l.add(plato("Arroz chaufa", CARNE, List.of("Pollo", "Res o cerdo", "Sin carne"), List.of(chaufa.mas(pollo(70)), chaufa.mas(cerdo(70)), chaufa)));

        l.add(guiso("Escabeche", "¿De qué?", List.of("Pollo", "Pescado"), List.of(pollo(120), v(120, 205, 21, 6, 10.5)),
                suma(aderezo(120), aceite(12), camote(60), huevo(15), aceitunas(6))));

        l.add(guiso("Bistec a la olla", "", List.of(""), List.of(v(120, 215, 30, 0, 10)), suma(papa(100), aderezo(100), caldo(30), aceite(8))));

        // Olluco: tabla peruana de composición de alimentos (CENAN).
        l.add(guiso("Olluquito", CARNE, List.of("Res o charqui", "Pollo"), List.of(res(60), pollo(60)),
                suma(v(180, 62, 1.1, 14.3, 0.1), aderezo(30), aceite(9))));

        Variante rebozo = suma(huevo(30), v(10, 364, 10.3, 76.3, 1), aceite(12));
        l.add(new Alimento("Papa rebozada", CatalogoAlimentos.Categoria.PERUANOS, new Alimento.Unidad("papa", "papas"), "",
                List.of(new Forma("", List.of(papa(165).mas(rebozo), suma(papa(165), rebozo, quesoFresco(30))), 0)), 0,
                "¿Con queso?", List.of("Sin queso", "Con queso"), "¿Qué tamaño?",
                List.of(new Tamano("Pequeña", 0.75), new Tamano("Mediana", 1), new Tamano("Grande", 1.4)), 1, RECETA, 0));

        l.add(guiso("Pollo al sillao", "", List.of(""), List.of(pollo(130)),
                suma(v(15, 53, 8.1, 4.9, 0.6), v(5, 387, 0, 100, 0), aderezo(25), caldo(30), aceite(6))));

        // Mondongo, pata de res, charqui, papa y ají panca.
        Variante picante = suma(v(100, 94, 11.7, 2, 4.1), v(30, 150, 24, 0, 6), v(8, 250, 45, 2, 7), papa(170), v(8, 320, 12, 55, 8), aderezo(20), caldo(40), aceite(15));
        l.add(new Alimento("Picante a la tacneña", CatalogoAlimentos.Categoria.PERUANOS, new Alimento.Unidad("plato", "platos"), CON_QUE,
                formas(List.of(picante), "Con pan", v(60, 272, 10.8, 51.9, 2.4), "Solo", null), 0,
                "", List.of(""), "¿Qué tamaño de plato?", PLATOS, 1, RECETA, 0));

        l.add(new Alimento("Trucha", CatalogoAlimentos.Categoria.PERUANOS, new Alimento.Unidad("trucha", "truchas"), CON_QUE,
                formas(List.of(v(150, 229, 22, 5, 13.4), v(150, 168, 23.8, 0, 7.4)), "Sola", null, "Con papa y arroz", papa(120).mas(arroz(120))), 0,
                "¿Cómo estaba?", List.of("Frita", "A la plancha o al horno"), "¿Qué tamaño de trucha?",
                List.of(new Tamano("Chica", 0.75), new Tamano("Mediana", 1), new Tamano("Grande", 1.35)), 1, RECETA, 0));

        Variante limon = suma(v(50, 40, 1.1, 9.3, 0.1), v(30, 22, 0.4, 6.9, 0.2));
        l.add(new Alimento("Ceviche", CatalogoAlimentos.Categoria.PERUANOS, new Alimento.Unidad("plato", "platos"), CON_QUE,
                formas(List.of(v(160, 96, 20, 0, 1.7).mas(limon), v(160, 92, 17.5, 2.5, 1.3).mas(limon)),
                        "Con camote y choclo", camote(80).mas(v(50, 96, 3.4, 21, 1.5)), "Con camote, choclo y canchita",
                        suma(camote(80), v(50, 96, 3.4, 21, 1.5), v(20, 440, 9, 65, 16)), "Solo", null), 0,
                "¿De qué?", List.of("Pescado", "Mixto, con mariscos"), "¿Qué tamaño de plato?", PLATOS, 1, RECETA, 0));

        // Se cuentan por presa, igual que el pollo asado.
        l.add(otroNombre(polloAsado, "Pollo al horno"));
        l.add(otroNombre(polloAsado, "Pollo a la brasa"));

        Variante conPato = suma(arroz(230), aderezo(50), aceite(6));
        l.add(plato("Arroz con pato", "¿Con piel?", List.of("Con piel", "Sin piel"),
                List.of(conPato.mas(v(120, 337, 19, 0, 28.4)), conPato.mas(v(110, 201, 23.5, 0, 11.2)))));
        return l;
    }

    /** Un guiso que se sirve con arroz o solo. */
    private static Alimento guiso(String nombre, String pregunta, List<String> modos, List<Variante> carnes, Variante resto) {
        return new Alimento(nombre, CatalogoAlimentos.Categoria.PERUANOS, new Alimento.Unidad("plato", "platos"), CON_QUE,
                formas(carnes.stream().map(c -> c.mas(resto)).toList(), "Con arroz", arroz(160), "Sin arroz", null), 0,
                pregunta, modos, "¿Qué tamaño de plato?", PLATOS, 1, RECETA, 0);
    }

    /** Un plato que ya viene completo. */
    private static Alimento plato(String nombre, String pregunta, List<String> modos, List<Variante> porModo) {
        return new Alimento(nombre, CatalogoAlimentos.Categoria.PERUANOS, new Alimento.Unidad("plato", "platos"), "",
                List.of(new Forma("", porModo, 0)), 0, pregunta, modos, "¿Qué tamaño de plato?", PLATOS, 1, RECETA, 0);
    }

    /** Pares de nombre y guarnición; null si va sin nada. */
    private static List<Forma> formas(List<Variante> porModo, Object... nombreYGuarnicion) {
        List<Forma> hechas = new ArrayList<>();
        for (int i = 0; i < nombreYGuarnicion.length; i += 2) {
            Variante guarnicion = (Variante) nombreYGuarnicion[i + 1];
            hechas.add(new Forma((String) nombreYGuarnicion[i], porModo.stream().map(p -> guarnicion == null ? p : p.mas(guarnicion)).toList(), 0));
        }
        return hechas;
    }

    private static Alimento otroNombre(Alimento a, String nombre) {
        return new Alimento(nombre, CatalogoAlimentos.Categoria.PERUANOS, a.unidad(), a.preguntaForma(), a.formas(), a.formaInicial(),
                a.preguntaModo(), a.modos(), a.preguntaTamano(), a.tamanos(), a.tamanoInicial(), a.margen(), a.rendimiento());
    }

    static Variante suma(Variante primera, Variante... otras) {
        for (Variante o : otras) primera = primera.mas(o);
        return primera;
    }

    static Variante v(double gramos, double kcal, double proteina, double carbos, double grasa) {
        return new Variante(gramos, new Nutrientes(kcal, proteina, carbos, grasa));
    }
}
