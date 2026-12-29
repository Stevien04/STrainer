package com.apkgym.app;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.util.AttributeSet;
import android.view.View;
import android.view.animation.PathInterpolator;
import androidx.annotation.Nullable;

/** Barra delgada hacia la meta con un marcador en la posición actual. */
public class BarraMetaView extends View {
    private final Paint pintura = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final float dp = getResources().getDisplayMetrics().density;
    private float avance;
    private float dibujado = 1;

    public BarraMetaView(Context contexto, @Nullable AttributeSet atributos) { super(contexto, atributos); }

    void mostrar(double nuevo) {
        avance = (float) nuevo;
        invalidate();
    }

    void dibujarse() {
        ValueAnimator a = ValueAnimator.ofFloat(0, 1).setDuration(600);
        a.setInterpolator(new PathInterpolator(0.77f, 0, 0.175f, 1));
        a.addUpdateListener(x -> { dibujado = (float) x.getAnimatedValue(); invalidate(); });
        a.start();
    }

    @Override protected void onMeasure(int ancho, int alto) {
        setMeasuredDimension(MeasureSpec.getSize(ancho), Math.round(14 * dp));
    }

    @Override protected void onDraw(Canvas lienzo) {
        float medio = getHeight() / 2f, r = 3 * dp, marcador = 7 * dp;
        float x = getWidth() * avance * dibujado;
        pintura.setColor(getContext().getColor(R.color.peso_pista));
        lienzo.drawRoundRect(0, medio - r, getWidth(), medio + r, r, r, pintura);
        pintura.setColor(getContext().getColor(R.color.peso_linea));
        lienzo.drawRoundRect(0, medio - r, x, medio + r, r, r, pintura);
        pintura.setColor(getContext().getColor(R.color.sobre_peso));
        lienzo.drawCircle(Math.min(getWidth() - marcador, Math.max(marcador, x)), medio, marcador, pintura);
    }
}
