package com.apkgym.app;

import android.app.UiModeManager;
import android.content.Context;
import android.content.SharedPreferences;
import android.os.Build;
import androidx.appcompat.app.AppCompatDelegate;

/**
 * Los colores que eligió la persona. Gym nocturno son los recursos "night"; el modo oscuro del teléfono no decide.
 * Es un detalle de pantalla: por eso vive aquí y no en el dominio.
 */
final class Apariencia {
    enum Tema { CELESTE, NOCTURNO }

    private static final String TEMA = "tema";

    private Apariencia() {}

    static Tema elegida(Context contexto) {
        return Tema.NOCTURNO.name().equals(ajustes(contexto).getString(TEMA, null)) ? Tema.NOCTURNO : Tema.CELESTE;
    }

    static void elegir(Context contexto, Tema tema) {
        ajustes(contexto).edit().putString(TEMA, tema.name()).apply();
        aplicar(contexto);
    }

    /** Las pantallas abiertas se vuelven a crear solas con los colores nuevos. */
    static void aplicar(Context contexto) {
        boolean oscuro = elegida(contexto) == Tema.NOCTURNO;
        if (Build.VERSION.SDK_INT >= 31) {
            // Android lo recuerda: también la pantalla de arranque sale con el color elegido.
            contexto.getSystemService(UiModeManager.class)
                    .setApplicationNightMode(oscuro ? UiModeManager.MODE_NIGHT_YES : UiModeManager.MODE_NIGHT_NO);
        } else {
            AppCompatDelegate.setDefaultNightMode(oscuro ? AppCompatDelegate.MODE_NIGHT_YES : AppCompatDelegate.MODE_NIGHT_NO);
        }
    }

    private static SharedPreferences ajustes(Context contexto) {
        return contexto.getSharedPreferences("apariencia", Context.MODE_PRIVATE);
    }
}
