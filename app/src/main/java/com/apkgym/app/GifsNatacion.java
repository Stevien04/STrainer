package com.apkgym.app;

import android.content.Context;
import android.graphics.ImageDecoder;
import android.graphics.drawable.Drawable;
import android.os.Build;
import androidx.annotation.Nullable;
import java.io.IOException;
import java.util.List;

/**
 * Animaciones 3D de cada estilo, de Wikimedia Commons (autor fxqf, CC BY-SA), guardadas en assets/natacion.
 * Ver assets/natacion/LEEME.txt. Hay que mostrar siempre el crédito junto a la animación.
 */
final class GifsNatacion {
    private GifsNatacion() { }

    /** Un GIF y la licencia que se muestra en el crédito. */
    record Gif(String archivo, String licencia) { }

    private static final Gif CROL = new Gif("crol.gif", "CC BY-SA 4.0"), ESPALDA = new Gif("espalda.gif", "CC BY-SA 3.0"),
            BRAZA = new Gif("braza.gif", "CC BY-SA 4.0"), MARIPOSA = new Gif("mariposa.gif", "CC BY-SA 4.0");

    /** Los GIF de un ejercicio, en orden; los estilos combinados los turnan como en la prueba. */
    static List<Gif> de(String ejercicio) {
        switch (ejercicio) {
            case "Crol": return List.of(CROL);
            case "Nado de espalda": return List.of(ESPALDA);
            case "Braza": return List.of(BRAZA);
            case "Mariposa": return List.of(MARIPOSA);
            case "Estilos combinados": return List.of(MARIPOSA, ESPALDA, BRAZA, CROL);
            default: return List.of();
        }
    }

    /** Animado desde Android 9; antes, null y se usa la figura propia. */
    @Nullable static Drawable cargar(Context contexto, Gif gif) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return null;
        try {
            return ImageDecoder.decodeDrawable(ImageDecoder.createSource(contexto.getAssets(), "natacion/" + gif.archivo()));
        } catch (IOException e) {
            return null;
        }
    }
}
