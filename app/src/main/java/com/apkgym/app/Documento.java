package com.apkgym.app;

import java.util.List;

/** Un reporte ya redactado, sin decir cómo se dibuja: de aquí salen el PDF y el README. */
record Documento(String titulo, String subtitulo, List<Bloque> bloques) {
    interface Bloque { }

    record Seccion(String titulo) implements Bloque { }

    record Subtitulo(String titulo) implements Bloque { }

    record Texto(String texto) implements Bloque { }

    record Lista(List<String> puntos) implements Bloque { }

    record Dato(String nombre, String valor) { }

    record Datos(List<Dato> datos) implements Bloque { }

    /** {@code ancho}: su parte del ancho, respecto a las otras columnas. */
    record Columna(String nombre, float ancho, boolean numero) { }

    record Tabla(List<Columna> columnas, List<List<String>> filas) implements Bloque { }

    /** Solo se dibuja en el PDF: los mismos números están siempre en una tabla. Sin meta, {@code meta} es NaN. */
    record Grafica(String titulo, boolean linea, List<Double> valores, List<String> etiquetas, double meta) implements Bloque { }
}
