package com.apkgym.app;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.util.LruCache;
import android.widget.ImageView;
import androidx.annotation.Nullable;
import java.io.IOException;
import java.io.InputStream;
import java.util.List;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;
import java.util.function.Supplier;

/** Fotos pequeñas para las listas: la posición inicial del ejercicio, el primer cuadro del GIF de natación o el alimento. */
final class Miniaturas {
    private Miniaturas() { }

    private static final LruCache<String, Bitmap> CACHE = new LruCache<>(100);
    private static final Executor HILO = Executors.newSingleThreadExecutor();

    /** Pone la miniatura cuando esté lista, sin bloquear la pantalla. La vista puede reciclarse mientras tanto. */
    static void cargar(Context contexto, String ejercicio, ImageView vista) { cargar(contexto, ejercicio, () -> rutaEjercicio(ejercicio), vista); }

    static void cargarAlimento(Context contexto, String alimento, ImageView vista) {
        String ruta = FotosAlimento.ruta(alimento);
        cargar(contexto, ruta, () -> ruta, vista);
    }

    private static void cargar(Context contexto, String clave, Supplier<String> ruta, ImageView vista) {
        vista.setTag(R.id.miniatura, clave);
        Bitmap guardada = CACHE.get(clave);
        if (guardada != null) {
            vista.setImageBitmap(guardada);
            return;
        }
        vista.setImageDrawable(null);
        Context app = contexto.getApplicationContext();
        HILO.execute(() -> {
            Bitmap b = leer(app, ruta.get());
            if (b == null) return;
            CACHE.put(clave, b);
            vista.post(() -> {
                if (clave.equals(vista.getTag(R.id.miniatura))) vista.setImageBitmap(b);
            });
        });
    }

    static boolean tiene(String ejercicio) {
        return FotosEjercicio.tiene(ejercicio) || !GifsNatacion.de(ejercicio).isEmpty();
    }

    @Nullable private static String rutaEjercicio(String ejercicio) {
        String ruta = FotosEjercicio.ruta(ejercicio, 0);
        if (ruta != null) return ruta;
        List<GifsNatacion.Gif> gifs = GifsNatacion.de(ejercicio);
        return gifs.isEmpty() ? null : "natacion/" + gifs.get(0).archivo();
    }

    @Nullable private static Bitmap leer(Context contexto, @Nullable String ruta) {
        if (ruta == null) return null;
        BitmapFactory.Options opciones = new BitmapFactory.Options();
        opciones.inSampleSize = ruta.startsWith("ejercicios/") ? 2 : 1; // 600 px → 300 px basta para 84 dp
        try (InputStream entrada = contexto.getAssets().open(ruta)) {
            return BitmapFactory.decodeStream(entrada, null, opciones);
        } catch (IOException e) {
            return null;
        }
    }
}
