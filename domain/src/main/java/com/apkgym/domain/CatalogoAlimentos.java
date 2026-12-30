package com.apkgym.domain;

import static com.apkgym.domain.CatalogoAlimentos.Categoria.*;

import com.apkgym.domain.Alimento.Forma;
import com.apkgym.domain.Alimento.Tamano;
import com.apkgym.domain.Alimento.Variante;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Alimentos comunes, medidos por lo que se ve en el plato. La composición sale de la tabla del USDA; el margen de cada uno
 * dice cuánto puede desviarse al calcular a ojo.
 */
public final class CatalogoAlimentos {
    private CatalogoAlimentos() { }

    public enum Categoria { DESAYUNOS, PERUANOS, SOPAS, ENSALADAS, PROTEINAS, CEREALES, LEGUMBRES, LACTEOS, FRUTAS, VERDURAS, GRASAS, BEBIDAS, PLATOS }

    /** A ojo pero contando piezas; comparando con la mano o una taza; según receta o marca. */
    private static final double PIEZA = 0.1, MANO = 0.15, RECETA = 0.25;
    private static final double CARNE_COCIDA = 0.75;
    private static final double[] PALMA = {80, 110, 150};
    private static final String CUANTA = "¿Qué tamaño?", PALMA_O_NO = "¿Qué tamaño, junto a tu palma?", COMO = "¿Cómo estaba?";
    private static final String[] PALMAS = {"Más chico", "Como mi palma", "Más grande"};
    private static final String[] TRES = {"Pequeño", "Mediano", "Grande"}, TRES_A = {"Pequeña", "Mediana", "Grande"};

    /** Nombres que tuvo un alimento en versiones anteriores. */
    private static final Map<String, String> ANTES = Map.of(
            "muslo de pollo sin piel", "Pollo asado", "atun en agua", "Atún en lata", "yuca cocida", "Yuca",
            "pechuga de pollo a la plancha", "Pechuga de pollo", "bistec de res magro", "Bistec de res");

    /** Otras formas de escribirlos, para que el buscador los encuentre igual. */
    private static final Map<String, String> TAMBIEN = Map.ofEntries(
            Map.entry("Cuáquer (avena)", "cuaker quaker quacker con leche"),
            Map.entry("Cañihua", "canihua kaniwa canihuaco kanihua"),
            Map.entry("Kiwicha", "amaranto"),
            Map.entry("Quinua de desayuno", "quinoa bebida"),
            Map.entry("Api morado", "maiz"),
            Map.entry("Chocolate caliente", "cocoa leche milo chocolatada"),
            Map.entry("Jugo surtido", "frutas"),
            Map.entry("Tamal", "tamales"),
            Map.entry("Buñuelo", "bunuelos picarones"),
            Map.entry("Caldo de pollo", "sopa dieta sustancia consome"),
            Map.entry("Caldo de gallina", "sopa"),
            Map.entry("Caldo de res", "sopa carne sancochado hueso"),
            Map.entry("Caldo de cordero", "sopa carnero cabeza caldo blanco"),
            Map.entry("Caldo de sémola", "sopa"),
            Map.entry("Caldo de mote", "sopa patasca mondongo pata"),
            Map.entry("Aguadito de pollo", "sopa caldo arroz"),
            Map.entry("Sopa a la minuta", "criolla carne fideos"),
            Map.entry("Sopa de verduras", "caldo"),
            Map.entry("Chilcano de pescado", "caldo sopa"),
            Map.entry("Sopa de quinua", "caldo quinoa"),
            Map.entry("Sopa wantán", "caldo wantan wonton"),
            Map.entry("Crema de zapallo", "sopa"),
            Map.entry("Menestrón", "sopa minestrone"),
            Map.entry("Chairo", "sopa caldo chuno"),
            Map.entry("Gelatina", "gelatina jalea"),
            Map.entry("Tallarines rojos", "tallarin fideos espagueti"),
            Map.entry("Tallarines verdes", "tallarin fideos espagueti pesto"),
            Map.entry("Ceviche", "cebiche seviche"),
            Map.entry("Bistec a la olla", "bisteck bistek bisquet bistecs"),
            Map.entry("Olluquito", "olluco ulluco oyuquito oyoquito"),
            Map.entry("Papa rebozada", "rebosada papas"),
            Map.entry("Pollo al sillao", "sillado siyao sillau soya"),
            Map.entry("Frijoles con arroz", "frejoles porotos"),
            Map.entry("Frijoles", "frejoles porotos"),
            Map.entry("Salsa criolla", "ensalada cebolla sarsa sarza zarza"),
            Map.entry("Ensalada de beterraga y zanahoria", "remolacha betarraga beterrada"),
            Map.entry("Ensalada de col", "repollo coleslaw"),
            Map.entry("Ensalada de vainitas", "cocida habichuelas judias"),
            Map.entry("Ensalada de palta y tomate", "aguacate"),
            Map.entry("Ensalada verde", "lechuga"),
            Map.entry("Ensalada César", "cesar lechuga pollo"),
            Map.entry("Solterito", "ensalada arequipeno habas queso"));
    /** Palabras que no cambian qué plato es: «arroz de pato» es arroz con pato. */
    private static final List<String> VACIAS = List.of("de", "del", "con", "a", "al", "la", "el", "en", "y", "o");

