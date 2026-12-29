package com.apkgym.usecase;

import com.apkgym.domain.Rango;
import com.apkgym.domain.RegistroPeso;
import java.time.LocalDate;
import java.util.List;
import java.util.OptionalDouble;
import java.util.OptionalInt;

/** Lo que muestra Progreso para un rango que termina hoy. */
public record ResumenProgreso(
        Rango rango,
        LocalDate desde,
        LocalDate hoy,
        Peso peso,
        Entreno entreno,
        ComidaDias comida,
        Agua agua) {

    /** Un valor de un día, o de una semana que empieza en {@code desde}. */
    public record Barra(LocalDate desde, double valor) { }

    /** {@code cambioKg} negativo si bajó; vacío con menos de dos registros en el rango. */
    public record Peso(List<RegistroPeso> registros, OptionalDouble cambioKg) { }

    /**
     * {@code porSemana}: sesiones de cada semana (de lunes a domingo) que toca el rango; {@code metaSemanal}: días
     * de la respuesta inicial, 0 sin perfil.
     */
    public record Entreno(boolean hayPerfil, List<LocalDate> hechos, int planificados, int racha, int minutos,
                          List<Barra> porSemana, int metaSemanal) { }

    /** {@code kcal}: por día o, en tres meses, promedio por semana de los días anotados. */
    public record ComidaDias(List<Barra> kcal, OptionalInt metaKcal, OptionalInt metaProteina, int diasAnotados, int diasEnMeta,
                             double promedioKcal, double promedioProteina) { }

    public record Agua(List<Barra> vasos, int metaVasos, int diasCumplidos, double promedioVasos) { }
}
