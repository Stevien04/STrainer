package com.apkgym.domain;

import static com.apkgym.domain.PlatosPeruanos.suma;
import static com.apkgym.domain.PlatosPeruanos.v;

import com.apkgym.domain.Alimento.Forma;
import com.apkgym.domain.Alimento.Tamano;
import com.apkgym.domain.Alimento.Variante;
import java.util.ArrayList;
import java.util.List;

/**
 * Desayunos andinos y peruanos. Cada uno es la suma de lo que lleva una taza o un pan, con la composición del USDA y,
 * para la cañihua, la kiwicha y la maca, de las tablas peruanas de composición de alimentos (CENAN).
 */
final class Desayunos {
    private Desayunos() { }

    private static final double RECETA = 0.25;
    private static final String AZUCAR = "¿Con azúcar?", LIQUIDO = "¿Con qué lo prepararon?";
    private static final List<String> LIQUIDOS = List.of("Con leche", "Mitad leche, mitad agua", "Con agua");
    private static final List<Tamano> TAZAS = List.of(new Tamano("Taza chica", 0.75), new Tamano("Taza mediana", 1), new Tamano("Tazón", 1.5));
    private static final List<Tamano> PANES = List.of(new Tamano("Pequeño", 0.7), new Tamano("Mediano", 1), new Tamano("Grande", 1.4));

    /* Ingredientes: gramos en la taza o el pan mediano. */
    private static Variante leche(double g) { return v(g, 61, 3.2, 4.8, 3.3); }
    private static Variante agua(double g) { return v(g, 0, 0, 0, 0); }
    private static Variante azucar(double g) { return v(g, 387, 0, 100, 0); }
    private static Variante pan() { return v(60, 272, 10.8, 51.9, 2.4); }

    static List<Alimento> todos() {
        List<Alimento> l = new ArrayList<>();
        l.add(cereal("Cuáquer (avena)", v(30, 379, 13.2, 67.7, 6.5)));
        l.add(cereal("Cañihua", v(30, 379, 15.2, 62, 8)));
        l.add(cereal("Quinua de desayuno", v(30, 368, 14.1, 64.2, 6.1)));
        l.add(cereal("Kiwicha", v(30, 371, 13.6, 65.3, 7)));
        l.add(cereal("Maca", v(20, 325, 11.8, 65, 1.6)));

        // Maíz morado, su harina, canela y clavo; casi todo lo que aporta es el almidón y el azúcar.
        l.add(taza("Api morado", v(30, 365, 7.3, 76.2, 3.4).mas(agua(210)), 20));
        l.add(taza("Emoliente", v(8, 350, 8, 70, 2).mas(agua(240)), 12));
        l.add(new Alimento("Chocolate caliente", CatalogoAlimentos.Categoria.DESAYUNOS, new Alimento.Unidad("taza", "tazas"), "",
                List.of(new Forma("", conLiquidos(suma(v(15, 598, 7.8, 45.9, 42.6), azucar(12))), 0)), 0, LIQUIDO, LIQUIDOS, "¿Qué tamaño?", TAZAS, 1, RECETA, 0));
        l.add(uno("Jugo surtido", "vaso", "vasos", "¿Con leche?", List.of("Sin leche", "Con leche"),
                List.of(suma(v(90, 43, 0.5, 10.8, 0.3), v(60, 50, 0.5, 13.1, 0.1), v(50, 89, 1.1, 22.8, 0.3), agua(90), azucar(8)),
                        suma(v(90, 43, 0.5, 10.8, 0.3), v(60, 50, 0.5, 13.1, 0.1), v(50, 89, 1.1, 22.8, 0.3), leche(90), azucar(8))), TAZAS));

        l.add(uno("Pan con palta", "pan", "panes", "", List.of(""), List.of(pan().mas(v(50, 160, 2, 8.5, 14.7))), PANES));
        l.add(uno("Pan con queso", "pan", "panes", "", List.of(""), List.of(pan().mas(v(35, 299, 18.1, 3, 23.8))), PANES));
        l.add(uno("Pan con huevo", "pan", "panes", "¿Cómo era el huevo?", List.of("Frito o revuelto", "Sancochado"),
                List.of(pan().mas(v(50, 196, 13.6, 0.8, 14.8)), pan().mas(v(50, 143, 12.6, 0.7, 9.5))), PANES));
        l.add(uno("Pan con chicharrón", "pan", "panes", "", List.of(""),
                List.of(suma(pan(), v(80, 330, 26, 0, 25), v(40, 76, 1.4, 17.7, 0.1), v(20, 40, 1.1, 9.3, 0.1))), PANES));
        l.add(uno("Tamal", "tamal", "tamales", "¿De qué?", List.of("Pollo", "Cerdo"),
                List.of(v(180, 178, 6.5, 19, 8.4), v(180, 200, 6.8, 18.5, 11)), PANES));
        l.add(uno("Humita", "humita", "humitas", "¿De qué?", List.of("Dulce", "Salada, con queso"),
                List.of(v(140, 195, 3.8, 31, 6.5), v(140, 200, 6, 25, 8.5)), PANES));
        l.add(uno("Buñuelo", "buñuelo", "buñuelos", "¿Con miel?", List.of("Solo", "Con miel"),
                List.of(v(60, 360, 6, 45, 17.5), v(60, 360, 6, 45, 17.5).mas(v(15, 304, 0.3, 82.4, 0))), PANES));
        return l;
    }

    /** Un cereal en taza: lo que más cambia es si va con leche o con agua. Lleva dos cucharaditas de azúcar. */
    private static Alimento cereal(String nombre, Variante seco) {
        Variante dulce = seco.mas(azucar(8));
        return new Alimento(nombre, CatalogoAlimentos.Categoria.DESAYUNOS, new Alimento.Unidad("taza", "tazas"), AZUCAR,
                List.of(new Forma("Con azúcar", conLiquidos(dulce), 0), new Forma("Sin azúcar", conLiquidos(seco), 0)), 0,
                LIQUIDO, LIQUIDOS, "¿Qué tamaño?", TAZAS, 1, RECETA, 0);
    }

    private static List<Variante> conLiquidos(Variante base) {
        return List.of(base.mas(leche(220)), suma(base, leche(110), agua(110)), base.mas(agua(220)));
    }

    /** Una bebida con agua; el azúcar es lo que se pregunta. */
    private static Alimento taza(String nombre, Variante base, double azucarNormal) {
        return uno(nombre, "taza", "tazas", AZUCAR, List.of("Normal", "Poca", "Sin azúcar"),
                List.of(base.mas(azucar(azucarNormal)), base.mas(azucar(azucarNormal / 2)), base), TAZAS);
    }

    private static Alimento uno(String nombre, String una, String varias, String pregunta, List<String> modos, List<Variante> porModo, List<Tamano> tamanos) {
        return new Alimento(nombre, CatalogoAlimentos.Categoria.DESAYUNOS, new Alimento.Unidad(una, varias), "",
                List.of(new Forma("", porModo, 0)), 0, pregunta, modos, "¿Qué tamaño?", tamanos, 1, RECETA, 0);
    }
}