    private static final List<Alimento> TODOS;

    // Composición por 100 g: USDA FoodData Central, SR Legacy 2018. Lo marcado con RECETA no tiene un valor único.
    static {
        List<Alimento> l = new ArrayList<>();
        // Proteínas
        l.add(polloAsado());
        l.add(polloFrito());
        n(PROTEINAS, "Pechuga de pollo", "filete", "filetes").formas(PALMA_O_NO, PALMAS, PALMA, 1)
                .modos(COMO, "A la plancha", x(151, 30.5, 0, 3.2), "Frita", x(187, 33.4, 0.5, 4.7), "Apanada (milanesa)", x(260, 24.8, 9, 13.2)).crudo(CARNE_COCIDA).a(l, MANO);
        n(PROTEINAS, "Huevo", "huevo", "huevos").formas(CUANTA, new String[]{"Pequeño", "Mediano", "Grande", "Extra grande"}, new double[]{38, 44, 50, 56}, 1)
                .modos(COMO, "Sancochado", x(143, 12.6, 0.7, 9.5), "Frito o revuelto", x(180, 12.5, 0.8, 13.6)).a(l, PIEZA);
        n(PROTEINAS, "Clara de huevo", "clara", "claras").uno(33, x(52, 10.9, 0.7, 0.2)).a(l, PIEZA);
        n(PROTEINAS, "Bistec de res", "bistec", "bistecs").formas(PALMA_O_NO, PALMAS, PALMA, 1)
                .modos(COMO, "Magro, a la plancha", x(183, 30.6, 0, 5.8), "Con su grasa, a la plancha", x(243, 27, 0, 14.2), "Con su grasa, frito", x(313, 28.8, 0, 21.1)).crudo(CARNE_COCIDA).a(l, MANO);
        n(PROTEINAS, "Carne molida de res", "porción", "porciones").formas(PALMA_O_NO, PALMAS, PALMA, 1)
                .modos("¿Qué carne?", "Común", x(270, 25.8, 0, 17.8), "Magra", x(217, 26.1, 0, 11.8)).crudo(CARNE_COCIDA).a(l, MANO);
        n(PROTEINAS, "Lomo de cerdo", "chuleta", "chuletas").formas(PALMA_O_NO, PALMAS, PALMA, 1)
                .modos(COMO, "Magro, a la plancha", x(210, 28.6, 0, 9.8), "Con grasa, frito", x(256, 25, 0, 16.6)).crudo(CARNE_COCIDA).a(l, MANO);
        n(PROTEINAS, "Atún en lata", "lata escurrida", "latas escurridas").uno(120, null)
                .modos("¿En qué viene?", "En agua", x(86, 19.4, 0, 1), "En aceite", x(198, 29.1, 0, 8.2)).a(l, MANO);
        n(PROTEINAS, "Salmón", "filete", "filetes").formas(PALMA_O_NO, PALMAS, PALMA, 1).uno(0, x(206, 22.1, 0, 12.4)).crudo(CARNE_COCIDA).a(l, MANO);
        n(PROTEINAS, "Pescado blanco", "filete", "filetes").formas(PALMA_O_NO, PALMAS, PALMA, 1)
                .modos(COMO, "A la plancha", x(128, 26.2, 0, 2.7), "Apanado y frito", x(229, 18.1, 8, 13.3)).crudo(CARNE_COCIDA).a(l, MANO);
        n(PROTEINAS, "Camarones", "puñado", "puñados").uno(85, null)
                .modos(COMO, "Cocidos", x(99, 24, 0.2, 0.3), "Apanados y fritos", x(242, 21.4, 11.5, 12.3)).a(l, MANO);
        n(PROTEINAS, "Jamón de pavo", "lonja", "lonjas").uno(20, x(106, 14.8, 2.2, 3.8)).a(l, MANO);
        n(PROTEINAS, "Proteína en polvo", "scoop", "scoops").uno(30, x(352, 78.1, 6.3, 1.6)).a(l, MANO);
        n(PROTEINAS, "Tofu firme", "porción como mi palma", "porciones").uno(100, x(111, 13.2, 2.8, 6.4)).a(l, RECETA);
        // Cereales y tubérculos
        n(CEREALES, "Arroz blanco", "puño (una taza)", "puños").uno(158, x(130, 2.7, 28.2, 0.3)).crudo(2.8).a(l, MANO);
        n(CEREALES, "Arroz integral", "puño (una taza)", "puños").uno(202, x(123, 2.7, 25.6, 1)).crudo(2.9).a(l, MANO);
        n(CEREALES, "Avena en hojuelas", "1/2 taza en seco", "medias tazas").uno(40, x(379, 13.2, 67.7, 6.5)).a(l, PIEZA);
        n(CEREALES, "Pan blanco de molde", "rebanada", "rebanadas").uno(29, x(266, 8.9, 49.4, 3.3)).a(l, PIEZA);
        n(CEREALES, "Pan integral", "rebanada", "rebanadas").uno(32, x(252, 12.4, 42.7, 3.5)).a(l, PIEZA);
        n(CEREALES, "Pan francés", "pan", "panes").formas(CUANTA, TRES, new double[]{35, 60, 90}, 1).uno(0, x(272, 10.8, 51.9, 2.4)).a(l, PIEZA);
        n(CEREALES, "Tortilla de maíz", "tortilla", "tortillas").uno(26, x(222, 5.7, 46.6, 2.5)).a(l, PIEZA);
        n(CEREALES, "Tortilla de trigo", "tortilla", "tortillas").formas(CUANTA, new String[]{"Mediana (20 cm)", "Grande (30 cm)"}, new double[]{49, 117}, 0).uno(0, x(297, 8, 49.3, 7.6)).a(l, PIEZA);
        n(CEREALES, "Arepa de maíz", "arepa", "arepas").formas(CUANTA, TRES_A, new double[]{60, 90, 130}, 1).uno(0, x(211, 4.4, 42, 2.8)).a(l, RECETA);
        n(CEREALES, "Pasta", "puño (una taza)", "puños").uno(130, x(158, 5.8, 30.9, 0.9)).crudo(2.3).a(l, MANO);
        n(CEREALES, "Papa cocida", "papa", "papas").formas(CUANTA, TRES_A, new double[]{125, 167, 300}, 1).uno(0, x(86, 1.7, 20, 0.1)).a(l, MANO);
        n(CEREALES, "Camote cocido", "camote", "camotes").formas(CUANTA, TRES, new double[]{100, 151, 220}, 1).uno(0, x(76, 1.4, 17.7, 0.1)).a(l, MANO);
        n(CEREALES, "Yuca", "puño (una taza)", "puños").uno(140, x(160, 1.4, 38.1, 0.3)).a(l, MANO);
        n(CEREALES, "Plátano maduro frito", "puño (una taza)", "puños").uno(169, x(236, 1.4, 40.8, 7.5)).a(l, MANO);
        n(CEREALES, "Quinua", "puño (una taza)", "puños").uno(185, x(120, 4.4, 21.3, 1.9)).crudo(3.1).a(l, MANO);
        n(CEREALES, "Choclo (maíz dulce)", "choclo", "choclos").formas(CUANTA, TRES, new double[]{89, 103, 118}, 1).uno(0, x(96, 3.4, 21, 1.5)).a(l, MANO);
        n(CEREALES, "Granola", "1/2 taza", "medias tazas").uno(61, x(489, 13.7, 53.9, 24.3)).a(l, MANO);
        n(CEREALES, "Galletas de arroz", "galleta", "galletas").uno(9, x(387, 8.2, 81.5, 2.8)).a(l, PIEZA);
        // Legumbres
        n(LEGUMBRES, "Frijoles", "puño (una taza)", "puños").uno(172, x(132, 8.9, 23.7, 0.5)).crudo(2.6).a(l, MANO);
        n(LEGUMBRES, "Lentejas", "puño (una taza)", "puños").uno(198, x(116, 9, 20.1, 0.4)).crudo(2.9).a(l, MANO);
        n(LEGUMBRES, "Garbanzos", "puño (una taza)", "puños").uno(164, x(164, 8.9, 27.4, 2.6)).crudo(2.3).a(l, MANO);
        n(LEGUMBRES, "Hummus", "cucharada", "cucharadas").uno(15, x(237, 7.8, 15, 17.8)).a(l, MANO);
        // Lácteos
        n(LACTEOS, "Leche entera", "vaso", "vasos").uno(245, x(61, 3.2, 4.8, 3.3)).a(l, PIEZA);
        n(LACTEOS, "Leche descremada", "vaso", "vasos").uno(245, x(34, 3.4, 5, 0.1)).a(l, PIEZA);
        n(LACTEOS, "Yogur natural", "pote", "potes").uno(170, x(61, 3.5, 4.7, 3.3)).a(l, PIEZA);
        n(LACTEOS, "Yogur griego sin grasa", "pote", "potes").uno(170, x(59, 10.2, 3.6, 0.4)).a(l, PIEZA);
        n(LACTEOS, "Queso fresco", "tajada", "tajadas").uno(30, x(299, 18.1, 3, 23.8)).a(l, MANO);
        n(LACTEOS, "Queso cheddar", "lámina", "láminas").uno(21, x(410, 24.2, 2.1, 33.8)).a(l, PIEZA);
        n(LACTEOS, "Queso cottage", "1/2 taza", "medias tazas").uno(113, x(81, 10.4, 4.8, 2.3)).a(l, PIEZA);
        // Frutas
        l.add(ensaladaDeFrutas());
        n(FRUTAS, "Mandarina", "mandarina", "mandarinas").formas(CUANTA, TRES_A, new double[]{76, 88, 120}, 1).uno(0, x(53, 0.8, 13.3, 0.3)).a(l, PIEZA);
        n(FRUTAS, "Plátano", "plátano", "plátanos").formas(CUANTA, TRES, new double[]{101, 118, 136}, 1).uno(0, x(89, 1.1, 22.8, 0.3)).a(l, PIEZA);
        n(FRUTAS, "Manzana", "manzana", "manzanas").formas(CUANTA, TRES_A, new double[]{157, 172, 200}, 1).uno(0, x(57, 0.3, 13.7, 0.1)).a(l, PIEZA);
        n(FRUTAS, "Naranja", "naranja", "naranjas").formas(CUANTA, TRES_A, new double[]{96, 131, 184}, 1).uno(0, x(47, 0.9, 11.8, 0.1)).a(l, PIEZA);
        n(FRUTAS, "Fresas", "puño (una taza)", "puños").uno(150, x(32, 0.7, 7.7, 0.3)).a(l, MANO);
        n(FRUTAS, "Papaya", "puño (una taza)", "puños").uno(145, x(43, 0.5, 10.8, 0.3)).a(l, MANO);
        n(FRUTAS, "Piña", "puño (una taza)", "puños").uno(165, x(50, 0.5, 13.1, 0.1)).a(l, MANO);
        n(FRUTAS, "Mango", "puño (una taza)", "puños").uno(165, x(60, 0.8, 15, 0.4)).a(l, MANO);
        n(FRUTAS, "Uvas", "puño (una taza)", "puños").uno(151, x(69, 0.7, 18.1, 0.2)).a(l, MANO);
        n(FRUTAS, "Sandía", "puño (una taza)", "puños").uno(152, x(30, 0.6, 7.6, 0.2)).a(l, MANO);
        n(FRUTAS, "Pera", "pera", "peras").formas(CUANTA, TRES_A, new double[]{148, 178, 230}, 1).uno(0, x(57, 0.4, 15.2, 0.1)).a(l, PIEZA);
        n(FRUTAS, "Arándanos", "puño (una taza)", "puños").uno(148, x(57, 0.7, 14.5, 0.3)).a(l, MANO);
        // Verduras: lo que pesa en calorías es el aceite (una cucharada son 119 kcal)
        n(ENSALADAS, "Ensalada verde", "plato", "platos").uno(150, null)
                .modos("¿Con aderezo?", "Sin aceite", x(17, 1.1, 3.4, 0.2), "Con una cucharada de aceite", x(97, 1.1, 3.4, 9.2)).a(l, MANO);
        n(VERDURAS, "Brócoli", "puño (una taza)", "puños").uno(156, x(35, 2.4, 7.2, 0.4)).a(l, MANO);
        n(VERDURAS, "Tomate", "tomate", "tomates").formas(CUANTA, TRES, new double[]{91, 123, 182}, 1).uno(0, x(18, 0.9, 3.9, 0.2)).a(l, PIEZA);
        n(VERDURAS, "Zanahoria", "zanahoria", "zanahorias").formas(CUANTA, TRES_A, new double[]{50, 61, 72}, 1).uno(0, x(41, 0.9, 9.6, 0.2)).a(l, PIEZA);
        n(VERDURAS, "Espinaca", "puño (una taza cocida)", "puños").uno(180, x(23, 3, 3.8, 0.3)).a(l, MANO);
        n(VERDURAS, "Pepino", "puño (una taza)", "puños").uno(104, x(15, 0.7, 3.6, 0.1)).a(l, MANO);
        n(VERDURAS, "Zapallo", "puño (una taza)", "puños").uno(205, x(30, 0.8, 7.7, 0.1)).a(l, RECETA);
        n(VERDURAS, "Verduras salteadas", "puño (una taza)", "puños").uno(150, null)
                .modos("¿Cuánto aceite?", "Una cucharadita", x(87, 2.8, 12.7, 3.2), "Una cucharada", x(139, 2.8, 12.7, 9.1)).a(l, MANO);
        // Grasas y frutos secos
        n(GRASAS, "Palta", "media palta", "mitades").uno(68, x(160, 2, 8.5, 14.7)).a(l, MANO);
        n(GRASAS, "Aceite de oliva", "cucharada", "cucharadas").uno(13.5, x(884, 0, 0, 100)).a(l, PIEZA);
        n(GRASAS, "Mantequilla de maní", "cucharada (un pulgar)", "cucharadas").uno(16, x(591, 25.7, 18.8, 50.8)).a(l, MANO);
        n(GRASAS, "Almendras", "puñado", "puñados").uno(28, x(579, 21.2, 21.6, 49.9)).a(l, MANO);
        n(GRASAS, "Nueces", "puñado", "puñados").uno(28, x(654, 15.2, 13.7, 65.2)).a(l, MANO);
        n(GRASAS, "Maní tostado", "puñado", "puñados").uno(28, x(587, 24.4, 21.3, 49.7)).a(l, MANO);
        n(GRASAS, "Mantequilla", "cucharadita", "cucharaditas").uno(5, x(717, 0.9, 0.1, 81.1)).a(l, PIEZA);
        n(GRASAS, "Semillas de chía", "cucharada", "cucharadas").uno(12, x(486, 16.5, 42.1, 30.7)).a(l, PIEZA);
        // Bebidas: lo que pesa es el azúcar (una cucharadita son 16 kcal)
        n(BEBIDAS, "Café negro", "taza", "tazas").uno(240, null)
                .modos("¿Con azúcar?", "Sin azúcar", x(1, 0.1, 0, 0), "1 cucharadita", x(8, 0.1, 1.7, 0), "2 cucharaditas", x(14, 0.1, 3.3, 0)).a(l, PIEZA);
        n(BEBIDAS, "Café con leche", "taza", "tazas").uno(240, null)
                .modos("¿Con azúcar?", "Sin azúcar", x(31, 1.6, 2.4, 1.6), "1 cucharadita", x(38, 1.6, 4.1, 1.6), "2 cucharaditas", x(44, 1.6, 5.7, 1.6)).a(l, MANO);
        n(BEBIDAS, "Jugo de naranja natural", "vaso", "vasos").uno(250, x(45, 0.7, 10.4, 0.2)).a(l, PIEZA);
        n(BEBIDAS, "Gaseosa", "envase", "envases").formas("¿Cuánta?", new String[]{"Vaso", "Lata", "Botella personal"}, new double[]{250, 355, 500}, 1)
                .modos("¿Cuál?", "Normal", x(42, 0, 10.4, 0), "Sin azúcar", x(0, 0, 0, 0)).a(l, PIEZA);
        n(BEBIDAS, "Batido de proteína con leche", "vaso", "vasos").uno(280, x(92, 11.1, 4.9, 3)).a(l, MANO);
        n(BEBIDAS, "Bebida isotónica", "botella", "botellas").uno(500, x(26, 0, 6.4, 0)).a(l, PIEZA);
        n(BEBIDAS, "Cerveza", "envase", "envases").formas("¿Cuánta?", new String[]{"Vaso", "Lata", "Botella grande"}, new double[]{250, 355, 620}, 1).uno(0, x(43, 0.5, 3.6, 0)).a(l, PIEZA);
        // Platos y snacks
        n(PERUANOS, "Arroz con pollo", "plato", "platos").formas(CUANTA, new String[]{"Una taza", "Plato mediano", "Plato grande"}, new double[]{141, 282, 420}, 1).uno(0, x(174, 12, 20, 5.1)).a(l, RECETA);
        n(PLATOS, "Sándwich de pollo", "sándwich", "sándwiches").uno(200, null)
                .modos("¿Qué pollo?", "A la plancha", x(182, 17.3, 16.8, 4.6), "Apanado", x(250, 16.3, 20.9, 11.2)).a(l, RECETA);
        n(PLATOS, "Empanada de carne", "empanada", "empanadas").formas(CUANTA, TRES_A, new double[]{60, 89, 150}, 1).uno(0, x(335, 11.3, 31.2, 18.4)).a(l, RECETA);
        n(PLATOS, "Pizza", "tajada", "tajadas").formas(CUANTA, TRES_A, new double[]{81, 107, 150}, 1)
                .modos("¿De qué?", "Queso", x(268, 10.4, 29, 12.3), "Pepperoni o carne", x(274, 14.4, 24.7, 13.1)).a(l, 0.2);
        l.add(hamburguesa());
        n(PLATOS, "Papas fritas", "porción", "porciones").formas(CUANTA, TRES_A, new double[]{71, 117, 154}, 1).uno(0, x(312, 3.4, 41.4, 14.7)).a(l, MANO);
        n(PLATOS, "Barra de proteína", "barra", "barras").uno(55, x(412, 30.3, 38.4, 15.2)).a(l, 0.2);
        n(PLATOS, "Chocolate", "barra pequeña", "barras").uno(44, x(535, 7.7, 59.4, 29.7)).a(l, PIEZA);
        n(PLATOS, "Galletas dulces", "galleta", "galletas").uno(10, x(467, 6.1, 68.9, 18.8)).a(l, MANO);
        n(PLATOS, "Helado", "bola", "bolas").uno(66, x(207, 3.5, 23.6, 11)).a(l, MANO);
        l.addAll(Desayunos.todos());
        n(PLATOS, "Gelatina", "vaso", "vasos").formas(CUANTA, new String[]{"Vaso chico", "Vaso mediano", "Vaso grande"}, new double[]{120, 200, 300}, 1)
                .modos("¿Con azúcar?", "Normal", x(60, 1.2, 14.2, 0), "Light, sin azúcar", x(20, 0.8, 4.2, 0)).a(l, MANO);
        l.addAll(Ensaladas.todas());
        l.addAll(Sopas.todas());
        l.addAll(PlatosPeruanos.todos(polloAsado()));
        TODOS = Collections.unmodifiableList(l);
    }

