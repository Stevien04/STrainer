package com.apkgym.app;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PointF;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.View;
import android.view.animation.LinearInterpolator;
import androidx.annotation.Nullable;

/** Una figura que corre o nada en bucle, para los ejercicios sin foto. Vista de lado, avanza hacia la derecha. */
public class SimulacionView extends View {
    public enum Movimiento { CORRER, CROL, ESPALDA, BRAZA, MARIPOSA, COMBINADOS, PATADA, PULL_BUOY }

    /** El dibujo vive en un lienzo de 200 × 120 unidades. */
    private static final float ANCHO = 200, ALTO = 120, AGUA = 56, SUELO = 112;
    private static final Movimiento[] ORDEN_COMBINADOS = {Movimiento.MARIPOSA, Movimiento.ESPALDA, Movimiento.BRAZA, Movimiento.CROL};

    private final Paint cerca = trazo(getContext().getColor(R.color.cian_profundo), 8), lejos = trazo(getContext().getColor(R.color.musculo_secundario), 8), cabeza = relleno(getContext().getColor(R.color.cian_profundo)),
            agua = relleno(0x5512A9C9), ola = trazo(0xFF12A9C9, 1.6f), suelo = trazo(getContext().getColor(R.color.suelo), 2),
            tabla = relleno(0xFFDFA02F), letra = relleno(getContext().getColor(R.color.tinta_suave));
    private Movimiento movimiento = Movimiento.CORRER;
    @Nullable private ValueAnimator reloj;
    /** Ciclos completos desde que empezó; la parte decimal es la fase del ciclo. */
    private float tiempo = 0.3f;

    public SimulacionView(Context contexto, @Nullable AttributeSet atributos) {
        super(contexto, atributos);
        letra.setTextSize(8);
        letra.setTextAlign(Paint.Align.CENTER);
    }

