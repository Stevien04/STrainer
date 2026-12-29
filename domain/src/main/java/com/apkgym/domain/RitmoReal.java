package com.apkgym.domain;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * Lo que de verdad cambia el peso por semana: la tendencia de los últimos registros,
 * para que un solo día alto o bajo no la distorsione.
 *
 * @param tendencia   kg por semana sin redondear; negativo si baja
 * @param llegada     cuándo se alcanzaría la meta; vacía si no se acerca o va demasiado rápido
 */
public record RitmoReal(double tendencia, Estado estado, Optional<LocalDate> llegada) {
    public enum Estado { SIN_META, CUMPLE, LENTO, RAPIDO, ESTANCADO, CONTRARIO }

    private static final int VENTANA_DIAS = 28;
    private static final int DIAS_MINIMOS = 14;
    private static final int REGISTROS_MINIMOS = 3;
    /** Quedarse a menos de un 10 % de la meta cuenta como cumplirla. */
    private static final double CASI = 0.9;
    private static final int LLEGADA_MAXIMA_DIAS = 730;

    /**
     * Se compara con la meta que eligió la persona, si la hay.
     * Vacío si aún no hay registros suficientes.
     */
    public static Optional<RitmoReal> de(List<RegistroPeso> registros, RitmoSemanal recomendado,
                                         Optional<MetaRitmo> meta, LocalDate hoy) {
        LocalDate desde = hoy.minusDays(VENTANA_DIAS);
        List<RegistroPeso> ventana = registros.stream().filter(r -> !r.fecha().isBefore(desde)).collect(Collectors.toList());
        if (ventana.size() < REGISTROS_MINIMOS
                || dias(ventana.get(0).fecha(), ventana.get(ventana.size() - 1).fecha()) < DIAS_MINIMOS) return Optional.empty();

        double tendencia = pendiente(ventana) * 7;
        Estado estado = clasificar(recomendado.bajar() ? -tendencia : tendencia, recomendado, meta);
        return Optional.of(new RitmoReal(tendencia, estado, llegada(Math.abs(tendencia), estado, recomendado, hoy)));
    }

    /** Con un decimal, en la unidad pedida; negativo si baja. */
    public double kg(MetaRitmo.Cada cada) { return Math.round(cada.desdeSemanal(tendencia) * 10) / 10.0; }

    /** Qué parte de la meta se está cumpliendo, entre 0 y 1. */
    public double cumplido(MetaRitmo meta, boolean bajar) {
        return Math.min(1, Math.max(0, (bajar ? -tendencia : tendencia) / meta.kgPorSemana()));
    }

    /** @param haciaMeta kg por semana en la dirección de la meta */
    private static Estado clasificar(double haciaMeta, RitmoSemanal recomendado, Optional<MetaRitmo> meta) {
        double margen = 0.05;
        double elegido = meta.map(MetaRitmo::kgPorSemana).orElse(0.0);
        if (Math.abs(haciaMeta) < margen) return Estado.ESTANCADO;
        if (haciaMeta < 0) return Estado.CONTRARIO;
        if (haciaMeta > Math.max(recomendado.maximoKg(), elegido) + margen) return Estado.RAPIDO;
        if (meta.isEmpty()) return Estado.SIN_META;
        return haciaMeta < elegido * CASI ? Estado.LENTO : Estado.CUMPLE;
    }

    private static Optional<LocalDate> llegada(double porSemana, Estado estado, RitmoSemanal recomendado, LocalDate hoy) {
        if (estado == Estado.RAPIDO || estado == Estado.ESTANCADO || estado == Estado.CONTRARIO) return Optional.empty();
        long dias = (long) Math.ceil(recomendado.faltaKg() / porSemana * 7);
        return dias > LLEGADA_MAXIMA_DIAS ? Optional.empty() : Optional.of(hoy.plusDays(dias));
    }

    /** Recta por mínimos cuadrados, en kg por día. */
    private static double pendiente(List<RegistroPeso> registros) {
        LocalDate origen = registros.get(0).fecha();
        double mediaX = registros.stream().mapToDouble(r -> dias(origen, r.fecha())).average().orElse(0);
        double mediaY = registros.stream().mapToDouble(RegistroPeso::kg).average().orElse(0);
        double arriba = 0, abajo = 0;
        for (RegistroPeso r : registros) {
            double x = dias(origen, r.fecha()) - mediaX;
            arriba += x * (r.kg() - mediaY);
            abajo += x * x;
        }
        return arriba / abajo;
    }

    private static long dias(LocalDate a, LocalDate b) { return ChronoUnit.DAYS.between(a, b); }
}