    /**
     * Pollo asado o a la brasa, sin hueso. El USDA mide el ave chica (medio pollo, unos 300 g de carne) y la de rosticería,
     * bastante más grande: la mediana es el punto medio y los tamaños, los extremos.
     */
    private static Alimento polloAsado() {
        // {con piel, sin piel}
        Variante[] pechuga = {v(135, 184, 27.5, 0, 8.2), v(119, 137, 28, 0, 2.8)}, ala = {v(43, 266, 24.3, 0, 18.8), v(27, 197, 27.7, 0, 9.5)};
        Variante[] muslo = {v(78, 233, 22.9, 0, 15.7), v(66, 196, 24.1, 0, 11.1)}, pierna = {v(60, 215, 26.9, 0, 12), v(51, 172, 27.7, 0, 6.8)};
        return pollo("Pollo asado", pechuga, ala, muslo, pierna, "¿Con piel?", List.of("Con piel", "Sin piel"));
    }

    private static Alimento polloFrito() {
        Variante[] pechuga = {v(131, 222, 31.8, 1.6, 8.9), v(115, 187, 33.4, 0.5, 4.7)}, ala = {v(43, 321, 26.1, 2.4, 22.2), v(27, 211, 30.5, 0, 9.2)};
        Variante[] muslo = {v(83, 262, 26.8, 3.2, 15), v(70, 218, 28.2, 1.2, 10.3)}, pierna = {v(65, 245, 27, 1.6, 13.7), v(56, 195, 28.6, 0, 8.1)};
        return pollo("Pollo frito", pechuga, ala, muslo, pierna, "¿Con piel?", List.of("Con piel", "Sin piel"));
    }

