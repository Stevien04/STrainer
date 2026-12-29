package com.apkgym.domain;

import static com.apkgym.domain.PlatosPeruanos.suma;
import static com.apkgym.domain.PlatosPeruanos.v;

import com.apkgym.domain.Alimento.Forma;
import com.apkgym.domain.Alimento.Tamano;
import com.apkgym.domain.Alimento.Variante;
import java.util.ArrayList;
import java.util.List;

/**
 * Ensaladas, sumando lo que lleva una porción mediana con la composición del USDA. La verdura casi no pesa en calorías:
 * lo que cambia el resultado es el aceite o la mayonesa, y por eso se pregunta.
 */
final class Ensaladas {
    private Ensaladas() { }

    private static final double RECETA = 0.25;
    private static final String ADEREZO = "¿Con qué aderezo?";
    private static final List<String> CON_ACEITE = List.of("Sin aceite, solo limón", "Una cucharadita de aceite", "Una cucharada de aceite");
    private static final List<String> CON_MAYONESA = List.of("Sin aceite, solo limón", "Una cucharada de aceite", "Con mayonesa");
    private static final List<Tamano> PORCIONES = List.of(new Tamano("Porción chica", 0.6), new Tamano("Porción mediana", 1), new Tamano("Porción grande", 1.5));

    /* Ingredientes: gramos en la porción mediana. */
    private static Variante tomate(double g) { return v(g, 18, 0.9, 3.9, 0.2); }
    private static Variante cebolla(double g) { return v(g, 40, 1.1, 9.3, 0.1); }
    private static Variante lechuga(double g) { return v(g, 15, 1.4, 2.9, 0.2); }
    private static Variante pepino(double g) { return v(g, 15, 0.7, 3.6, 0.1); }
    private static Variante zanahoria(double g) { return v(g, 41, 0.9, 9.6, 0.2); }
    private static Variante beterraga(double g) { return v(g, 44, 1.7, 10, 0.2); }
    private static Variante papa(double g) { return v(g, 86, 1.7, 20, 0.1); }
    private static Variante choclo(double g) { return v(g, 96, 3.4, 21, 1.5); }
    private static Variante quesoFresco(double g) { return v(g, 299, 18.1, 3, 23.8); }
    private static Variante limon(double g) { return v(g, 25, 0.4, 8.4, 0.1); }
    private static Variante aceite(double g) { return v(g, 884, 0, 0, 100); }
    private static Variante mayonesa(double g) { return v(g, 680, 1, 0.6, 74.9); }

    static List<Alimento> todas() {
        List<Alimento> l = new ArrayList<>();
        l.add(conAceite("Ensalada de cebolla y tomate", suma(tomate(100), cebolla(50))));
        l.add(conAceite("Ensalada de lechuga y tomate", suma(lechuga(60), tomate(90))));
        l.add(conAceite("Salsa criolla", suma(cebolla(60), v(5, 40, 1.9, 8.8, 0.4))));
        l.add(conAceite("Ensalada de pepino y tomate", suma(pepino(80), tomate(80))));
        l.add(conAceite("Ensalada de palta y tomate", suma(v(70, 160, 2, 8.5, 14.7), tomate(80), cebolla(15))));
        l.add(conMayonesa("Ensalada de beterraga y zanahoria", suma(beterraga(90), zanahoria(60))));
        l.add(conAceite("Ensalada de vainitas", suma(v(80, 35, 1.9, 7.9, 0.3), zanahoria(40), papa(50))));
        l.add(conAceite("Ensalada de brócoli", suma(v(100, 35, 2.4, 7.2, 0.4), zanahoria(40))));
        l.add(conMayonesa("Ensalada de col", suma(v(100, 25, 1.3, 5.8, 0.1), zanahoria(25))));
        l.add(conAceite("Ensalada de atún", suma(v(80, 86, 19.4, 0, 1), lechuga(50), tomate(60), cebolla(20), choclo(30))));

        Variante rusa = suma(papa(100), beterraga(40), zanahoria(25), v(20, 84, 5.4, 15.6, 0.2));
        l.add(ensalada("Ensalada rusa", "¿Cuánta mayonesa?", List.of("Normal", "Poca", "Bastante"),
                List.of(rusa.mas(mayonesa(25)), rusa.mas(mayonesa(12)), rusa.mas(mayonesa(40)))));

        Variante cesar = suma(lechuga(100), v(20, 407, 11.9, 73.5, 6.6), v(10, 392, 35.8, 3.2, 25.8), v(30, 542, 2.2, 3.3, 57.9));
        l.add(ensalada("Ensalada César", "¿Con pollo?", List.of("Con pollo a la plancha", "Con pollo apanado", "Sin pollo"),
                List.of(cesar.mas(v(90, 151, 30.5, 0, 3.2)), cesar.mas(v(90, 260, 24.8, 9, 13.2)), cesar)));

        // Habas, choclo, queso, tomate, cebolla y aceitunas.
        l.add(ensalada("Solterito", "", List.of(""), List.of(suma(v(60, 110, 7.6, 19.7, 0.4), choclo(50), quesoFresco(40), tomate(40), cebolla(25),
                v(12, 115, 0.8, 6.3, 10.7), aceite(8)))));

        Variante quinua = suma(v(120, 120, 4.4, 21.3, 1.9), tomate(50), pepino(40), cebolla(15), limon(10), aceite(4.5));
        l.add(ensalada("Ensalada de quinua", "¿Con queso?", List.of("Sin queso", "Con queso fresco"), List.of(quinua, quinua.mas(quesoFresco(25)))));
        return l;
    }

    private static Alimento conAceite(String nombre, Variante verdura) {
        return ensalada(nombre, ADEREZO, CON_ACEITE, List.of(verdura.mas(limon(10)), suma(verdura, limon(10), aceite(4.5)), suma(verdura, limon(10), aceite(13.5))));
    }

    private static Alimento conMayonesa(String nombre, Variante verdura) {
        return ensalada(nombre, ADEREZO, CON_MAYONESA, List.of(verdura.mas(limon(10)), suma(verdura, limon(10), aceite(13.5)), verdura.mas(mayonesa(20))));
    }

    private static Alimento ensalada(String nombre, String pregunta, List<String> modos, List<Variante> porModo) {
        return new Alimento(nombre, CatalogoAlimentos.Categoria.ENSALADAS, new Alimento.Unidad("porción", "porciones"), "",
                List.of(new Forma("", porModo, 0)), 0, pregunta, modos, "¿Qué tamaño?", PORCIONES, 1, RECETA, 0);
    }
}
