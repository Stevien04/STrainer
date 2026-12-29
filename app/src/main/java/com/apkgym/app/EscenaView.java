package com.apkgym.app;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Typeface;
import android.util.AttributeSet;
import android.view.View;
import android.view.animation.AnimationUtils;
import androidx.annotation.Nullable;

/** Los dibujos animados de la bienvenida. Responden a lo que la persona va escribiendo o eligiendo. */
public class EscenaView extends View {
    enum Escena { CORRER, SALUDO, BALANZA, MONTANA, SEMANA, LISTO }

    /** El dibujo vive en un lienzo de 360 × 220 unidades; los paisajes siguen hacia los lados. */
    private static final float ANCHO = 360, ALTO = 220, LADO = 600;
    private static final double KG_MINIMO = 30, KG_MAXIMO = 150;
    /** Qué días se encienden según cuántos se entrenan, dejando descanso en medio. */
    private static final int[][] SEMANAS = {{}, {}, {0, 3}, {0, 2, 4}, {0, 1, 3, 4}, {0, 1, 2, 3, 4}, {0, 1, 2, 3, 4, 5}};
    /** El camino hasta la cima. */
    private static final float[][] CAMINO = {{70, 200}, {128, 178}, {112, 150}, {166, 128}, {150, 102}, {188, 78}, {184, 52}};

    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path trazo = new Path();
    private final int principal = color(R.color.cian_profundo), sobre = color(R.color.sobre_principal), suave = color(R.color.nav_activo),
            lejos = color(R.color.musculo_reposo), sol = color(R.color.sol), tinta = color(R.color.tinta),
            tintaSuave = color(R.color.tinta_suave), borde = color(R.color.borde);

    private Escena escena = Escena.CORRER;
    private long inicio, anterior;
    private float segundos;
    private String letras = "";
    private double kg = Double.NaN;
    private int dias, minutos;
    private float metaCima = 0.06f;
    /** Valores que se acercan poco a poco a su destino. */
    private float aguja = 0.35f, cima = 0.06f, latido;
    private final float[] barras = new float[7];

    public EscenaView(Context contexto, @Nullable AttributeSet atributos) {
        super(contexto, atributos);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
    }

    private int color(int id) { return getContext().getColor(id); }

    void mostrar(Escena nueva) {
        escena = nueva;
        inicio = anterior = 0;
        invalidate();
    }

    void letras(String nuevas) {
        if (nuevas.equals(letras)) return;
        letras = nuevas;
        latido = 1;
        invalidate();
    }

    /** NaN si todavía no hay un peso. */
    void peso(double nuevo) { kg = nuevo; invalidate(); }

    /** Hasta dónde llega el camino, de 0 a 1. */
    void cima(float hasta) { metaCima = hasta; invalidate(); }

    void semana(int diasElegidos, int minutosElegidos) {
        dias = diasElegidos;
        minutos = minutosElegidos;
        invalidate();
    }

    @Override protected void onDraw(Canvas c) {
        // Con las animaciones del sistema apagadas, cada dibujo sale quieto y ya terminado.
        boolean animada = ValueAnimator.areAnimatorsEnabled();
        long ahora = AnimationUtils.currentAnimationTimeMillis();
        if (inicio == 0) inicio = anterior = ahora;
        segundos = animada ? (ahora - inicio) / 1000f : 10;
        float paso = animada ? 1 - (float) Math.exp(-(ahora - anterior) / 130f) : 1;
        anterior = ahora;

        float escala = Math.min(getWidth() / ANCHO, getHeight() / ALTO);
        c.save();
        c.translate((getWidth() - ANCHO * escala) / 2, getHeight() - ALTO * escala);
        c.scale(escala, escala);
        switch (escena) {
            case CORRER: correr(c); break;
            case SALUDO: saludo(c, paso); break;
            case BALANZA: balanza(c, paso); break;
            case MONTANA: montana(c, paso); break;
            case SEMANA: semana(c, paso); break;
            default: listo(c);
        }
        c.restore();
        if (animada) postInvalidateOnAnimation();
    }

    /* ---------- Escenas ---------- */

    private void correr(Canvas c) {
        float respira = 3 * (float) Math.sin(segundos * 1.4f);
        c.drawCircle(262, 66, 46 + respira, relleno(sol, 60));
        c.drawCircle(262, 66, 32, relleno(sol, 255));
        colinas(c, 128, 20, 78, segundos * 9, lejos);
        colinas(c, 166, 13, 52, segundos * 26, suave);
    }