    private static Alimento pollo(String nombre, Variante[] pechuga, Variante[] ala, Variante[] muslo, Variante[] pierna, String pregunta, List<String> modos) {
        List<Variante> cuartoPierna = new ArrayList<>(), cuartoPecho = new ArrayList<>(), noSe = new ArrayList<>(), medio = new ArrayList<>();
        double duda = 0;
        for (int m = 0; m < 2; m++) {
            Variante a = muslo[m].mas(pierna[m]), b = pechuga[m].mas(ala[m]);
            cuartoPierna.add(a);
            cuartoPecho.add(b);
            noSe.add(a.medio(b));
            medio.add(a.mas(b));
            duda = Math.max(duda, Math.max(distancia(a.total().kcal(), b.total().kcal()), distancia(a.total().proteina(), b.total().proteina())));
        }
        List<Forma> formas = List.of(new Forma("1/4 de pierna", cuartoPierna, 0), new Forma("1/4 de pecho", cuartoPecho, 0),
                new Forma("1/4, no sé cuál", noSe, duda), new Forma("Pechuga", List.of(pechuga), 0), new Forma("Muslo", List.of(muslo), 0),
                new Forma("Pierna", List.of(pierna), 0), new Forma("Ala", List.of(ala), 0), new Forma("1/2 pollo", medio, 0));
        return new Alimento(nombre, PROTEINAS, new Alimento.Unidad("pieza", "piezas"), "¿Qué parte?", formas, 0, pregunta, modos,
                "¿Qué tamaño de pollo?", List.of(new Tamano("Chico", 0.75), new Tamano("Mediano", 1), new Tamano("Grande", 1.25)), 1, 0.12, 0);
    }

