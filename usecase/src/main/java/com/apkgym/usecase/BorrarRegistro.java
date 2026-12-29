package com.apkgym.usecase;

import java.time.LocalDate;
import java.util.EnumSet;
import java.util.Set;

public final class BorrarRegistro {
    private final PesoRepository repositorio;

    public BorrarRegistro(PesoRepository repositorio) { this.repositorio = repositorio; }

    /** El último que queda no se borra: sin él no hay peso actual. */
    public Set<ErrorPeso> ejecutar(LocalDate fecha) {
        if (repositorio.registros().size() <= 1) return EnumSet.of(ErrorPeso.UNICO_REGISTRO);
        repositorio.borrar(fecha);
        return EnumSet.noneOf(ErrorPeso.class);
    }
}
