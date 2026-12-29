package com.apkgym.domain;

import java.time.LocalDate;
import java.util.Optional;

/** Cuándo toca volver a pesarse: cada semana o cada mes, según la meta que eligió la persona. */
public final class Pesaje {
    private Pesaje() { }

    /** El primer pesaje desde ese día, contado a partir del último registro. Sin meta, cada semana. */
    public static LocalDate proximo(LocalDate ultimo, Optional<MetaRitmo> meta, LocalDate desde) {
        boolean mensual = meta.map(m -> m.cada() == MetaRitmo.Cada.MES).orElse(false);
        for (int i = 1; ; i++) {
            LocalDate toca = mensual ? ultimo.plusMonths(i) : ultimo.plusWeeks(i);
            if (!toca.isBefore(desde)) return toca;
        }
    }
}