    /** Promedio de papaya, piña, mango, plátano, uvas, manzana y sandía. Lo que se le echa encima suma gramos, no solo calorías. */
    private static Alimento ensaladaDeFrutas() {
        Nutrientes fruta = x(57, 0.6, 14.4, 0.2);
        Variante yogur = v(60, 61, 3.5, 4.7, 3.3), miel = v(21, 304, 0.3, 82.4, 0);
        List<Forma> formas = new ArrayList<>();
        String[] nombres = {"Vaso chico", "Plato mediano", "Plato grande"};
        double[] pesos = {120, 180, 300};
        for (int i = 0; i < 3; i++) {
            Variante sola = new Variante(pesos[i], fruta);
            formas.add(new Forma(nombres[i], List.of(sola, sola.mas(yogur), sola.mas(yogur).mas(miel)), 0));
        }
        return new Alimento("Ensalada de frutas", FRUTAS, new Alimento.Unidad("porción", "porciones"), CUANTA, formas, 1,
                "¿Con qué?", List.of("Sola", "Con yogur", "Con yogur y miel"), "", List.of(), 0, MANO, 0);
    }

    /** Lo que se aparta del punto medio cada extremo. */
    private static double distancia(double a, double b) { return Math.abs(a - b) / (a + b); }

    private static Alimento hamburguesa() {
        List<Forma> formas = List.of(new Forma("Simple, chica", List.of(v(97, 263, 13.3, 29.6, 10.2)), 0),
                new Forma("Grande con todo", List.of(v(247, 226, 11.3, 17.3, 12.4)), 0),
                new Forma("Doble con todo", List.of(v(374, 252, 13.9, 13.7, 15.7)), 0));
        return new Alimento("Hamburguesa", PLATOS, new Alimento.Unidad("hamburguesa", "hamburguesas"), "¿Cuál?", formas, 1,
                "", List.of(""), "", List.of(), 0, 0.2, 0);
    }

