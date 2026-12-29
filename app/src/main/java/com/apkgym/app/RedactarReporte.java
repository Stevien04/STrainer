package com.apkgym.app;

import android.content.Context;
import com.apkgym.app.Documento.*;
import com.apkgym.domain.Consumo;
import com.apkgym.domain.Ejercicio;
import com.apkgym.domain.MetaNutricion;
import com.apkgym.domain.Nutrientes;
import com.apkgym.domain.PerfilEntreno;
import com.apkgym.domain.PerfilNutricion;
import com.apkgym.domain.Rango;
import com.apkgym.domain.RegistroPeso;
import com.apkgym.domain.Rutina;
import com.apkgym.domain.Sesion;
import com.apkgym.domain.Zona;
import com.apkgym.usecase.DatosReporte;
import com.apkgym.usecase.DatosReporte.Parte;
import com.apkgym.usecase.ResumenProgreso;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;

/**
 * Escribe el reporte. Fechas con año, unidades en cada columna y números sin separador de miles,
 * para que lo entienda igual una persona o una IA. No lleva el apellido, el correo ni el país.
 */
final class RedactarReporte {
    private final Context c;
    private final DatosReporte d;
    private final List<Bloque> b = new ArrayList<>();

    private RedactarReporte(Context c, DatosReporte d) {
        this.c = c;
        this.d = d;
    }

    static Documento de(Context c, DatosReporte d) { return new RedactarReporte(c, d).redactar(); }

    private Documento redactar() {
        ResumenProgreso p = d.progreso();
        List<String> partes = new ArrayList<>();
        if (d.partes().contains(Parte.PROGRESO)) partes.add("Progreso");
        if (d.partes().contains(Parte.ENTRENAMIENTO)) partes.add("Entrenamiento");
        if (d.partes().contains(Parte.COMIDA)) partes.add("Comida");
        String de = d.persona().usuario().map(u -> " de " + u.nombre()).orElse("");
        persona();
        if (d.partes().contains(Parte.PROGRESO)) progreso();
        if (d.partes().contains(Parte.ENTRENAMIENTO)) entrenamiento();
        if (d.partes().contains(Parte.COMIDA)) comida();
        notas();
        return new Documento("Reporte" + de, String.join(", ", partes) + ". Del " + fecha(p.desde()) + " al " + fecha(p.hoy()) + " (" + p.rango().dias + " días).", b);
    }

    private void persona() {
        List<Dato> datos = new ArrayList<>();
        d.ultimoPeso().ifPresent(r -> datos.add(new Dato("Peso actual", Formato.exacto(r.kg()) + " kg")));
        d.metaKg().ifPresent(m -> datos.add(new Dato("Meta de peso", Formato.exacto(m) + " kg")));
        d.persona().altura().ifPresent(a -> datos.add(new Dato("Estatura", Formato.altura(a.metros()) + " m")));
        d.persona().nutricion().ifPresent(n -> {
            datos.add(new Dato("Edad", n.edad() + " años"));
            datos.add(new Dato("Sexo", c.getString(n.sexo() == PerfilNutricion.Sexo.HOMBRE ? R.string.hombre : R.string.mujer)));
        });
        d.entreno().ifPresent(e -> datos.add(new Dato("Objetivo", c.getString(TextoEntreno.objetivo(e.objetivo())))));
        if (datos.isEmpty()) return;
        b.add(new Seccion("Datos de la persona"));
        b.add(new Datos(datos));
    }

