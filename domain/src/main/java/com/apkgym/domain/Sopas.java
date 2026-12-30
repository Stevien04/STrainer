package com.apkgym.domain;

import static com.apkgym.domain.PlatosPeruanos.*;

import com.apkgym.domain.Alimento.Forma;
import com.apkgym.domain.Alimento.Tamano;
import com.apkgym.domain.Alimento.Variante;
import java.util.ArrayList;
import java.util.List;

/**
 * Caldos y sopas. Cada uno es la suma de lo que lleva un plato mediano, con la composición del USDA de cada ingrediente.
 * Lo que más cambia es la presa y si trae papa o fideos: eso se pregunta, y viene marcado sin papa ni fideos.
 */
final class Sopas {
    private Sopas() { }

    private static final double RECETA = 0.25;
    private static final String TRAIA = "¿Traía papa o fideos?", PRESA = "¿Con cuánta presa?", CARNE = "¿Con carne?";
    private static final List<Tamano> PLATOS = List.of(new Tamano("Plato chico", 0.7), new Tamano("Plato mediano", 1), new Tamano("Plato grande", 1.4));

    /* Caldos caseros, ya con lo que sueltan la presa y las verduras. */
    private static Variante caldoAve(double g) { return v(g, 36, 2.5, 3.5, 1.2); }
    private static Variante caldoRes(double g) { return v(g, 13, 2, 1.2, 0.1); }
    private static Variante caldoPescado(double g) { return v(g, 16, 2.3, 0, 0.8); }
    private static Variante caldoVerduras(double g) { return v(g, 5, 0.2, 0.9, 0.1); }
    /* Lo que va dentro, ya cocido. */
    private static Variante polloConPiel(double g) { return v(g, 219, 24.7, 0, 12.6); }
    private static Variante polloSinPiel(double g) { return v(g, 177, 27.3, 0, 6.7); }
    private static Variante gallina(double g) { return v(g, 285, 26.9, 0, 18.9); }
    private static Variante gallinaSinPiel(double g) { return v(g, 237, 30.4, 0, 11.9); }
    private static Variante resSancochada(double g) { return v(g, 201, 33.7, 0, 6.4); }
    private static Variante cordero(double g) { return v(g, 243, 28.4, 0, 13.5); }
    private static Variante mondongo(double g) { return v(g, 94, 11.7, 2, 4.1); }
    private static Variante fideos(double g) { return v(g, 138, 4.5, 25.2, 2.1); }
    private static Variante mote(double g) { return v(g, 72, 1.5, 14.3, 0.9); }
    private static Variante verduras(double g) { return v(g, 65, 2.9, 13.1, 0.2); }

