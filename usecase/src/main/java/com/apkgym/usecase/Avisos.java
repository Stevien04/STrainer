package com.apkgym.usecase;

import com.apkgym.domain.Aviso;
import com.apkgym.domain.Pesaje;
import com.apkgym.domain.RegistroPeso;
import com.apkgym.domain.Rutina;
import com.apkgym.domain.Semana;
import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/** Decide qué recordar cada día, como mucho un aviso de cada tipo. */
public final class Avisos {
    /** @param proximoPesaje vacío si todavía no hay ningún peso */
    public record Estado(boolean hayRutinas, Optional<LocalDate> proximoPesaje) { }

    private static final int DIAS_DE_COSTUMBRE = 7;

    private final PesoRepository peso;
    private final EntrenoRepository entreno;
    private final NutricionRepository comida;
    private final Clock reloj;

    public Avisos(PesoRepository peso, EntrenoRepository entreno, NutricionRepository comida, Clock reloj) {
        this.peso = peso;
        this.entreno = entreno;
        this.comida = comida;
        this.reloj = reloj;
    }

    public Estado estado() {
        LocalDate hoy = LocalDate.now(reloj);
        return new Estado(entreno.perfil().isPresent() && entreno.rutinas().stream().anyMatch(r -> !r.dias().isEmpty()),
                pesaje(hoy.plusDays(1)));
    }

    /** Lo que toca avisar hoy, solo de los tipos activos. */
    public List<Aviso> deHoy(Set<Aviso.Tipo> activos, Aviso.Momento momento) {
        LocalDate hoy = LocalDate.now(reloj);
        boolean temprano = momento == Aviso.Momento.MANANA;
        List<Aviso> avisos = new ArrayList<>();
        if (activos.contains(Aviso.Tipo.ENTRENAMIENTO)) entrenamiento(hoy, temprano).ifPresent(avisos::add);
        if (activos.contains(Aviso.Tipo.COMIDA)) comida(hoy, temprano).ifPresent(avisos::add);
        if (activos.contains(Aviso.Tipo.PESAJE) && pesaje(hoy.plusDays(1)).filter(hoy.plusDays(1)::equals).isPresent()) {
            avisos.add(new Aviso(Aviso.Motivo.PESAJE_MANANA));
        }
        return avisos;
    }

    /** Primero lo de hoy, si falta marcarlo; si no, lo que toca mañana. Temprano aún no se reclama: se recuerda. */
    private Optional<Aviso> entrenamiento(LocalDate hoy, boolean temprano) {
        if (entreno.perfil().isEmpty()) return Optional.empty();
        List<Rutina> rutinas = entreno.rutinas();
        Optional<Rutina> deHoy = Semana.de(hoy, rutinas);
        if (deHoy.isPresent() && entreno.sesiones(hoy, hoy).isEmpty()) {
            return deHoy.map(r -> new Aviso(temprano ? Aviso.Motivo.ENTRENO_HOY : Aviso.Motivo.ENTRENO_SIN_MARCAR, r.nombre()));
        }
        return Semana.de(hoy.plusDays(1), rutinas).map(r -> new Aviso(Aviso.Motivo.ENTRENO_MANANA, r.nombre()));
    }

    /** Ayer solo se reclama a quien ya venía anotando, no a quien empezó hoy. */
    private Optional<Aviso> comida(LocalDate hoy, boolean temprano) {
        var dias = comida.totalesPorDia(hoy.minusDays(1 + DIAS_DE_COSTUMBRE), hoy).keySet();
        LocalDate ayer = hoy.minusDays(1);
        boolean faltaHoy = !dias.contains(hoy);
        boolean faltaAyer = !dias.contains(ayer) && dias.stream().anyMatch(d -> d.isBefore(ayer));
        if (temprano && dias.contains(ayer)) return Optional.empty(); // el día recién empieza
        if (faltaAyer && (temprano || !faltaHoy)) return Optional.of(new Aviso(Aviso.Motivo.COMIDA_AYER));
        return faltaHoy ? Optional.of(new Aviso(Aviso.Motivo.COMIDA_HOY)) : Optional.empty();
    }

    private Optional<LocalDate> pesaje(LocalDate desde) {
        List<RegistroPeso> registros = peso.registros();
        return registros.isEmpty() ? Optional.empty()
                : Optional.of(Pesaje.proximo(registros.get(registros.size() - 1).fecha(), peso.metaRitmo(), desde));
    }
}