    private void progreso() {
        ResumenProgreso p = d.progreso();
        ResumenProgreso.Entreno e = p.entreno();
        ResumenProgreso.ComidaDias k = p.comida();
        b.add(new Seccion("Progreso"));
        List<Dato> datos = new ArrayList<>();
        p.peso().cambioKg().ifPresent(x -> datos.add(new Dato("Cambio de peso", Formato.conSigno(x) + " kg")));
        datos.add(new Dato("Entrenamientos hechos", String.valueOf(e.hechos().size())));
        datos.add(new Dato("Tiempo entrenado", Formato.duracion(e.minutos())));
        if (k.diasAnotados() > 0) {
            datos.add(new Dato("Promedio de calorías", entero(k.promedioKcal()) + " kcal al día"));
            datos.add(new Dato("Promedio de proteína", entero(k.promedioProteina()) + " g al día"));
            if (k.metaKcal().isPresent()) datos.add(new Dato("Días en la meta de calorías", k.diasEnMeta() + " de " + k.diasAnotados() + " anotados"));
        }
        b.add(new Datos(datos));

        b.add(new Subtitulo("Registros de peso"));
        List<RegistroPeso> registros = p.peso().registros();
        if (registros.isEmpty()) {
            b.add(new Texto("Sin registros de peso en estas fechas."));
            return;
        }
        if (registros.size() > 1) b.add(new Grafica("Peso (kg)", true, registros.stream().map(RegistroPeso::kg).collect(Collectors.toList()),
                registros.stream().map(r -> corta(r.fecha())).collect(Collectors.toList()), Double.NaN));
        List<List<String>> filas = new ArrayList<>();
        for (int i = 0; i < registros.size(); i++) {
            RegistroPeso r = registros.get(i);
            filas.add(List.of(fecha(r.fecha()), Formato.exacto(r.kg()), i == 0 ? "—" : Formato.conSigno(r.kg() - registros.get(i - 1).kg())));
        }
        b.add(new Tabla(List.of(new Columna("Fecha", 2, false), new Columna("Peso (kg)", 1, true), new Columna("Cambio (kg)", 1, true)), filas));
    }

    private void entrenamiento() {
        b.add(new Seccion("Entrenamiento"));
        d.entreno().ifPresent(this::perfilEntreno);
        if (d.rutinas().isEmpty()) b.add(new Texto("Todavía no hay rutinas creadas."));
        for (Rutina r : d.rutinas()) {
            b.add(new Subtitulo("Rutina: " + r.nombre()));
            b.add(new Texto("Días: " + TextoEntreno.dias(c, r) + "." + (r.minutos().isPresent() ? " Demora: " + Formato.duracion(r.minutos().getAsInt()) + "." : "")));
            List<List<String>> filas = new ArrayList<>();
            for (Zona z : Zona.de(r.ejercicios())) for (int i : z.posiciones()) {
                Ejercicio x = r.ejercicios().get(i);
                filas.add(List.of(TextoEntreno.zona(c, z), x.nombre(), String.valueOf(x.series()), x.cantidad() + " " + unidad(x.medida()),
                        x.kg().isPresent() ? Formato.exacto(x.kg().getAsDouble()) : "—"));
            }
            b.add(new Tabla(List.of(new Columna("Zona", 1.4f, false), new Columna("Ejercicio", 3, false), new Columna("Series", 0.8f, true),
                    new Columna("Por serie", 1.6f, true), new Columna("Carga (kg)", 1.1f, true)), filas));
        }
        b.add(new Subtitulo("Entrenamientos hechos"));
        if (d.sesiones().isEmpty()) {
            b.add(new Texto("Ningún entrenamiento marcado en estas fechas."));
            return;
        }
        List<List<String>> filas = new ArrayList<>();
        for (Sesion s : d.sesiones()) filas.add(List.of(fecha(s.fecha()), s.rutina(), Formato.duracion(s.minutos())));
        b.add(new Tabla(List.of(new Columna("Fecha", 1.5f, false), new Columna("Rutina", 2, false), new Columna("Duración", 1, true)), filas));
    }

    private void perfilEntreno(PerfilEntreno e) {
        b.add(new Datos(List.of(new Dato("Entrena", c.getString(TextoEntreno.disciplina(e.disciplina()))),
                new Dato("Nivel", c.getString(TextoEntreno.nivel(e.nivel()))),
                new Dato("Meta", e.diasPorSemana() + " días por semana"))));
    }