    static List<Alimento> todas() {
        List<Alimento> l = new ArrayList<>();
        List<String> aves = List.of("Una presa", "Una presa sin piel", "Dos presas", "Sin presa");
        Variante ave = caldoAve(350), deRes = caldoRes(350);

        l.add(sopa("Caldo de pollo", TRAIA, PRESA, aves,
                List.of(ave.mas(polloConPiel(100)), ave.mas(polloSinPiel(88)), ave.mas(polloConPiel(200)), ave), papaOFideos()));
        l.add(sopa("Caldo de gallina", TRAIA, PRESA, aves,
                List.of(ave.mas(gallina(100)), ave.mas(gallinaSinPiel(85)), ave.mas(gallina(200)), ave),
                "Sin papa ni fideos", null, "Con papa", papa(100), "Con fideos", fideos(80), "Con papa y fideos", papa(100).mas(fideos(80)),
                "Con papa, fideos y huevo", suma(papa(100), fideos(80), huevo(50))));
        List<String> presas = List.of("Una presa", "Dos presas", "Sin presa");
        l.add(sopa("Caldo de res", TRAIA, PRESA, presas, List.of(deRes.mas(resSancochada(100)), deRes.mas(resSancochada(200)), deRes), papaOFideos()));
        l.add(sopa("Caldo de cordero", TRAIA, PRESA, presas, List.of(deRes.mas(cordero(100)), deRes.mas(cordero(200)), deRes), papaOFideos()));

        // 25 g de sémola seca, que en el plato queda hinchada con el caldo.
        Variante semola = suma(ave, v(25, 360, 12.7, 72.8, 1.1), verduras(30));
        l.add(sopa("Caldo de sémola", "¿Traía papa?", "¿Con algo más?", List.of("Sola", "Con pollo", "Con huevo"),
                List.of(semola, semola.mas(polloConPiel(80)), semola.mas(huevo(50))), "Sin papa", null, "Con papa", papa(100)));

        Variante patasca = suma(caldoRes(300), mote(150), aderezo(15));
        l.add(sopa("Caldo de mote", "", "¿Qué traía?", List.of("Carne y mondongo", "Solo carne", "Solo mote"),
                List.of(suma(patasca, resSancochada(60), mondongo(70)), patasca.mas(resSancochada(100)), patasca), "", null));

        Variante aguadito = suma(caldoAve(300), arroz(80), v(25, 84, 5.4, 15.6, 0.2), aderezo(25), aceite(4));
        l.add(sopa("Aguadito de pollo", "¿Traía papa?", PRESA, aves,
                List.of(aguadito.mas(polloConPiel(100)), aguadito.mas(polloSinPiel(88)), aguadito.mas(polloConPiel(200)), aguadito),
                "Sin papa", null, "Con papa", papa(80)));

        Variante minuta = suma(caldoRes(280), v(60, 270, 25.8, 0, 17.8), fideos(100), lecheEvaporada(30), aderezo(25), aceite(5));
        l.add(sopa("Sopa a la minuta", "", "¿Con huevo?", List.of("Con huevo", "Sin huevo"), List.of(minuta.mas(huevo(50)), minuta), "", null));

        Variante deVerduras = suma(caldoVerduras(300), verduras(150), aceite(3));
        l.add(sopa("Sopa de verduras", TRAIA, CARNE, List.of("Sin carne", "Con pollo", "Con res"),
                List.of(deVerduras, deVerduras.mas(polloSinPiel(80)), deVerduras.mas(resSancochada(80))), papaOFideos()));

        l.add(sopa("Chilcano de pescado", "", "¿Con cuánto pescado?", List.of("Un trozo", "Dos trozos", "Solo el caldo"),
                List.of(caldoPescado(350).mas(v(100, 128, 26.2, 0, 2.7)), caldoPescado(350).mas(v(200, 128, 26.2, 0, 2.7)), caldoPescado(350)), "", null));

        Variante quinua = suma(caldoRes(300), v(100, 120, 4.4, 21.3, 1.9), verduras(50), aderezo(15), aceite(4));
        l.add(sopa("Sopa de quinua", "¿Traía papa?", CARNE, List.of("Sin carne", "Con pollo", "Con res"),
                List.of(quinua, quinua.mas(polloSinPiel(70)), quinua.mas(resSancochada(70))), "Sin papa", null, "Con papa", papa(80)));

        // Seis wantanes: la masa y su relleno de cerdo.
        Variante wantan = suma(caldoAve(320), v(48, 291, 9.8, 57.9, 1.5), cerdo(50), v(40, 13, 1.5, 2.2, 0.2));
        l.add(sopa("Sopa wantán", "¿Traía fideos?", "¿Con pollo?", List.of("Con pollo", "Sin pollo"),
                List.of(wantan.mas(polloSinPiel(50)), wantan), "Sin fideos", null, "Con fideos", fideos(80)));

        Variante crema = suma(caldoVerduras(150), v(200, 30, 0.8, 7.7, 0.1), papa(50), lecheEvaporada(30), aceite(5));
        l.add(sopa("Crema de zapallo", "", "¿Con algo más?", List.of("Sola", "Con queso", "Con pan tostado"),
                List.of(crema, crema.mas(quesoFresco(25)), crema.mas(v(25, 290, 9, 55, 3.5))), "", null));

        Variante menestron = suma(caldoRes(250), pasta(80), frijoles(60), papa(60), verduras(70), v(10, 23, 3, 3.7, 0.4), quesoFresco(15), aceite(7));
        l.add(sopa("Menestrón", "", CARNE, List.of("Con res", "Sin carne"), List.of(menestron.mas(resSancochada(80)), menestron), "", null));

        // Chuño, papa, mote y trigo o cebada.
        Variante chairo = suma(caldoRes(280), papa(110), mote(40), v(30, 123, 2.3, 28.2, 0.4), verduras(50), aderezo(15), aceite(4));
        l.add(sopa("Chairo", "", CARNE, List.of("Con carne", "Sin carne"), List.of(chairo.mas(resSancochada(70)), chairo), "", null));
        return l;
    }

    private static Object[] papaOFideos() {
        return new Object[]{"Sin papa ni fideos", null, "Con papa", papa(100), "Con fideos", fideos(80), "Con papa y fideos", papa(100).mas(fideos(80))};
    }

    /** @param nombreYAgregado pares: cómo venía y lo que eso suma; null si nada */
    private static Alimento sopa(String nombre, String preguntaForma, String preguntaModo, List<String> modos, List<Variante> porModo, Object... nombreYAgregado) {
        List<Forma> formas = formas(porModo, nombreYAgregado);
        return new Alimento(nombre, CatalogoAlimentos.Categoria.SOPAS, new Alimento.Unidad("plato", "platos"), preguntaForma, formas, 0,
                preguntaModo, modos, "¿Qué tamaño de plato?", PLATOS, 1, RECETA, 0);
    }
}
