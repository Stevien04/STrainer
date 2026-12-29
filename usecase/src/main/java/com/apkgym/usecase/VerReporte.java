package com.apkgym.usecase;

import com.apkgym.domain.Consumo;
import com.apkgym.domain.Perfil;
import com.apkgym.domain.Rango;
import com.apkgym.domain.RegistroPeso;
import com.apkgym.usecase.DatosReporte.Parte;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.OptionalDouble;
import java.util.Set;

/** Reúne los datos de un reporte de comida, entrenamiento y progreso. */
public final class VerReporte {
    private final PesoRepository peso;
    private final EntrenoRepository entreno;
    private final NutricionRepository nutricion;
    private final Nutricion metas;
    private final VerProgreso progreso;
    private final DatosUsuario usuario;

    public VerReporte(PesoRepository peso, EntrenoRepository entreno, NutricionRepository nutricion, Nutricion metas, VerProgreso progreso, DatosUsuario usuario) {
        this.peso = peso;
        this.entreno = entreno;
        this.nutricion = nutricion;
        this.metas = metas;
        this.progreso = progreso;
        this.usuario = usuario;
    }

    public DatosReporte ver(Rango rango, Set<Parte> partes) {
        if (partes.isEmpty()) throw new IllegalArgumentException("Reporte sin partes");
        ResumenProgreso resumen = progreso.ver(rango);
        LocalDate desde = resumen.desde(), hoy = resumen.hoy();
        boolean conEntreno = partes.contains(Parte.ENTRENAMIENTO);

        List<Consumo> consumos = new ArrayList<>();
        if (partes.contains(Parte.COMIDA)) {
            for (LocalDate dia : nutricion.totalesPorDia(desde, hoy).keySet().stream().sorted().toList()) {
                List<Consumo> delDia = new ArrayList<>(nutricion.consumos(dia));
                delDia.sort(Comparator.comparing(Consumo::comida)); // estable: dentro de cada comida, como se anotó
                consumos.addAll(delDia);
            }
        }
        List<RegistroPeso> registros = peso.registros();
        Optional<Perfil> perfil = peso.perfil();
        return new DatosReporte(EnumSet.copyOf(partes), resumen, usuario.ver(),
                registros.isEmpty() ? Optional.empty() : Optional.of(registros.get(registros.size() - 1)),
                perfil.isPresent() ? OptionalDouble.of(perfil.get().metaKg()) : OptionalDouble.empty(),
                entreno.perfil(), conEntreno ? entreno.rutinas() : List.of(), conEntreno ? entreno.sesiones(desde, hoy) : List.of(),
                metas.resumen().meta(), List.copyOf(consumos));
    }
}