    private static Nutrientes x(double kcal, double proteina, double carbos, double grasa) { return new Nutrientes(kcal, proteina, carbos, grasa); }

    private static Variante v(double gramos, double kcal, double proteina, double carbos, double grasa) {
        return new Variante(gramos, x(kcal, proteina, carbos, grasa));
    }

    private static Nuevo n(Categoria c, String nombre, String una, String varias) { return new Nuevo(c, nombre, new Alimento.Unidad(una, varias)); }

    /** Arma un alimento cuyas formas solo cambian el peso y cuyos modos solo cambian la composición. */
    private static final class Nuevo {
        private final Categoria categoria;
        private final String nombre;
        private final Alimento.Unidad unidad;
        private String preguntaForma = "", preguntaModo = "";
        private String[] formas = {""};
        private double[] gramos = {0};
        private int inicial;
        private final List<String> modos = new ArrayList<>();
        private final List<Nutrientes> por100 = new ArrayList<>();
        private double rendimiento;

        Nuevo(Categoria categoria, String nombre, Alimento.Unidad unidad) {
            this.categoria = categoria;
            this.nombre = nombre;
            this.unidad = unidad;
        }

        Nuevo formas(String pregunta, String[] nombres, double[] pesos, int marcada) {
            preguntaForma = pregunta;
            formas = nombres;
            gramos = pesos;
            inicial = marcada;
            return this;
        }