    private void colinas(Canvas c, float altura, float alto, float ancho, float corrido, int color) {
        trazo.rewind();
        trazo.moveTo(-LADO, ALTO);
        for (float x = -LADO; x <= ANCHO + LADO; x += 8) {
            float d = (x + corrido) / ancho;
            trazo.lineTo(x, altura - alto * (float) (Math.sin(d) + 0.4 * Math.sin(d * 2.3 + 1)));
        }
        trazo.lineTo(ANCHO + LADO, ALTO);
        trazo.close();
        c.drawPath(trazo, relleno(color, 255));
    }

    private void saludo(Canvas c, float paso) {
        latido -= latido * paso;
        float x = ANCHO / 2, y = 112;
        for (int i = 0; i < 2; i++) {
            float radio = 74 + i * 26;
            c.drawCircle(x, y, radio, linea(borde, 70, 1.5f));
            for (int j = 0; j < 2 + i; j++) {
                double giro = segundos * (i == 0 ? 0.7 : -0.45) + j * 2 * Math.PI / (2 + i) + i;
                c.drawCircle(x + radio * (float) Math.cos(giro), y + radio * (float) Math.sin(giro), i == 0 ? 7 : 5,
                        relleno(j == 0 ? principal : lejos, 255));
            }
        }
        float radio = 52 + 5 * latido;
        c.drawCircle(x, y, radio, relleno(principal, 255));
        if (letras.isEmpty()) {
            c.drawCircle(x, y - 12, 13, relleno(sobre, 255));
            c.drawArc(x - 25, y + 7, x + 25, y + 51, 180, 180, true, relleno(sobre, 255));
        } else {
            texto(c, letras, x, y, 46, sobre);
        }
    }

    private void balanza(Canvas c, float paso) {
        boolean hay = !Double.isNaN(kg);
        float destino = hay ? (float) Math.min(1, Math.max(0, (kg - KG_MINIMO) / (KG_MAXIMO - KG_MINIMO)))
                : 0.35f + 0.12f * (float) Math.sin(segundos * 1.1);
        aguja += (destino - aguja) * paso;
        float x = ANCHO / 2, y = 158, r = 118;
        c.drawArc(x - r, y - r, x + r, y + r, 180, 180, false, linea(suave, 255, 16));
        c.drawArc(x - r, y - r, x + r, y + r, 180, 180 * aguja, false, linea(principal, hay ? 255 : 90, 16));
        for (int i = 0; i <= 12; i++) {
            double giro = Math.PI + Math.PI * i / 12;
            float desde = i % 3 == 0 ? 90 : 96, coseno = (float) Math.cos(giro), seno = (float) Math.sin(giro);
            c.drawLine(x + coseno * desde, y + seno * desde, x + coseno * 101, y + seno * 101, linea(borde, 255, 2));
        }
        double giro = Math.PI + Math.PI * aguja;
        float coseno = (float) Math.cos(giro), seno = (float) Math.sin(giro);
        c.drawLine(x + coseno * 46, y + seno * 46, x + coseno * 82, y + seno * 82, linea(tinta, 255, 5));
        texto(c, hay ? Formato.corto(kg) : "—", x, y - 12, 40, tinta);
        texto(c, "kg", x, y + 20, 16, tintaSuave);
    }

    private void montana(Canvas c, float paso) {
        cima += (metaCima - cima) * paso;
        monte(c, 292, 96, 130, lejos);
        monte(c, 62, 118, 110, lejos);
        monte(c, 184, 52, 168, suave);
        camino(1);
        c.drawPath(trazo, linea(borde, 110, 3));
        float[] punta = camino(cima);
        c.drawPath(trazo, linea(principal, 255, 5));
        c.drawCircle(punta[0], punta[1], 12 + 2 * (float) Math.sin(segundos * 3), relleno(principal, 70));
        c.drawCircle(punta[0], punta[1], 8, relleno(principal, 255));
        // La bandera ondea en la cima.
        c.drawLine(184, 52, 184, 14, linea(tinta, 255, 3));
        trazo.rewind();
        trazo.moveTo(185, 14);
        for (int i = 0; i <= 8; i++) trazo.lineTo(185 + i * 4, 14 + onda(i));
        for (int i = 8; i >= 0; i--) trazo.lineTo(185 + i * 4, 32 + onda(i));
        trazo.close();
        c.drawPath(trazo, relleno(principal, 255));
    }

    private float onda(int i) { return i / 8f * 3.5f * (float) Math.sin(segundos * 5 - i * 0.7); }

