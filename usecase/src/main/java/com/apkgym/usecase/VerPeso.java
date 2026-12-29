package com.apkgym.usecase;

import com.apkgym.domain.Imc;
import com.apkgym.domain.MetaRitmo;
import com.apkgym.domain.Perfil;
import com.apkgym.domain.Periodo;
import com.apkgym.domain.PuntoProgreso;
import com.apkgym.domain.RegistroPeso;
import com.apkgym.domain.RitmoReal;
import com.apkgym.domain.RitmoSemanal;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.OptionalDouble;
import java.util.stream.Collectors;

public final class VerPeso {
    private static final int RECIENTES = 7;

    private final PesoRepository repositorio;
    private final Clock reloj;

    public VerPeso(PesoRepository repositorio, Clock reloj) {
        this.repositorio = repositorio;
        this.reloj = reloj;
    }

    /** Vacío mientras la persona no haya puesto sus datos. */
    public Optional<ResumenPeso> resumen() {
        List<RegistroPeso> registros = repositorio.registros();
        if (registros.isEmpty()) return Optional.empty();
        return repositorio.perfil().map(perfil -> resumir(perfil, registros));
    }

    /** Los últimos periodos, del más antiguo al más reciente. */
    public List<PuntoProgreso> progreso(Periodo periodo) {
        return ultimos(PuntoProgreso.agrupar(repositorio.registros(), periodo));
    }

    private ResumenPeso resumir(Perfil perfil, List<RegistroPeso> registros) {
        double inicial = registros.get(0).kg();
        RegistroPeso ultimo = registros.get(registros.size() - 1);
        double actual = ultimo.kg();
        Optional<RitmoSemanal> ritmo = RitmoSemanal.para(actual, perfil);
        Optional<MetaRitmo> meta = repositorio.metaRitmo();
        LocalDate hoy = LocalDate.now(reloj);
        return new ResumenPeso(perfil, inicial, actual, ultimo.fecha(), cambioSemana(registros),
                perfil.avance(inicial, actual), Imc.de(actual, perfil.altura()), perfil.altura().rangoIndicado(),
                ritmo, meta, ritmo.flatMap(r -> meta.map(m -> m.llegada(r.faltaKg(), hoy))),
                ritmo.flatMap(r -> RitmoReal.de(registros, r, meta, hoy)), ultimos(registros));
    }

    private OptionalDouble cambioSemana(List<RegistroPeso> registros) {
        LocalDate desde = LocalDate.now(reloj).minusDays(7);
        List<RegistroPeso> semana = registros.stream().filter(r -> !r.fecha().isBefore(desde)).collect(Collectors.toList());
        return semana.size() < 2 ? OptionalDouble.empty()
                : OptionalDouble.of(semana.get(semana.size() - 1).kg() - semana.get(0).kg());
    }

    private static <T> List<T> ultimos(List<T> lista) {
        return List.copyOf(lista.subList(Math.max(0, lista.size() - RECIENTES), lista.size()));
    }
}
