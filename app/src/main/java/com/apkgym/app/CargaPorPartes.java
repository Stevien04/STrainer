package com.apkgym.app;

import android.view.View;
import com.google.android.material.progressindicator.LinearProgressIndicator;
import java.util.ArrayDeque;
import java.util.List;

/**
 * Arma una pantalla paso a paso mientras avanza su barra de carga, y al final la enseña.
 * Hace un paso por vuelta del hilo principal: así la pantalla sigue moviéndose mientras tanto.
 */
final class CargaPorPartes {
    private final LinearProgressIndicator barra;
    private final View contenido;
    private final ArrayDeque<Runnable> pasos = new ArrayDeque<>();
    private int total;
    private boolean lista;

    CargaPorPartes(LinearProgressIndicator barra, View contenido) {
        this.barra = barra;
        this.contenido = contenido;
    }

    /** Verdadero cuando ya se enseñó: desde ahí los cambios se dibujan directamente. */
    boolean lista() { return lista; }

    /** Si había una carga a medias, la reemplaza. El primer paso tiene que vaciar lo que otros llenan. */
    void empezar(List<Runnable> nuevos) {
        boolean enMarcha = !pasos.isEmpty();
        pasos.clear();
        pasos.addAll(nuevos);
        total = nuevos.size();
        if (!enMarcha) barra.post(this::siguiente);
    }

    void cancelar() { pasos.clear(); }

    private void siguiente() {
        if (pasos.isEmpty()) return;
        pasos.remove().run();
        barra.setProgressCompat(100 * (total - pasos.size()) / total, false);
        if (!pasos.isEmpty()) {
            barra.post(this::siguiente);
            return;
        }
        lista = true;
        barra.setVisibility(View.INVISIBLE);
        contenido.setAlpha(0);
        contenido.setVisibility(View.VISIBLE);
        contenido.animate().alpha(1).setDuration(160);
    }
}
