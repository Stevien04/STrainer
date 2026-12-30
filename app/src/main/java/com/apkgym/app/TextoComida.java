package com.apkgym.app;

import androidx.annotation.StringRes;
import com.apkgym.domain.CatalogoAlimentos;
import com.apkgym.domain.Comida;
import com.apkgym.domain.Consumo;
import com.apkgym.domain.Eleccion;
import java.util.Locale;

/** Nombres y formatos de la comida para mostrar. */
final class TextoComida {
    private TextoComida() { }

    @StringRes static int nombre(Comida c) {
        switch (c) {
            case DESAYUNO: return R.string.desayuno;
            case ALMUERZO: return R.string.almuerzo;
            case CENA: return R.string.cena;
            case SNACK_MANANA: return R.string.snack_manana;
            default: return R.string.snack_tarde;
        }
    }

    @StringRes static int categoria(CatalogoAlimentos.Categoria c) {
        switch (c) {
            case PROTEINAS: return R.string.cat_proteinas;
            case CEREALES: return R.string.cat_cereales;
            case LEGUMBRES: return R.string.cat_legumbres;
            case LACTEOS: return R.string.cat_lacteos;
            case FRUTAS: return R.string.cat_frutas;
            case VERDURAS: return R.string.cat_verduras;
            case GRASAS: return R.string.cat_grasas;
            case BEBIDAS: return R.string.cat_bebidas;
            case DESAYUNOS: return R.string.cat_desayunos;
            case ENSALADAS: return R.string.cat_ensaladas;
            case PERUANOS: return R.string.cat_peruanos;
            case SOPAS: return R.string.cat_sopas;
            default: return R.string.cat_platos;
        }
    }

    /** «2 × Mediano, sancochado (44 g)»; una sola porción, o lo pesado, sin el número delante. */
    static String cuanto(android.content.Context c, Consumo x) {
        boolean pesado = x.eleccion().filter(Eleccion::conBalanza).isPresent();
        return pesado || x.porciones() == 1 ? x.porcion() : c.getString(R.string.consumo_cuanto, porciones(x.porciones()), x.porcion());
    }

    /** 2240,4 → «2.240» */
    static String kcal(double kcal) { return String.format(Formato.ES, "%,d", Math.round(kcal)); }

    /** 12,64 → «12,6»; 12,0 → «12» */
    static String gramos(double g) {
        String t = String.format(Formato.ES, "%.1f", g);
        return t.endsWith(",0") ? t.substring(0, t.length() - 2) : t;
    }

    /** Porciones con fracciones de cocina: 0,25 → «¼», 1,5 → «1½», 2 → «2». */
    static String porciones(double p) {
        int entero = (int) Math.floor(p + 1e-9);
        double resto = p - entero;
        String fraccion = Math.abs(resto - 0.25) < 0.01 ? "¼" : Math.abs(resto - 0.5) < 0.01 ? "½" : Math.abs(resto - 0.75) < 0.01 ? "¾" : "";
        if (fraccion.isEmpty() && resto > 0.01) return String.format(Locale.ROOT, "%.2f", p).replace('.', ',');
        return (entero == 0 && !fraccion.isEmpty() ? "" : String.valueOf(entero)) + fraccion;
    }

    /** Vasos de agua en litros: 6 vasos → «1,5 L». */
    static String agua(android.content.Context contexto, int vasos) {
        return contexto.getString(R.string.litros_valor, litros(vasos * com.apkgym.domain.MetaNutricion.ML_POR_VASO));
    }

    /** Litros con una coma decimal: 3250 ml → «3,25». */
    static String litros(int ml) {
        String t = String.format(Formato.ES, "%.2f", ml / 1000.0);
        return t.replaceAll(",?0+$", "");
    }
}
