package com.apkgym.app;

import android.graphics.Canvas;
import android.graphics.DashPathEffect;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Typeface;
import android.graphics.pdf.PdfDocument;
import com.apkgym.app.Documento.*;
import java.io.IOException;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.List;

/** El reporte en hojas A4, con texto de verdad: se puede buscar y copiar. Siempre en claro, para imprimirlo. */
final class ReportePdf {
    private static final int ANCHO = 595, ALTO = 842, MARGEN = 40, PIE = 48;
    private static final int TINTA = 0xFF06303B, SUAVE = 0xFF41646E, PROFUNDO = 0xFF06667C, PANEL = 0xFFEEF9FC, PISTA = 0xFFDBEFF4, CIAN = 0xFF12A9C9;
    private static final float CELDA = 6;

    private final PdfDocument pdf = new PdfDocument();
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG | Paint.LINEAR_TEXT_FLAG);
    private final Typeface normal = Typeface.create("sans-serif", Typeface.NORMAL), fuerte = Typeface.create("sans-serif", Typeface.BOLD);
    private final String titulo;
    private PdfDocument.Page hoja;
    private Canvas lienzo;
    private float y;
    private int numero;

    private ReportePdf(String titulo) { this.titulo = titulo; }

    static void escribir(Documento d, OutputStream salida) throws IOException {
        ReportePdf r = new ReportePdf(d.titulo());
        try {
            r.dibujar(d);
            r.pdf.writeTo(salida);
        } finally {
            r.pdf.close();
        }
    }

    private void dibujar(Documento d) {
        abrir();
        portada(d);
        for (int i = 0; i < d.bloques().size(); i++) {
            Bloque b = d.bloques().get(i);
            if (esTitulo(b)) espacio(conLoQueSigue(d.bloques(), i));
            if (b instanceof Seccion s) seccion(s.titulo());
            else if (b instanceof Subtitulo s) subtitulo(s.titulo());
            else if (b instanceof Texto t) parrafo(t.texto(), 0);
            else if (b instanceof Lista l) for (String x : l.puntos()) punto(x);
            else if (b instanceof Datos x) datos(x.datos());
            else if (b instanceof Grafica g) grafica(g);
            else if (b instanceof Tabla t) tabla(t);
        }
        cerrar();
    }

    /* ---- Hojas ---- */

    private void abrir() {
        hoja = pdf.startPage(new PdfDocument.PageInfo.Builder(ANCHO, ALTO, ++numero).create());
        lienzo = hoja.getCanvas();
        y = MARGEN;
    }

    private void cerrar() {
        letra(9, false, SUAVE);
        lienzo.drawText(titulo + " · STrainer", MARGEN, ALTO - 24, p);
        derecha("Página " + numero, ANCHO - MARGEN, ALTO - 24);
        pdf.finishPage(hoja);
    }

    /** Verdadero si hubo que pasar a otra hoja. */
    private boolean espacio(float alto) {
        if (y + alto <= ALTO - PIE) return false;
        cerrar();
        abrir();
        return true;
    }

    private static boolean esTitulo(Bloque b) { return b instanceof Seccion || b instanceof Subtitulo; }

    /** Un título no se queda solo al final de la hoja: pide sitio también para los títulos siguientes y el primer contenido. */
    private static float conLoQueSigue(List<Bloque> bloques, int i) {
        float alto = 0;
        for (; i < bloques.size() && esTitulo(bloques.get(i)); i++) alto += bloques.get(i) instanceof Seccion ? 56 : 30;
        return alto + (i < bloques.size() && bloques.get(i) instanceof Grafica ? 168 : 60);
    }

    /* ---- Bloques ---- */

    private void portada(Documento d) {
        letra(11, false, 0xFFFFFFFF);
        List<String> lineas = partir(d.subtitulo(), ANCHO - 2 * MARGEN);
        float alto = 84 + lineas.size() * 15;
        relleno(PROFUNDO);
        lienzo.drawRect(0, 0, ANCHO, alto, p);
        letra(26, true, 0xFFFFFFFF);
        lienzo.drawText(ajustar(d.titulo(), ANCHO - 2 * MARGEN), MARGEN, 58, p);
        letra(11, false, 0xFFFFFFFF);
        y = 80;
        for (String l : lineas) {
            lienzo.drawText(l, MARGEN, y, p);
            y += 15;
        }
        y = alto + 4;
    }

    private void seccion(String texto) {
        y += 24;
        letra(17, true, PROFUNDO);
        lienzo.drawText(texto, MARGEN, y + 8, p);
        relleno(CIAN);
        lienzo.drawRect(MARGEN, y + 16, MARGEN + 32, y + 18, p);
        y += 32;
    }

    private void subtitulo(String texto) {
        y += 12;
        letra(12.5f, true, TINTA);
        lienzo.drawText(ajustar(texto, ANCHO - 2 * MARGEN), MARGEN, y + 6, p);
        y += 18;
    }

    private void parrafo(String texto, float sangria) {
        letra(10, false, SUAVE);
        for (String l : partir(texto, ANCHO - 2 * MARGEN - sangria)) {
            espacio(15);
            letra(10, false, SUAVE);
            lienzo.drawText(l, MARGEN + sangria, y + 10, p);
            y += 15;
        }
        y += 4;
    }

    private void punto(String texto) {
        espacio(15);
        relleno(CIAN);
        lienzo.drawCircle(MARGEN + 3, y + 6.5f, 2, p);
        parrafo(texto, 14);
    }

    /** Tres por fila, cada uno en su recuadro. */
    private void datos(List<Dato> datos) {
        float hueco = 8, ancho = (ANCHO - 2 * MARGEN - 2 * hueco) / 3, alto = 44;
        for (int i = 0; i < datos.size(); i++) {
            if (i % 3 == 0) espacio(alto + hueco);
            float x = MARGEN + i % 3 * (ancho + hueco);
            relleno(PANEL);
            lienzo.drawRoundRect(x, y, x + ancho, y + alto, 8, 8, p);
            letra(9, false, SUAVE);
            lienzo.drawText(ajustar(datos.get(i).nombre(), ancho - 20), x + 10, y + 16, p);
            letra(13, true, TINTA);
            while (p.measureText(datos.get(i).valor()) > ancho - 20 && p.getTextSize() > 8) p.setTextSize(p.getTextSize() - 0.5f);
            lienzo.drawText(ajustar(datos.get(i).valor(), ancho - 20), x + 10, y + 33, p);
            if (i % 3 == 2 || i == datos.size() - 1) y += alto + hueco;
        }
        y += 4;
    }

    private void grafica(Grafica g) {
        espacio(168);
        letra(9, false, SUAVE);
        lienzo.drawText(g.titulo(), MARGEN, y + 10, p);
        float arriba = y + 34, abajo = y + 134, izquierda = MARGEN + 4, ancho = ANCHO - 2 * MARGEN - 8;
        int n = g.valores().size();
        boolean conMeta = !Double.isNaN(g.meta());
        double max = g.valores().stream().mapToDouble(v -> v).max().orElse(1), min = g.linea() ? g.valores().stream().mapToDouble(v -> v).min().orElse(0) : 0;
        if (conMeta) max = Math.max(max, g.meta());
        if (max - min < 1e-6) {
            max += 1;
            min = g.linea() ? min - 1 : min;
        }
        if (g.linea()) min -= (max - min) * 0.12; // que la línea no toque el eje
        double base = min, escala = (abajo - arriba) / (max - min);
        int cada = Math.max(1, (int) Math.ceil(n / 10.0));

        relleno(PISTA);
        lienzo.drawRect(MARGEN, abajo, ANCHO - MARGEN, abajo + 1, p);
        Path trazo = new Path();
        float antes = -100;
        for (int i = 0; i < n; i++) {
            double v = g.valores().get(i);
            float paso = ancho / n, x = izquierda + paso * (i + 0.5f), alto = (float) (abajo - (v - base) * escala);
            boolean rotulo = (n - 1 - i) % cada == 0;
            if (g.linea()) {
                if (i == 0) trazo.moveTo(x, alto);
                else trazo.lineTo(x, alto);
                relleno(PROFUNDO);
                lienzo.drawCircle(x, alto, n > 30 ? 1.5f : 2.5f, p);
            } else if (v > 0) {
                float medio = Math.min(14, paso * 0.32f);
                relleno(CIAN);
                lienzo.drawRoundRect(x - medio, alto, x + medio, abajo, 2, 2, p);
            }
            if (!rotulo) continue;
            letra(8, false, SUAVE);
            centro(g.etiquetas().get(i), x, abajo + 13);
            if (v > 0 && x - antes > 30) {
                letra(8, true, TINTA);
                centro(g.linea() ? Formato.exacto(v) : String.valueOf(Math.round(v)), x, alto - 6);
                antes = x;
            }
        }
        if (g.linea()) {
            contorno(PROFUNDO, 1.6f);
            lienzo.drawPath(trazo, p);
        }
        if (conMeta) {
            float alto = (float) (abajo - (g.meta() - base) * escala);
            contorno(TINTA, 1);
            p.setPathEffect(new DashPathEffect(new float[]{4, 3}, 0));
            lienzo.drawLine(MARGEN, alto, ANCHO - MARGEN, alto, p);
            p.setPathEffect(null);
            letra(8, true, TINTA);
            derecha("Meta (línea): " + Math.round(g.meta()), ANCHO - MARGEN, y + 10);
        }
        y += 164;
    }

    private void tabla(Tabla t) {
        float total = 0;
        for (Columna c : t.columnas()) total += c.ancho();
        float[] anchos = new float[t.columnas().size()];
        for (int i = 0; i < anchos.length; i++) anchos[i] = (ANCHO - 2 * MARGEN) * t.columnas().get(i).ancho() / total;
        List<String> nombres = new ArrayList<>();
        for (Columna c : t.columnas()) nombres.add(c.nombre());

        espacio(60);
        fila(t, nombres, anchos, true, false);
        for (int i = 0; i < t.filas().size(); i++) {
            // En la hoja nueva se repite la cabecera.
            if (espacio(altoFila(t.filas().get(i), anchos, false))) fila(t, nombres, anchos, true, false);
            fila(t, t.filas().get(i), anchos, false, i % 2 == 1);
        }
        y += 10;
    }

    private float altoFila(List<String> celdas, float[] anchos, boolean cabecera) {
        letra(9, cabecera, TINTA);
        int lineas = 1;
        for (int i = 0; i < anchos.length; i++) lineas = Math.max(lineas, partir(celdas.get(i), anchos[i] - 2 * CELDA).size());
        return lineas * 12 + 8;
    }

    private void fila(Tabla t, List<String> celdas, float[] anchos, boolean cabecera, boolean sombra) {
        float alto = altoFila(celdas, anchos, cabecera), x = MARGEN;
        if (cabecera || sombra) {
            relleno(cabecera ? PISTA : PANEL);
            lienzo.drawRect(MARGEN, y, ANCHO - MARGEN, y + alto, p);
        }
        letra(9, cabecera, cabecera ? PROFUNDO : TINTA);
        for (int i = 0; i < anchos.length; i++) {
            float linea = y + 13;
            for (String s : partir(celdas.get(i), anchos[i] - 2 * CELDA)) {
                if (t.columnas().get(i).numero()) derecha(s, x + anchos[i] - CELDA, linea);
                else lienzo.drawText(s, x + CELDA, linea, p);
                linea += 12;
            }
            x += anchos[i];
        }
        y += alto;
    }

    /* ---- Letra y trazo ---- */

    private void letra(float tamano, boolean negrita, int color) {
        relleno(color);
        p.setTextSize(tamano);
        p.setTypeface(negrita ? fuerte : normal);
    }

    private void relleno(int color) {
        p.setStyle(Paint.Style.FILL);
        p.setColor(color);
    }

    private void contorno(int color, float grosor) {
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(grosor);
        p.setColor(color);
    }

    private void derecha(String s, float x, float linea) { lienzo.drawText(s, x - p.measureText(s), linea, p); }

    private void centro(String s, float x, float linea) { lienzo.drawText(s, x - p.measureText(s) / 2, linea, p); }

    private String ajustar(String s, float ancho) {
        if (p.measureText(s) <= ancho) return s;
        return s.substring(0, Math.max(1, p.breakText(s, true, ancho - p.measureText("…"), null))) + "…";
    }

    /** Parte por palabras; una palabra más ancha que la línea se corta. */
    private List<String> partir(String texto, float ancho) {
        List<String> lineas = new ArrayList<>();
        String linea = "";
        for (String palabra : texto.trim().split("\\s+")) {
            String junta = linea.isEmpty() ? palabra : linea + " " + palabra;
            if (p.measureText(junta) <= ancho) {
                linea = junta;
                continue;
            }
            if (!linea.isEmpty()) lineas.add(linea);
            while (p.measureText(palabra) > ancho && palabra.length() > 1) {
                int n = Math.max(1, p.breakText(palabra, true, ancho, null));
                if (n >= palabra.length()) break;
                lineas.add(palabra.substring(0, n));
                palabra = palabra.substring(n);
            }
            linea = palabra;
        }
        lineas.add(linea);
        return lineas;
    }
}
