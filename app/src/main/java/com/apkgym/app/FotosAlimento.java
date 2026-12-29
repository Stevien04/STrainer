package com.apkgym.app;

import android.content.Context;
import androidx.annotation.Nullable;
import com.apkgym.domain.Catalogo;
import com.apkgym.domain.CatalogoAlimentos;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

/**
 * Las fotos de los alimentos, de Wikimedia Commons, guardadas en assets/alimentos con licencias libres.
 * El autor y la licencia de cada una están en creditos.tsv y hay que mostrarlos junto a la foto.
 */
final class FotosAlimento {
    private FotosAlimento() { }

    static final String CARPETA = "alimentos/";
    private static Map<String, String> creditos;

    /** «Café con leche» → «cafe_con_leche». Los nombres antiguos usan la foto del actual. */
    static String clave(String alimento) {
        String nombre = CatalogoAlimentos.conNombre(alimento).map(a -> a.nombre()).orElse(alimento);
        return Catalogo.plano(nombre).replaceAll("[^a-z0-9]+", "_").replaceAll("^_|_$", "");
    }

    static String ruta(String alimento) { return CARPETA + clave(alimento) + ".webp"; }

    /** «Autor · CC BY-SA 4.0», o null si no hay foto. */
    @Nullable static synchronized String credito(Context contexto, String alimento) {
        if (creditos == null) {
            Map<String, String> leidos = new HashMap<>();
            try (BufferedReader r = new BufferedReader(new InputStreamReader(contexto.getAssets().open(CARPETA + "creditos.tsv"), StandardCharsets.UTF_8))) {
                for (String l; (l = r.readLine()) != null; ) {
                    String[] c = l.split("\t");
                    if (c.length >= 3) leidos.put(c[0], c[1] + " · " + c[2]);
                }
            } catch (IOException e) { /* sin fotos: se ve la lista sin ellas */ }
            creditos = leidos;
        }
        return creditos.get(clave(alimento));
    }
}
