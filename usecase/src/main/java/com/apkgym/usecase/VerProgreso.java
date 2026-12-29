package com.apkgym.usecase;

import com.apkgym.domain.Constancia;
import com.apkgym.domain.MetaNutricion;
import com.apkgym.domain.Nutrientes;
import com.apkgym.domain.PerfilEntreno;
import com.apkgym.domain.Rango;
import com.apkgym.domain.RegistroPeso;
import com.apkgym.domain.Rutina;
import com.apkgym.domain.Sesion;
import java.time.Clock;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalDouble;
import java.util.OptionalInt;
import java.util.Set;
import java.util.function.Function;

/** Junta peso, entrenamiento, comida y agua de un rango que termina hoy. */
public final class VerProgreso {
    /** Un día está en la meta si se aleja de ella como mucho un 10 %. */
    public static final double MARGEN_META = 0.10;

    private final PesoRepository peso;
    private final EntrenoRepository entreno;
    private final NutricionRepository nutricion;
    private final Nutricion metas;
    private final Clock reloj;

    public VerProgreso(PesoRepository peso, EntrenoRepository entreno, NutricionRepository nutricion, Nutricion metas, Clock reloj) {
        this.peso = peso;
        this.entreno = entreno;
        this.nutricion = nutricion;
        this.metas = metas;
        this.reloj = reloj;
    }

    public ResumenProgreso ver(Rango rango) {
        LocalDate hoy = LocalDate.now(reloj);
        LocalDate desde = rango.desde(hoy);
        Optional<MetaNutricion> meta = metas.resumen().meta();
        return new ResumenProgreso(rango, desde, hoy, peso(desde), entreno(desde, hoy), comida(rango, desde, hoy, meta),
                agua(rango, desde, hoy, meta.map(MetaNutricion::vasos).orElse(MetaNutricion.VASOS_POR_DEFECTO)));
    }

    private ResumenProgreso.Peso peso(LocalDate desde) {
        List<RegistroPeso> enRango = peso.registros().stream().filter(r -> !r.fecha().isBefore(desde)).toList();
        OptionalDouble cambio = enRango.size() < 2 ? OptionalDouble.empty()
                : OptionalDouble.of(enRango.get(enRango.size() - 1).kg() - enRango.get(0).kg());
        return new ResumenProgreso.Peso(enRango, cambio);
    }

    private ResumenProgreso.Entreno entreno(LocalDate desde, LocalDate hoy) {
        Optional<PerfilEntreno> perfil = entreno.perfil();
        List<Rutina> rutinas = entreno.rutinas();
        LocalDate lunes = desde.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        // La racha puede venir de antes del rango: se mira un año hacia atrás.
        List<Sesion> anio = entreno.sesiones(hoy.minusDays(365), hoy);
        Set<LocalDate> todos = new HashSet<>();
        int minutos = 0;
        List<LocalDate> hechos = new ArrayList<>();
        for (Sesion s : anio) {
            todos.add(s.fecha());
            if (!s.fecha().isBefore(desde)) {
                hechos.add(s.fecha());
                minutos += s.minutos();
            }
        }
        List<ResumenProgreso.Barra> porSemana = new ArrayList<>();
        for (LocalDate s = lunes; !s.isAfter(hoy); s = s.plusWeeks(1)) {
            LocalDate fin = s.plusDays(6);
            int n = 0;
            for (LocalDate d : todos) if (!d.isBefore(s) && !d.isAfter(fin)) n++;
            porSemana.add(new ResumenProgreso.Barra(s, n));
        }
        return new ResumenProgreso.Entreno(perfil.isPresent(), hechos, Constancia.planificados(desde, hoy, rutinas),
                Constancia.racha(hoy, rutinas, todos), minutos, porSemana, perfil.map(PerfilEntreno::diasPorSemana).orElse(0));
    }

    private ResumenProgreso.ComidaDias comida(Rango rango, LocalDate desde, LocalDate hoy, Optional<MetaNutricion> meta) {
        Map<LocalDate, Nutrientes> dias = nutricion.totalesPorDia(desde, hoy);
        double kcal = 0, proteina = 0;
        int enMeta = 0;
        for (Nutrientes n : dias.values()) {
            kcal += n.kcal();
            proteina += n.proteina();
            if (meta.isPresent() && Math.abs(n.kcal() - meta.get().kcal()) <= meta.get().kcal() * MARGEN_META) enMeta++;
        }
        int anotados = dias.size();
        List<ResumenProgreso.Barra> barras = barras(rango, desde, hoy, f -> dias.containsKey(f) ? dias.get(f).kcal() : null);
        return new ResumenProgreso.ComidaDias(barras,
                meta.map(m -> OptionalInt.of(m.kcal())).orElse(OptionalInt.empty()),
                meta.map(m -> OptionalInt.of(m.proteina())).orElse(OptionalInt.empty()),
                anotados, enMeta, anotados == 0 ? 0 : kcal / anotados, anotados == 0 ? 0 : proteina / anotados);
    }

    private ResumenProgreso.Agua agua(Rango rango, LocalDate desde, LocalDate hoy, int metaVasos) {
        Map<LocalDate, Integer> dias = nutricion.vasosPorDia(desde, hoy);
        int cumplidos = 0, total = 0;
        for (int v : dias.values()) {
            total += v;
            if (v >= metaVasos) cumplidos++;
        }
        // Los días sin anotar cuentan como cero vasos, menos hoy que aún no termina.
        int diasContados = rango.dias - (dias.containsKey(hoy) ? 0 : 1);
        List<ResumenProgreso.Barra> barras = barras(rango, desde, hoy, f -> (double) dias.getOrDefault(f, 0));
        return new ResumenProgreso.Agua(barras, metaVasos, cumplidos, diasContados <= 0 ? 0 : (double) total / diasContados);
    }

    /** Un valor por día; en tres meses, el promedio de cada semana de los días que tienen valor. */
    private static List<ResumenProgreso.Barra> barras(Rango rango, LocalDate desde, LocalDate hoy, Function<LocalDate, Double> valor) {
        List<ResumenProgreso.Barra> barras = new ArrayList<>();
        if (rango != Rango.TRIMESTRE) {
            for (LocalDate d = desde; !d.isAfter(hoy); d = d.plusDays(1)) {
                Double v = valor.apply(d);
                barras.add(new ResumenProgreso.Barra(d, v == null ? 0 : v));
            }
            return barras;
        }
        for (LocalDate s = desde; !s.isAfter(hoy); s = s.plusWeeks(1)) {
            double suma = 0;
            int n = 0;
            for (LocalDate d = s; d.isBefore(s.plusWeeks(1)) && !d.isAfter(hoy); d = d.plusDays(1)) {
                Double v = valor.apply(d);
                if (v != null) {
                    suma += v;
                    n++;
                }
            }
            barras.add(new ResumenProgreso.Barra(s, n == 0 ? 0 : suma / n));
        }
        return barras;
    }
}
