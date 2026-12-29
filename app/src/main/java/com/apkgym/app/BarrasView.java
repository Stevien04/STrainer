package com.apkgym.app;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.DashPathEffect;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.util.TypedValue;
import android.view.View;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import java.util.List;

/** Barras simples con una línea de meta punteada. La última barra (hoy o esta semana) va más oscura. */
public class BarrasView extends View {
    private final float dp = getResources().getDisplayMetrics().density;
    private final Paint barra = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint vacia = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint meta = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint etiqueta = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rect = new RectF();
    private final int colorBarra, colorUltima, colorLogrado;

    private List<Double> valores = List.of();
    private List<String> etiquetas = List.of();
    private double valorMeta = Double.NaN;

    public BarrasView(Context contexto, @Nullable AttributeSet atributos) {
        super(contexto, atributos);
        colorBarra = ContextCompat.getColor(contexto, R.color.cian);
        colorUltima = ContextCompat.getColor(contexto, R.color.cian_profundo);
        colorLogrado = ContextCompat.getColor(contexto, R.color.imc_saludable);
        vacia.setColor(ContextCompat.getColor(contexto, R.color.pista));
        meta.setColor(ContextCompat.getColor(contexto, R.color.tinta_suave));
        meta.setStyle(Paint.Style.STROKE);
        meta.setStrokeWidth(1.5f * dp);
        meta.setPathEffect(new DashPathEffect(new float[] {4 * dp, 4 * dp}, 0));
        etiqueta.setColor(ContextCompat.getColor(contexto, R.color.tinta_suave));
        etiqueta.setTextAlign(Paint.Align.CENTER);
        etiqueta.setTextSize(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, 11, getResources().getDisplayMetrics()));
    }

    /** {@code metaValor} NaN para no dibujar meta. Una etiqueta vacía no se dibuja. */
    void mostrar(List<Double> valores, List<String> etiquetas, double metaValor, CharSequence descripcion) {
        this.valores = valores;
        this.etiquetas = etiquetas;
        this.valorMeta = metaValor;
        setContentDescription(descripcion);
        invalidate();
    }

    @Override protected void onMeasure(int ancho, int alto) {
        setMeasuredDimension(MeasureSpec.getSize(ancho), Math.round(120 * dp + etiqueta.getFontSpacing()));
    }

    @Override protected void onDraw(Canvas lienzo) {
        int n = valores.size();
        if (n == 0) return;
        float alto = 112 * dp, arriba = 8 * dp;
        double maximo = Double.isNaN(valorMeta) ? 0 : valorMeta * 1.15;
        for (double v : valores) maximo = Math.max(maximo, v);
        if (maximo <= 0) maximo = 1;

        float paso = getWidth() / (float) n;
        float ancho = Math.min(28 * dp, paso * (n > 40 ? 0.7f : 0.6f));
        float radio = Math.min(6 * dp, ancho / 2);
        for (int i = 0; i < n; i++) {
            float centro = (i + 0.5f) * paso;
            double v = valores.get(i);
            float h = (float) (v / maximo * (alto - arriba));
            if (v <= 0) {
                rect.set(centro - ancho / 2, alto - 3 * dp, centro + ancho / 2, alto);
                lienzo.drawRoundRect(rect, radio, radio, vacia);
            } else {
                boolean logrado = !Double.isNaN(valorMeta) && v >= valorMeta;
                barra.setColor(i == n - 1 ? colorUltima : logrado ? colorLogrado : colorBarra);
                rect.set(centro - ancho / 2, alto - Math.max(h, 3 * dp), centro + ancho / 2, alto);
                lienzo.drawRoundRect(rect, radio, radio, barra);
            }
            String e = i < etiquetas.size() ? etiquetas.get(i) : "";
            if (!e.isEmpty()) lienzo.drawText(e, centro, getHeight() - etiqueta.getFontMetrics().descent, etiqueta);
        }
        if (!Double.isNaN(valorMeta)) {
            float y = alto - (float) (valorMeta / maximo * (alto - arriba));
            lienzo.drawLine(0, y, getWidth(), y, meta);
        }
    }
}