        /** Un solo peso (0 si ya hay formas) y una sola composición (null si vienen modos). */
        Nuevo uno(double peso, Nutrientes composicion) {
            if (peso > 0) gramos = new double[]{peso};
            if (composicion != null) {
                modos.add("");
                por100.add(composicion);
            }
            return this;
        }

        Nuevo modos(String pregunta, Object... nombreYComposicion) {
            preguntaModo = pregunta;
            for (int i = 0; i < nombreYComposicion.length; i += 2) {
                modos.add((String) nombreYComposicion[i]);
                por100.add((Nutrientes) nombreYComposicion[i + 1]);
            }
            return this;
        }

        Nuevo crudo(double cocidoPorGramo) {
            rendimiento = cocidoPorGramo;
            return this;
        }

        void a(List<Alimento> lista, double margen) {
            List<Forma> hechas = new ArrayList<>();
            for (int i = 0; i < formas.length; i++) {
                double peso = gramos[i];
                hechas.add(new Forma(formas[i], por100.stream().map(c -> new Variante(peso, c)).toList(), 0));
            }
            lista.add(new Alimento(nombre, categoria, unidad, preguntaForma, hechas, inicial, preguntaModo, modos, "", List.of(), 0, margen, rendimiento));
        }
    }

    public static List<Alimento> todos() { return TODOS; }

