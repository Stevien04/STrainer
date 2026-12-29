package com.apkgym.domain;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Un alimento del catálogo y lo que hay que preguntar para estimarlo bien.
 *
 * @param preguntaForma  vacía si solo hay una forma
 * @param formas         parte, corte o tamaño; al menos una
 * @param preguntaModo   vacía si solo hay un modo
 * @param modos          piel, cocción, aderezo…; al menos uno
 * @param tamanos        tamaño del animal entero; vacía si no aplica
 * @param margen         cuánto varía a ojo, aunque se elija bien
 * @param rendimiento    gramos cocidos que salen de 1 g crudo; 0 si no aplica
 */
public record Alimento(String nombre, CatalogoAlimentos.Categoria categoria, Unidad unidad,
                       String preguntaForma, List<Forma> formas, int formaInicial,
                       String preguntaModo, List<String> modos,
                       String preguntaTamano, List<Tamano> tamanos, int tamanoInicial,
                       double margen, double rendimiento) {
    /** Con balanza queda la variación propia del alimento, no la del ojo. */
    static final double MARGEN_BALANZA = 0.05;
    /** Desde aquí depende de la receta o la marca. */
    static final double MARGEN_ESTIMADO = 0.2;

    /** Cómo se cuenta: puño, puños. */
    public record Unidad(String una, String varias) { }

    public record Tamano(String nombre, double factor) { }

    /** Gramos de una unidad y su composición por cada 100 g. */
    public record Variante(double gramos, Nutrientes por100) {
        Nutrientes total() { return por100.por(gramos / 100); }

        /** Las dos piezas juntas. */
        Variante mas(Variante otra) {
            double g = gramos + otra.gramos;
            return new Variante(g, total().mas(otra.total()).por(100 / g));
        }

        /** El punto medio cuando no se sabe cuál de las dos es. */
        Variante medio(Variante otra) {
            double g = (gramos + otra.gramos) / 2;
            return new Variante(g, total().mas(otra.total()).por(50 / g));
        }
    }

    /**
     * @param porModo     una variante por cada modo del alimento
     * @param margenExtra lo que se suma por no saber cuál es; 0 si está claro
     */
    public record Forma(String nombre, List<Variante> porModo, double margenExtra) {
        public Forma { porModo = List.copyOf(porModo); }
    }

    public Alimento {
        Objects.requireNonNull(categoria);
        formas = List.copyOf(formas);
        modos = List.copyOf(modos);
        tamanos = List.copyOf(tamanos);
        for (Forma f : formas) if (f.porModo().size() != modos.size()) throw new IllegalArgumentException(nombre + ": faltan modos en " + f.nombre());
        if (formaInicial >= formas.size() || !tamanos.isEmpty() && tamanoInicial >= tamanos.size()) throw new IllegalArgumentException(nombre + ": opción inicial");
    }

    public Eleccion inicial() { return new Eleccion(formaInicial, 0, tamanoInicial, 1, 0, false); }

    /** Falso si la elección se guardó con opciones que el catálogo ya no tiene. */
    public boolean admite(Eleccion e) {
        return e.forma() < formas.size() && e.modo() < modos.size() && (tamanos.isEmpty() || e.tamano() < tamanos.size())
                && (!e.crudo() || rendimiento > 0);
    }

    public Medida medir(Eleccion e) {
        if (!admite(e)) throw new IllegalArgumentException(nombre + ": opción que no existe");
        Forma forma = formas.get(e.forma());
        Variante v = forma.porModo().get(e.modo());
        if (e.conBalanza()) {
            double cocido = e.crudo() ? e.gramos() * rendimiento : e.gramos();
            List<String> partes = new ArrayList<>();
            if (formaCambiaComposicion()) partes.add(forma.nombre());
            if (modos.size() > 1) partes.add(modos.get(e.modo()));
            partes.add(Math.round(e.gramos()) + " g" + (e.crudo() ? " en crudo" : ""));
            double fijo = estimado() ? margen - 0.05 : MARGEN_BALANZA;
            return new Medida(unir(partes), cocido, v.por100().por(cocido / 100), fijo + (formaCambiaComposicion() ? forma.margenExtra() : 0));
        }
        double factor = tamanos.isEmpty() ? 1 : tamanos.get(e.tamano()).factor();
        double una = v.gramos() * factor;
        List<String> partes = new ArrayList<>();
        if (formas.size() > 1) partes.add(forma.nombre());
        else if (tamanos.isEmpty()) partes.add(unidad.una()); // el tamaño ya dice qué es: «plato mediano»
        if (modos.size() > 1) partes.add(modos.get(e.modo()));
        if (!tamanos.isEmpty()) partes.add(tamanos.get(e.tamano()).nombre());
        double gramos = una * e.cantidad();
        return new Medida(unir(partes) + " (" + Math.round(una) + (categoria == CatalogoAlimentos.Categoria.BEBIDAS ? " ml)" : " g)"),
                gramos, v.por100().por(gramos / 100), margen + forma.margenExtra());
    }

    /** Con balanza solo hace falta preguntar la forma si cambia lo que trae cada gramo. */
    public boolean formaCambiaComposicion() {
        for (int m = 0; m < modos.size(); m++) {
            Nutrientes primera = formas.get(0).porModo().get(m).por100();
            for (Forma f : formas) if (Math.abs(f.porModo().get(m).por100().kcal() - primera.kcal()) > 0.5) return true;
        }
        return false;
    }

    /** Depende de la receta o la marca. */
    public boolean estimado() { return margen >= MARGEN_ESTIMADO; }

    /** Lo que se marca al abrirlo, para la lista. */
    public String porcion() { return medir(inicial()).descripcion(); }

    public Nutrientes nutrientes() { return medir(inicial()).nutrientes(); }

    private static String unir(List<String> partes) {
        StringBuilder t = new StringBuilder(partes.get(0));
        for (int i = 1; i < partes.size(); i++) t.append(", ").append(partes.get(i).substring(0, 1).toLowerCase()).append(partes.get(i).substring(1));
        return t.substring(0, 1).toUpperCase() + t.substring(1);
    }
}
