package com.apkgym.app;

import com.apkgym.app.Documento.*;
import java.util.List;

/** El reporte como README: texto en Markdown, que se lee tal cual y que cualquier IA entiende. */
final class ReporteMarkdown {
    private ReporteMarkdown() { }

    static String escribir(Documento d) {
        StringBuilder t = new StringBuilder("# ").append(limpio(d.titulo())).append("\n\n").append(limpio(d.subtitulo())).append("\n");
        for (Bloque b : d.bloques()) {
            if (b instanceof Grafica) continue;
            t.append('\n');
            if (b instanceof Seccion s) t.append("## ").append(limpio(s.titulo())).append('\n');
            else if (b instanceof Subtitulo s) t.append("### ").append(limpio(s.titulo())).append('\n');
            else if (b instanceof Texto x) t.append(limpio(x.texto())).append('\n');
            else if (b instanceof Lista l) for (String p : l.puntos()) t.append("- ").append(limpio(p)).append('\n');
            else if (b instanceof Datos x) for (Dato p : x.datos()) t.append("- **").append(limpio(p.nombre())).append(":** ").append(limpio(p.valor())).append('\n');
            else if (b instanceof Tabla x) tabla(t, x);
        }
        return t.toString();
    }

    private static void tabla(StringBuilder t, Tabla x) {
        for (Columna c : x.columnas()) t.append("| ").append(limpio(c.nombre())).append(' ');
        t.append("|\n");
        for (Columna c : x.columnas()) t.append(c.numero() ? "| ---: " : "| --- ");
        t.append("|\n");
        for (List<String> fila : x.filas()) {
            for (String celda : fila) t.append("| ").append(limpio(celda)).append(' ');
            t.append("|\n");
        }
    }

    /** Lo que escribe la persona no debe romper la tabla ni el formato. */
    private static String limpio(String s) { return s.replaceAll("\\s+", " ").replaceAll("([\\\\|*_`<>#\\[\\]])", "\\\\$1"); }
}