    private void comida() {
        ResumenProgreso.ComidaDias k = d.progreso().comida();
        b.add(new Seccion("Comida"));
        if (d.meta().isPresent()) {
            MetaNutricion m = d.meta().get();
            b.add(new Subtitulo("Meta diaria"));
            b.add(new Datos(List.of(new Dato("Calorías", m.kcal() + " kcal"), new Dato("Proteína", m.proteina() + " g"),
                    new Dato("Carbohidratos", m.carbos() + " g"), new Dato("Grasa", m.grasa() + " g"))));
        }
        b.add(new Subtitulo("Total de cada día"));
        if (d.consumos().isEmpty()) {
            b.add(new Texto("Sin comidas anotadas en estas fechas."));
            return;
        }
        boolean semanas = d.progreso().rango() == Rango.TRIMESTRE;
        b.add(new Grafica(semanas ? "Calorías al día, promedio de cada semana (kcal)" : "Calorías de cada día (kcal)", false,
                k.kcal().stream().map(ResumenProgreso.Barra::valor).collect(Collectors.toList()),
                k.kcal().stream().map(x -> corta(x.desde())).collect(Collectors.toList()),
                k.metaKcal().isPresent() ? k.metaKcal().getAsInt() : Double.NaN));

        Map<LocalDate, Nutrientes> dias = new TreeMap<>();
        for (Consumo x : d.consumos()) dias.merge(x.fecha(), x.nutrientes(), Nutrientes::mas);
        List<List<String>> totales = new ArrayList<>();
        dias.forEach((f, n) -> totales.add(List.of(fecha(f), entero(n.kcal()), entero(n.proteina()), entero(n.carbos()), entero(n.grasa()))));
        b.add(new Tabla(List.of(new Columna("Fecha", 1.8f, false), new Columna("Calorías (kcal)", 1.2f, true), new Columna("Proteína (g)", 1.1f, true),
                new Columna("Carbohidratos (g)", 1.4f, true), new Columna("Grasa (g)", 1, true)), totales));

        b.add(new Subtitulo("Qué comió"));
        List<List<String>> filas = new ArrayList<>();
        for (Consumo x : d.consumos()) filas.add(List.of(fecha(x.fecha()), c.getString(TextoComida.nombre(x.comida())), x.alimento(), TextoComida.cuanto(c, x),
                entero(x.nutrientes().kcal()), entero(x.nutrientes().proteina())));
        b.add(new Tabla(List.of(new Columna("Fecha", 1.6f, false), new Columna("Comida", 1.2f, false), new Columna("Alimento", 2, false),
                new Columna("Cantidad", 2.4f, false), new Columna("kcal", 0.7f, true), new Columna("Proteína (g)", 0.9f, true)), filas));
    }

    private void notas() {
        List<String> n = new ArrayList<>();
        n.add("Los datos los anotó la propia persona en la app STrainer.");
        n.add("El punto separa los decimales: 80.4 kg son ochenta kilos y cuatro décimas.");
        n.add("Un día que no aparece es un día sin anotar; no significa que no comió o no entrenó.");
        if (d.partes().contains(Parte.COMIDA) || d.partes().contains(Parte.PROGRESO))
            n.add("Las calorías y los nutrientes son aproximados: dependen de la receta y del tamaño de la porción.");
        if (d.meta().isPresent() && d.partes().contains(Parte.COMIDA)) n.add("La meta diaria es la actual, no la que había cada día.");
        b.add(new Seccion("Cómo leer este reporte"));
        b.add(new Lista(n));
    }

    private static String entero(double x) { return String.valueOf(Math.round(x)); }

    /** «lun 21 dic 2026» */
    private static String fecha(LocalDate f) { return Formato.fecha(f, "EEE d MMM yyyy"); }

    private static String corta(LocalDate f) { return Formato.fecha(f, "d/M"); }

    private static String unidad(Ejercicio.Medida m) {
        switch (m) {
            case SEGUNDOS: return "segundos";
            case MINUTOS: return "minutos";
            case METROS: return "metros";
            default: return "repeticiones";
        }
    }
}
