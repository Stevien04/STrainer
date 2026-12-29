package com.apkgym.app;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.util.AttributeSet;
import android.util.TypedValue;
import android.view.View;
import androidx.annotation.Nullable;

/** Escala de IMC de 15 a 40 con los cuatro estados y un marcador. */
public class EscalaImcView extends View {
    private static final float[] LIMITES = {15, 18.5f, 25, 30, 40};
    private static final int[] COLORES = {R.color.imc_bajo, R.color.imc_saludable, R.color.imc_sobrepeso, R.color.imc_obesidad};

    private final float dp = getResources().getDisplayMetrics().density;
    private final Paint pintura = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint texto = new Paint(Paint.ANTI_ALIAS_FLAG);
    private float imc = 15;

    public EscalaImcView(Context contexto, @Nullable AttributeSet atributos) {
        super(contexto, atributos);
        texto.setColor(contexto.getColor(R.color.tinta_suave));
        texto.setTextAlign(Paint.Align.CENTER);
        texto.setTextSize(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, 12, getResources().getDisplayMetrics()));
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
    }

    void mostrar(double valor) {
        imc = (float) Math.min(40, Math.max(15, valor));
        invalidate();
    }

    @Override protected void onMeasure(int ancho, int alto) {
        setMeasuredDimension(MeasureSpec.getSize(ancho), Math.round(24 * dp + texto.getFontSpacing()));
    }

    private float x(float valor) { return (valor - 15) / 25 * getWidth(); }

    @Override protected void onDraw(Canvas lienzo) {
        float medio = 9 * dp, r = 4 * dp;
        for (int i = 0; i < COLORES.length; i++) {
            pintura.setColor(getContext().getColor(COLORES[i]));
            lienzo.drawRoundRect(x(LIMITES[i]) + (i > 0 ? dp : 0), medio - r,
                    x(LIMITES[i + 1]) - (i < COLORES.length - 1 ? dp : 0), medio + r, dp, dp, pintura);
            if (i > 0) lienzo.drawText(Formato.corto(LIMITES[i]), x(LIMITES[i]), getHeight() - texto.getFontMetrics().descent, texto);
        }
        float centro = Math.min(getWidth() - medio, Math.max(medio, x(imc)));
        circulo(lienzo, centro, medio, 9, R.color.tinta);
        circulo(lienzo, centro, medio, 7.5f, R.color.superficie);
        circulo(lienzo, centro, medio, 4, R.color.tinta);
    }

    private void circulo(Canvas lienzo, float x, float y, float radio, int color) {
        pintura.setColor(getContext().getColor(color));
        lienzo.drawCircle(x, y, radio * dp, pintura);
    }
}
