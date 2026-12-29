package com.apkgym.usecase;

import com.apkgym.domain.RegistroPeso;
import java.time.Clock;
import java.time.LocalDate;
import java.util.EnumSet;
import java.util.Set;

public final class RegistrarPeso {
    private final PesoRepository repositorio;
    private final Clock reloj;

    public RegistrarPeso(PesoRepository repositorio, Clock reloj) {
        this.repositorio = repositorio;
        this.reloj = reloj;
    }

    /** @param confirmado para aceptar un cambio que antes devolvió CAMBIO_POR_CONFIRMAR */
    public Set<ErrorPeso> ejecutar(double kg, LocalDate fecha, boolean confirmado) {
        Set<ErrorPeso> errores = EnumSet.noneOf(ErrorPeso.class);
        if (!RegistroPeso.esValido(kg)) errores.add(ErrorPeso.PESO_INVALIDO);
        if (fecha.isAfter(LocalDate.now(reloj))) errores.add(ErrorPeso.FECHA_FUTURA);
        if (!errores.isEmpty()) return errores;

        RegistroPeso nuevo = new RegistroPeso(fecha, kg);
        repositorio.perfil().ifPresent(p -> ValidarPeso.conAltura(kg, p.altura(), errores));
        if (errores.isEmpty()) ValidarPeso.conHistorial(nuevo, repositorio.registros(), confirmado, errores);
        if (errores.isEmpty()) repositorio.guardar(nuevo);
        return errores;
    }
}