    private void monte(Canvas c, float x, float y, float medio, int color) {
        trazo.rewind();
        trazo.moveTo(x - medio, ALTO);
        trazo.lineTo(x - 7, y + 6);
        trazo.quadTo(x, y - 2, x + 7, y + 6);
        trazo.lineTo(x + medio, ALTO);
        trazo.close();
        c.drawPath(trazo, relleno(color, 255));
    }

    /** Deja en trazo la parte recorrida y devuelve dónde termina. */
    private float[] camino(float parte) {
        float total = 0;
        for (int i = 1; i < CAMINO.length; i++) total += tramo(i);
        float falta = total * Math.min(1, Math.max(0, parte));
        trazo.rewind();
        trazo.moveTo(CAMINO[0][0], CAMINO[0][1]);
        for (int i = 1; i < CAMINO.length; i++) {
            float t = Math.min(1, falta / tramo(i)), x = CAMINO[i - 1][0] + (CAMINO[i][0] - CAMINO[i - 1][0]) * t,
                    y = CAMINO[i - 1][1] + (CAMINO[i][1] - CAMINO[i - 1][1]) * t;
            trazo.lineTo(x, y);
            falta -= tramo(i);
            if (falta <= 0) return new float[]{x, y};
        }
        return CAMINO[CAMINO.length - 1];
    }

    private static float tramo(int i) {
        return (float) Math.hypot(CAMINO[i][0] - CAMINO[i - 1][0], CAMINO[i][1] - CAMINO[i - 1][1]);
    }

    private void semana(Canvas c, float paso) {
        float ancho = 26, separa = 42, primero = ANCHO / 2 - 3 * separa, abajo = 182;
        for (int i = 0; i < 7; i++) {
            boolean toca = false;
            for (int d : SEMANAS[dias]) toca |= d == i;
            float alto = toca ? 46 + (minutos == 0 ? 45 : minutos) : 26;
            // Cada día arranca un poco después que el anterior: se lee como una ola.
            barras[i] += (alto - barras[i]) * Math.min(1, paso * (1.1f - i * 0.09f));
            float x = primero + i * separa;
            c.drawRoundRect(x - ancho / 2, abajo - barras[i], x + ancho / 2, abajo, 13, 13, relleno(toca ? principal : lejos, 255));
            texto(c, String.valueOf("LMXJVSD".charAt(i)), x, abajo + 20, 15, toca ? tinta : tintaSuave);
        }
    }

    private void listo(Canvas c) {
        float x = ANCHO / 2, y = 112, entra = suave(segundos / 0.45f), marca = suave((segundos - 0.3f) / 0.4f), rayos = suave((segundos - 0.55f) / 0.5f);
        for (int i = 0; i < 12 && rayos > 0; i++) {
            double giro = i * Math.PI / 6;
            float coseno = (float) Math.cos(giro), seno = (float) Math.sin(giro), desde = 78 + 8 * rayos, hasta = desde + 16 * rayos;
            c.drawLine(x + coseno * desde, y + seno * desde, x + coseno * hasta, y + seno * hasta, linea(i % 2 == 0 ? principal : lejos, 255, 6));
        }
        c.drawCircle(x, y, 62 * (0.9f + 0.1f * entra), relleno(principal, Math.round(255 * entra)));
        if (marca <= 0) return;
        trazo.rewind();
        trazo.moveTo(x - 27, y + 2);
        float corta = Math.min(1, marca / 0.35f), larga = Math.max(0, (marca - 0.35f) / 0.65f);
        trazo.lineTo(x - 27 + 19 * corta, y + 2 + 19 * corta);
        if (larga > 0) trazo.lineTo(x - 8 + 36 * larga, y + 21 - 40 * larga);
        c.drawPath(trazo, linea(sobre, 255, 9));
    }

    /** De 0 a 1, rápido al principio. */
    private static float suave(float t) {
        float resto = 1 - Math.min(1, Math.max(0, t));
        return 1 - resto * resto * resto;
    }

    /* ---------- Pinceles ---------- */

    private Paint relleno(int color, int alfa) {
        p.setStyle(Paint.Style.FILL);
        p.setColor(color);
        p.setAlpha(alfa);
        return p;
    }

    private Paint linea(int color, int alfa, float grosor) {
        relleno(color, alfa).setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(grosor);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeJoin(Paint.Join.ROUND);
        return p;
    }

    private void texto(Canvas c, String t, float x, float centro, float alto, int color) {
        relleno(color, 255).setTextSize(alto);
        p.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        p.setTextAlign(Paint.Align.CENTER);
        c.drawText(t, x, centro - (p.ascent() + p.descent()) / 2, p);
    }
}
