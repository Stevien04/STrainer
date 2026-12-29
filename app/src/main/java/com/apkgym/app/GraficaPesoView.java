package com.apkgym.app;

import android.animation.ValueAnimator;
import android.content.Context;
import android.content.res.TypedArray;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffXfermode;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.util.AttributeSet;
import android.util.TypedValue;
import android.view.View;
import android.view.animation.PathInterpolator;
import androidx.annotation.Nullable;
import androidx.core.graphics.ColorUtils;
import java.util.List;
import java.util.stream.Collectors;

/** Línea de los últimos registros, de borde a borde, con sus etiquetas debajo. */
public class GraficaPesoView extends View {
    private final float dp = getResources().getDisplayMetrics().density;
    private final Paint linea = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint relleno = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint bordes = new Paint();
    private final Paint punto = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint valor = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint etiqueta = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path curva = new Path();
    private final Path area = new Path();
    private final int colorLinea;
    private final int colorHoy;

    private List<Double> valores = List.of();
    private List<String> etiquetas = List.of();
    private float ultimoX, ultimoY;
    /** De 0 a 1: la línea, luego el relleno y al final el punto de hoy. */
    private float dibujado = 1;

    public GraficaPesoView(Context contexto, @Nullable AttributeSet atributos) {
        super(contexto, atributos);
        TypedArray a = contexto.obtainStyledAttributes(atributos, R.styleable.GraficaPesoView);
        colorLinea = a.getColor(R.styleable.GraficaPesoView_colorLinea, Color.BLACK);
        colorHoy = a.getColor(R.styleable.GraficaPesoView_colorHoy, Color.BLACK);
        valor.setColor(a.getColor(R.styleable.GraficaPesoView_colorValor, Color.BLACK));
        etiqueta.setColor(a.getColor(R.styleable.GraficaPesoView_colorEtiqueta, Color.BLACK));
        a.recycle();

        linea.setStyle(Paint.Style.STROKE);
        linea.setStrokeWidth(3 * dp);
        linea.setStrokeCap(Paint.Cap.ROUND);
        linea.setStrokeJoin(Paint.Join.ROUND);
        linea.setColor(colorLinea);
        bordes.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.DST_IN));
        preparar(valor, 14, Typeface.create("sans-serif-medium", Typeface.NORMAL));
        preparar(etiqueta, 12, Typeface.DEFAULT);
    }

    private void preparar(Paint texto, int sp, Typeface letra) {
        texto.setTextSize(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, sp, getResources().getDisplayMetrics()));
        texto.setTextAlign(Paint.Align.CENTER);
        texto.setTypeface(letra);
    }

    void mostrar(List<Double> valores, List<String> etiquetas) {
        this.valores = valores;
        this.etiquetas = etiquetas;
        setContentDescription(getResources().getString(R.string.grafica_descripcion,
                valores.stream().map(Formato::decimal).collect(Collectors.joining(", "))));
        trazar();
        invalidate();
    }

    void dibujarse() {
        ValueAnimator a = ValueAnimator.ofFloat(0, 1).setDuration(600);
        a.setInterpolator(new PathInterpolator(0.77f, 0, 0.175f, 1));
        a.addUpdateListener(x -> { dibujado = (float) x.getAnimatedValue(); invalidate(); });
        a.start();
    }

    @Override protected void onMeasure(int ancho, int alto) {
        setMeasuredDimension(MeasureSpec.getSize(ancho), Math.round(104 * dp + etiqueta.getFontSpacing()));
    }

    @Override protected void onSizeChanged(int w, int h, int antesW, int antesH) { trazar(); }

    /** Curva monótona: no inventa picos entre registros. */
    private void trazar() {
        curva.reset();
        area.reset();
        int n = valores.size();
        if (n == 0 || getWidth() == 0) return;

        double min = valores.stream().mapToDouble(v -> v).min().getAsDouble();
        double rango = valores.stream().mapToDouble(v -> v).max().getAsDouble() - min;
        float paso = getWidth() / (float) n;
        float[] x = new float[n], y = new float[n], pendiente = new float[n];
        for (int i = 0; i < n; i++) {
            x[i] = (i + 0.5f) * paso;
            y[i] = dp * (float) (rango == 0 ? 56 : 78 - (valores.get(i) - min) / rango * 50);
        }
        for (int i = 0; i < n && n > 1; i++) {
            float a = (i > 0 ? y[i] - y[i - 1] : y[1] - y[0]) / paso;
            float b = i < n - 1 ? (y[i + 1] - y[i]) / paso : a;
            pendiente[i] = a * b > 0 ? 2 * a * b / (a + b) : 0;
        }
        curva.moveTo(x[0], y[0]);
        area.moveTo(0, y[0]);
        area.lineTo(x[0], y[0]);
        float t = paso / 3;
        for (int i = 1; i < n; i++) {
            float ay = y[i - 1] + pendiente[i - 1] * t, by = y[i] - pendiente[i] * t;
            curva.cubicTo(x[i - 1] + t, ay, x[i] - t, by, x[i], y[i]);
            area.cubicTo(x[i - 1] + t, ay, x[i] - t, by, x[i], y[i]);
        }
        ultimoX = x[n - 1];
        ultimoY = y[n - 1];
        float base = 104 * dp;
        area.lineTo(getWidth(), ultimoY);
        area.lineTo(getWidth(), base);
        area.lineTo(0, base);
        area.close();
        relleno.setShader(new LinearGradient(0, 28 * dp, 0, base, ColorUtils.setAlphaComponent(colorLinea, 115),
                ColorUtils.setAlphaComponent(colorLinea, 0), Shader.TileMode.CLAMP));
        bordes.setShader(new LinearGradient(0, 0, getWidth(), 0,
                new int[] {Color.TRANSPARENT, Color.BLACK, Color.BLACK, Color.TRANSPARENT},
                new float[] {0, .09f, .92f, 1}, Shader.TileMode.CLAMP));
    }

    @Override protected void onDraw(Canvas lienzo) {
        int n = valores.size();
        if (n == 0) return;

        // El relleno se desvanece en los extremos.
        int capa = lienzo.saveLayerAlpha(0, 0, getWidth(), getHeight(), Math.round(255 * tramo(.45f)));
        lienzo.drawPath(area, relleno);
        lienzo.drawRect(0, 0, getWidth(), getHeight(), bordes);
        lienzo.restoreToCount(capa);

        lienzo.save();
        lienzo.clipRect(0, 0, getWidth() * dibujado, getHeight());
        if (n > 1) lienzo.drawPath(curva, linea);
        lienzo.restore();

        float hoy = tramo(.9f);
        punto.setColor(ColorUtils.setAlphaComponent(colorHoy, Math.round(61 * hoy)));
        lienzo.drawCircle(ultimoX, ultimoY, 13 * dp * (.5f + .5f * hoy), punto);
        punto.setColor(ColorUtils.setAlphaComponent(colorHoy, Math.round(255 * hoy)));
        lienzo.drawCircle(ultimoX, ultimoY, 6 * dp, punto);
        valor.setAlpha(Math.round(255 * hoy));
        lienzo.drawText(Formato.decimal(valores.get(n - 1)), ultimoX, ultimoY - 20 * dp, valor);

        float paso = getWidth() / (float) n;
        float pie = getHeight() - etiqueta.getFontMetrics().descent;
        for (int i = 0; i < n; i++) lienzo.drawText(etiquetas.get(i), (i + .5f) * paso, pie, etiqueta);
    }

    /** Cuánto se ha completado, de 0 a 1, lo que empieza en ese momento y acaba con la línea. */
    private float tramo(float desde) { return Math.min(1, Math.max(0, (dibujado - desde) / (1 - desde))); }
}