    private static final List<String> SNACKS = List.of("Ensalada de frutas", "Plátano", "Manzana", "Mandarina", "Naranja", "Fresas", "Uvas", "Papaya",
            "Piña", "Mango", "Sandía", "Pera", "Arándanos", "Yogur natural", "Yogur griego sin grasa", "Almendras", "Nueces", "Maní tostado",
            "Barra de proteína", "Batido de proteína con leche", "Granola", "Galletas de arroz", "Queso fresco", "Huevo", "Gelatina");

    /** Lo que se suele comer entre comidas: primero la fruta. */
    public static List<Alimento> snacks() { return SNACKS.stream().map(s -> conNombre(s).orElseThrow()).toList(); }

    public static List<Alimento> de(Categoria categoria) {
        return TODOS.stream().filter(a -> a.categoria() == categoria).toList();
    }

    /** Por partes del nombre, sin importar tildes ni mayúsculas: «pollo pech» encuentra la pechuga. Primero el nombre más corto; al final, los que coinciden por una opción. */
    public static List<Alimento> buscar(String texto) {
        String[] palabras = Catalogo.plano(texto).split("\\s+");
        boolean varias = palabras.length > 1;
        List<Alimento> encontrados = new ArrayList<>(), porOpcion = new ArrayList<>();
        for (Buscable b : Indice.BUSCABLES) {
            if (tiene(b.nombre, palabras)) encontrados.add(b.alimento);
            else if (varias && tiene(b.conOpciones, palabras)) porOpcion.add(b.alimento);
        }
        encontrados.addAll(porOpcion);
        return encontrados;
    }

    /** Un alimento con su texto ya preparado, para no quitar tildes a todo el catálogo con cada letra. */
    private record Buscable(Alimento alimento, String nombre, String conOpciones) { }

    private static boolean tiene(String donde, String[] palabras) {
        for (String p : palabras) if (!donde.contains(p) && !(palabras.length > 1 && VACIAS.contains(p))) return false;
        return true;
    }

    /** Se prepara una sola vez, la primera que se necesita. */
    private static final class Indice {
        static final Map<String, Alimento> POR_NOMBRE = new HashMap<>();
        static final List<Buscable> BUSCABLES = new ArrayList<>();

        static {
            for (Alimento a : TODOS) {
                POR_NOMBRE.putIfAbsent(Catalogo.plano(a.nombre()), a);
                String nombre = Catalogo.plano(a.nombre() + " " + TAMBIEN.getOrDefault(a.nombre(), ""));
                BUSCABLES.add(new Buscable(a, nombre, conOpciones(a, nombre)));
            }
            BUSCABLES.sort(Comparator.comparingInt(b -> b.alimento.nombre().length()));
        }

        /** «adobo de pollo», «caldo sin papa»: en los platos eso es una opción y no está en el nombre. */
        private static String conOpciones(Alimento a, String nombre) {
            if (a.categoria() != PERUANOS && a.categoria() != SOPAS) return nombre;
            StringBuilder t = new StringBuilder(nombre).append(' ').append(String.join(" ", a.modos()));
            if (a.categoria() == SOPAS) for (Forma f : a.formas()) t.append(' ').append(f.nombre());
            return Catalogo.plano(t.toString());
        }
    }

    public static Optional<Alimento> conNombre(String nombre) {
        String plano = Catalogo.plano(nombre);
        String antes = ANTES.get(plano);
        return Optional.ofNullable(Indice.POR_NOMBRE.get(antes == null ? plano : Catalogo.plano(antes)));
    }
}