    private static Paint trazo(int color, float ancho) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setColor(color);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(ancho);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeJoin(Paint.Join.ROUND);
        return p;
    }

    private static Paint relleno(int color) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setColor(color);
        return p;
    }

    /** La animación de un ejercicio del catálogo, si tiene. */
    @Nullable static Movimiento para(String ejercicio) {
        switch (ejercicio) {
            case "Cinta de correr":
            case "Correr al aire libre": return Movimiento.CORRER;
            case "Crol": return Movimiento.CROL;
            case "Nado de espalda": return Movimiento.ESPALDA;
            case "Braza": return Movimiento.BRAZA;
            case "Mariposa": return Movimiento.MARIPOSA;
            case "Estilos combinados": return Movimiento.COMBINADOS;
            case "Patada con tabla": return Movimiento.PATADA;
            case "Brazada con pull buoy": return Movimiento.PULL_BUOY;
            default: return null;
        }
    }

    public void mostrar(Movimiento m) {
        movimiento = m;
        invalidate();
    }

    /** Duración de un ciclo: la zancada es rápida, la brazada más lenta. */
    private long ciclo() {
        switch (movimiento) {
            case CORRER: return 700;
            case PATADA: return 900;
            case BRAZA: return 1600;
            default: return 1400;
        }
    }

    @Override protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        // Con las animaciones del sistema apagadas queda quieta en una postura clara.
        if (!ValueAnimator.areAnimatorsEnabled()) return;
        reloj = ValueAnimator.ofFloat(0, 1000);
        reloj.setDuration(ciclo() * 1000);
        reloj.setInterpolator(new LinearInterpolator()); // movimiento constante
        reloj.setRepeatCount(ValueAnimator.INFINITE);
        reloj.addUpdateListener(a -> {
            tiempo = (float) a.getAnimatedValue();
            invalidate();
        });
        reloj.start();
    }

    @Override protected void onDetachedFromWindow() {
        if (reloj != null) reloj.cancel();
        reloj = null;
        super.onDetachedFromWindow();
    }

    /* ---------- Geometría: ángulos en grados, 0 = derecha, 90 = abajo ---------- */

    private static PointF polar(PointF desde, float grados, float largo) {
        double r = Math.toRadians(grados);
        return new PointF(desde.x + (float) Math.cos(r) * largo, desde.y + (float) Math.sin(r) * largo);
    }

    /** Codo o rodilla entre dos puntos con dos segmentos iguales; hacia = 1 dobla hacia abajo-derecha del trazo. */
    private static PointF articulacion(PointF a, PointF b, float largo, int hacia) {
        float dx = b.x - a.x, dy = b.y - a.y, d = (float) Math.hypot(dx, dy);
        float mitad = Math.min(d, largo * 2) / 2;
        float alto = (float) Math.sqrt(Math.max(0, largo * largo - mitad * mitad));
        float mx = a.x + dx / 2, my = a.y + dy / 2;
        if (d == 0) return new PointF(mx, my + largo);
        return new PointF(mx - dy / d * alto * hacia, my + dx / d * alto * hacia);
    }

    private static void linea(Canvas c, Paint p, PointF... puntos) {
        Path camino = new Path();
        camino.moveTo(puntos[0].x, puntos[0].y);
        for (int i = 1; i < puntos.length; i++) camino.lineTo(puntos[i].x, puntos[i].y);
        c.drawPath(camino, p);
    }

    private static double sen(float fase) { return Math.sin(fase * 2 * Math.PI); }

    private static double cos(float fase) { return Math.cos(fase * 2 * Math.PI); }

    /* ---------- Dibujo ---------- */

    @Override protected void onDraw(Canvas lienzo) {
        float escala = Math.min(getWidth() / ANCHO, getHeight() / ALTO);
        lienzo.save();
        lienzo.translate((getWidth() - ANCHO * escala) / 2, (getHeight() - ALTO * escala) / 2);
        lienzo.scale(escala, escala);
        float fase = tiempo - (float) Math.floor(tiempo);
        Movimiento actual = movimiento;
        if (movimiento == Movimiento.COMBINADOS) {
            actual = ORDEN_COMBINADOS[(int) (tiempo / 2) % ORDEN_COMBINADOS.length]; // dos ciclos por estilo
            lienzo.drawText(getContext().getString(nombre(actual)), ANCHO / 2, ALTO - 4, letra);
        }
        if (actual == Movimiento.CORRER) correr(lienzo, fase); else nadar(lienzo, actual, fase);
        lienzo.restore();
    }

    private static int nombre(Movimiento m) {
        switch (m) {
            case MARIPOSA: return R.string.mariposa;
            case ESPALDA: return R.string.espalda_estilo;
            case BRAZA: return R.string.braza;
            default: return R.string.crol;
        }
    }

    private void correr(Canvas c, float fase) {
        // El suelo corre hacia atrás.
        float corrido = (tiempo * 40) % 20;
        for (float x = -corrido; x < ANCHO; x += 20) c.drawLine(x, SUELO + 3, x + 9, SUELO + 3, suelo);
        PointF cadera = new PointF(100, 60 - 3 * (float) Math.abs(cos(fase)));
        PointF hombro = polar(cadera, -78, 32);
        // Primero el lado de atrás, más claro.
        pierna(c, cadera, fase + 0.5f, lejos);
        brazo(c, hombro, fase + 0.5f, lejos);
        linea(c, cerca, cadera, hombro);
        c.drawCircle(polar(hombro, -78, 12).x, polar(hombro, -78, 12).y, 8, cabeza);
        pierna(c, cadera, fase, cerca);
        brazo(c, hombro, fase, cerca);
    }

    private static void pierna(Canvas c, PointF cadera, float fase, Paint p) {
        float muslo = 90 - 32 * (float) sen(fase);
        // La rodilla se dobla al traer la pierna adelante, no al apoyar.
        float flexion = 10 + 85 * (float) Math.pow(Math.max(0, cos(fase)), 1.5);
        PointF rodilla = polar(cadera, muslo, 25);
        PointF tobillo = polar(rodilla, muslo + flexion, 25);
        linea(c, p, cadera, rodilla, tobillo, polar(tobillo, muslo + flexion - 90, 7));
    }

    private static void brazo(Canvas c, PointF hombro, float fase, Paint p) {
        float brazo = 90 + 38 * (float) sen(fase);
        PointF codo = polar(hombro, brazo, 16);
        linea(c, p, hombro, codo, polar(codo, brazo - 80, 15));
    }

    private void nadar(Canvas c, Movimiento m, float fase) {
        float ondula = m == Movimiento.MARIPOSA ? 4 * (float) sen(fase) : 0;
        PointF cadera = new PointF(78, AGUA + 5 + ondula), hombro = new PointF(122, AGUA + 3 - ondula);
        PointF cabezaCentro = new PointF(135, AGUA - (m == Movimiento.ESPALDA ? 3 : 1) - ondula);
        float largoBrazo = 32;

        // Brazos: en crol y espalda giran en molino, alternados; en mariposa, juntos.
        switch (m) {
            case BRAZA: braza(c, hombro, cadera, fase); break;
            case PATADA: {
                PointF mano = polar(hombro, -4, largoBrazo);
                linea(c, lejos, hombro, polar(hombro, -2, largoBrazo));
                linea(c, cerca, hombro, mano);
                c.drawRoundRect(new RectF(mano.x - 2, AGUA - 4, mano.x + 22, AGUA + 1), 2, 2, tabla);
                break;
            }
            default: {
                float giro = fase * 360;
                boolean juntos = m == Movimiento.MARIPOSA;
                linea(c, lejos, hombro, polar(hombro, giro + (juntos ? 6 : 180), largoBrazo));
                linea(c, cerca, hombro, polar(hombro, giro, largoBrazo));
            }
        }
        // Piernas: patada alternada, de delfín en mariposa y quietas con pull buoy.
        if (m != Movimiento.BRAZA) {
            float amplitud = m == Movimiento.PULL_BUOY ? 0 : m == Movimiento.MARIPOSA ? 16 : 9;
            float velocidad = m == Movimiento.MARIPOSA ? 2 : 3;
            float a = 180 + amplitud * (float) sen(fase * velocidad + (m == Movimiento.MARIPOSA ? 0.25f : 0));
            float b = 180 + amplitud * (float) sen(fase * velocidad + (m == Movimiento.MARIPOSA ? 0.25f : 0.5f));
            for (int lado = 0; lado < 2; lado++) {
                float angulo = lado == 0 ? b : a;
                PointF rodilla = polar(cadera, angulo, 24), pie = polar(rodilla, angulo + (angulo > 180 ? 8 : -8), 24);
                linea(c, lado == 0 ? lejos : cerca, cadera, rodilla, pie);
            }
            if (m == Movimiento.PULL_BUOY) c.drawOval(new RectF(cadera.x - 26, cadera.y - 5, cadera.x - 12, cadera.y + 5), tabla);
        }
        linea(c, cerca, cadera, hombro);
        c.drawCircle(cabezaCentro.x, cabezaCentro.y, 8, cabeza);

        // El agua va encima: lo que está debajo se ve teñido.
        c.drawRect(0, AGUA, ANCHO, ALTO, agua);
        Path olas = new Path();
        float corrido = (tiempo * 30) % 24;
        olas.moveTo(-corrido, AGUA);
        for (float x = -corrido; x < ANCHO + 24; x += 12) olas.rQuadTo(3, (x / 12) % 2 == 0 ? -2.5f : 2.5f, 6, 0);
        c.drawPath(olas, ola);
    }

    /** Las manos abren y vuelven al pecho; luego las piernas patean como rana mientras los brazos se estiran. */
    private void braza(Canvas c, PointF hombro, PointF cadera, float fase) {
        float tiron = (float) Math.max(0, sen(fase));                // brazos: primera mitad
        float patada = (float) Math.max(0, sen(fase + 0.5f));       // piernas: segunda mitad
        for (int lado = 0; lado < 2; lado++) {
            Paint p = lado == 0 ? lejos : cerca;
            PointF mano = new PointF(hombro.x + 32 - 26 * tiron, hombro.y + 2 + (lado == 0 ? 12 : 16) * tiron);
            linea(c, p, hombro, articulacion(hombro, mano, 16.5f, 1), mano);
            PointF pie = new PointF(cadera.x - 48 + 26 * patada, cadera.y + 2 - 4 * patada + lado * 2);
            linea(c, p, cadera, articulacion(cadera, pie, 24.5f, -1), pie);
        }
    }
}
