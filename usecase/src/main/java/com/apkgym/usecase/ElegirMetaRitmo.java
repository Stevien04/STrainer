package com.apkgym.usecase;

import com.apkgym.domain.MetaRitmo;
import com.apkgym.domain.RegistroPeso;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/** La persona elige, cambia o quita cuánto quiere avanzar por semana o por mes. */
public final class ElegirMetaRitmo {
    private final PesoRepository repositorio;

    public ElegirMetaRitmo(PesoRepository repositorio) { this.repositorio = repositorio; }

    public Set<ErrorPeso> ejecutar(double kg, MetaRitmo.Cada cada) {
        if (!MetaRitmo.esValida(kg, cada)) return EnumSet.of(ErrorPeso.RITMO_INVALIDO);
        if (kg > falta() + 0.05) return EnumSet.of(ErrorPeso.RITMO_SUPERA_LO_QUE_FALTA);
        repositorio.guardar(new MetaRitmo(kg, cada));
        return EnumSet.noneOf(ErrorPeso.class);
    }

    /** Kilos hasta el peso destinado. */
    private double falta() {
        List<RegistroPeso> registros = repositorio.registros();
        return repositorio.perfil().filter(p -> !registros.isEmpty())
                .map(p -> Math.abs(registros.get(registros.size() - 1).kg() - p.metaKg())).orElse(0.0);
    }

    public Set<ErrorPeso> quitar() {
        repositorio.borrarMetaRitmo();
        return EnumSet.noneOf(ErrorPeso.class);
    }
}
