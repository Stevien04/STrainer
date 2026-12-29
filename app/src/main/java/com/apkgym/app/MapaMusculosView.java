package com.apkgym.app;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.View;
import androidx.annotation.ColorRes;
import androidx.annotation.Nullable;
import com.apkgym.domain.Musculo;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Dos figuras, de frente y de espalda, con los músculos que trabaja un ejercicio. */
public class MapaMusculosView extends View {
    /** Cada figura mide 100 × 216 unidades; entre las dos hay un hueco. */
    private static final float ANCHO = 100, ALTO = 216, HUECO = 20, TEXTO = 16;

    private final Path cuerpo = new Path();
    private final Map<Musculo, Path> frente = new EnumMap<>(Musculo.class), espalda = new EnumMap<>(Musculo.class);
    private final Paint base = pintura(R.color.cuerpo), reposo = pintura(R.color.musculo_reposo),
            principal = pintura(R.color.cian_profundo), secundario = pintura(R.color.musculo_secundario), letra = pintura(R.color.tinta_suave);
    private Set<Musculo> principales = EnumSet.noneOf(Musculo.class), secundarios = EnumSet.noneOf(Musculo.class);

    public MapaMusculosView(Context contexto, @Nullable AttributeSet atributos) {
        super(contexto, atributos);
        letra.setTextAlign(Paint.Align.CENTER);
        letra.setTextSize(9);
        armarCuerpo();
        armarFrente();
        armarEspalda();
    }

    private Paint pintura(@ColorRes int color) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setColor(getContext().getColor(color));
        return p;
    }

    public void mostrar(Set<Musculo> principales, Set<Musculo> secundarios) {
        this.principales = principales;
        this.secundarios = secundarios;
        invalidate();
    }

    /* ---------- Formas, en unidades de una figura; las de un lado se reflejan en x = 50 ---------- */

    private static void ovalo(Path p, float cx, float cy, float rx, float ry) {
        p.addOval(new RectF(cx - rx, cy - ry, cx + rx, cy + ry), Path.Direction.CW);
        p.addOval(new RectF(100 - cx - rx, cy - ry, 100 - cx + rx, cy + ry), Path.Direction.CW);
    }

    private static void caja(Path p, float l, float t, float r, float b, float radio, boolean doble) {
        p.addRoundRect(new RectF(l, t, r, b), radio, radio, Path.Direction.CW);
        if (doble) p.addRoundRect(new RectF(100 - r, t, 100 - l, b), radio, radio, Path.Direction.CW);
    }

    /** Un polígono con curvas suaves y su reflejo. */
    private static void forma(Path p, float[] puntos) {
        for (int lado = 0; lado < 2; lado++) {
            for (int i = 0; i < puntos.length; i += 2) {
                float x = lado == 0 ? puntos[i] : 100 - puntos[i], y = puntos[i + 1];
                if (i == 0) p.moveTo(x, y); else p.lineTo(x, y);
            }
            p.close();
        }
    }

    private void armarCuerpo() {
        cuerpo.addCircle(50, 14, 10, Path.Direction.CW);
        caja(cuerpo, 45, 22, 55, 34, 3, false);
        caja(cuerpo, 29, 32, 71, 104, 12, false);
        caja(cuerpo, 32, 94, 68, 120, 9, false);
        caja(cuerpo, 16, 36, 30, 76, 7, true);
        caja(cuerpo, 12, 72, 25, 108, 6, true);
        ovalo(cuerpo, 18, 113, 5, 6);
        caja(cuerpo, 32, 110, 49.5f, 166, 8, true);
        caja(cuerpo, 34.5f, 160, 47.5f, 204, 6, true);
        caja(cuerpo, 32, 200, 47, 210, 4, true);
    }

    private Path nueva(Map<Musculo, Path> mapa, Musculo m) {
        Path p = new Path();
        mapa.put(m, p);
        return p;
    }

    private void armarFrente() {
        ovalo(nueva(frente, Musculo.DELTOIDES), 24, 42, 7, 8);
        forma(nueva(frente, Musculo.PECTORAL), new float[]{49, 38, 35, 38, 31, 46, 34, 56, 42, 61, 49, 58});
        ovalo(nueva(frente, Musculo.BICEPS), 23, 61, 5, 11);
        ovalo(nueva(frente, Musculo.ANTEBRAZO), 18.5f, 90, 5, 13);
        caja(nueva(frente, Musculo.ABDOMINAL), 43, 63, 57, 100, 5, false);
        ovalo(nueva(frente, Musculo.OBLICUOS), 37, 81, 4, 14);
        ovalo(nueva(frente, Musculo.CUADRICEPS), 41, 137, 7, 22);
        ovalo(nueva(frente, Musculo.GEMELOS), 41, 181, 4.5f, 14);
    }

    private void armarEspalda() {
        forma(nueva(espalda, Musculo.TRAPECIO), new float[]{50, 25, 37, 38, 50, 64});
        ovalo(nueva(espalda, Musculo.DELTOIDES), 24, 42, 7, 8);
        forma(nueva(espalda, Musculo.DORSAL), new float[]{38, 45, 32, 58, 36, 78, 48, 92, 48, 66});
        ovalo(nueva(espalda, Musculo.TRICEPS), 23, 61, 5, 11);
        ovalo(nueva(espalda, Musculo.ANTEBRAZO), 18.5f, 90, 5, 13);
        caja(nueva(espalda, Musculo.LUMBAR), 44, 82, 56, 100, 4, false);
        ovalo(nueva(espalda, Musculo.GLUTEO), 41.5f, 110, 8, 9);
        ovalo(nueva(espalda, Musculo.ISQUIOS), 41, 142, 7, 19);
        ovalo(nueva(espalda, Musculo.GEMELOS), 41, 179, 5.5f, 14);
    }

    /* ---------- Dibujo ---------- */

    @Override protected void onDraw(Canvas lienzo) {
        float anchoTotal = ANCHO * 2 + HUECO, altoTotal = ALTO + TEXTO;
        float escala = Math.min(getWidth() / anchoTotal, getHeight() / altoTotal);
        lienzo.save();
        lienzo.translate((getWidth() - anchoTotal * escala) / 2, (getHeight() - altoTotal * escala) / 2);
        lienzo.scale(escala, escala);
        figura(lienzo, frente, getContext().getString(R.string.de_frente));
        lienzo.translate(ANCHO + HUECO, 0);
        figura(lienzo, espalda, getContext().getString(R.string.de_espalda));
        lienzo.restore();
    }

    private void figura(Canvas lienzo, Map<Musculo, Path> musculos, String nombre) {
        lienzo.drawPath(cuerpo, base);
        // Primero los que descansan, para que los activos queden encima.
        List<Map.Entry<Musculo, Path>> orden = new ArrayList<>(musculos.entrySet());
        orden.sort((a, b) -> Integer.compare(nivel(a.getKey()), nivel(b.getKey())));
        for (Map.Entry<Musculo, Path> e : orden) {
            int n = nivel(e.getKey());
            lienzo.drawPath(e.getValue(), n == 2 ? principal : n == 1 ? secundario : reposo);
        }
        lienzo.drawText(nombre, 50, ALTO + TEXTO - 3, letra);
    }

    private int nivel(Musculo m) { return principales.contains(m) ? 2 : secundarios.contains(m) ? 1 : 0; }
}
