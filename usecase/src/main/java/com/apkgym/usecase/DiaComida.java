package com.apkgym.usecase;

import com.apkgym.domain.Nutrientes;
import java.time.LocalDate;
import java.util.Map;

/** Lo comido el día elegido y su semana, de lunes a domingo. En {@code semana} solo están los días con algo anotado. */
public record DiaComida(ResumenComida resumen, LocalDate hoy, LocalDate lunes, Map<LocalDate, Nutrientes> semana) {
    public boolean esHoy() { return resumen.fecha().equals(hoy); }
}
