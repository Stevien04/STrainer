package com.apkgym.data;

import com.apkgym.domain.Ejercicio;
import com.apkgym.domain.PerfilEntreno;
import com.apkgym.domain.Rutina;
import com.apkgym.domain.Sesion;
import java.time.LocalDate;
import com.apkgym.usecase.EntrenoRepository;
import java.time.DayOfWeek;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalDouble;
import java.util.OptionalInt;
import java.util.Set;

/** Guarda el entrenamiento en SQLite. Se debe llamar fuera del hilo principal. */
final class RoomEntrenoRepository implements EntrenoRepository {
    private final EntrenoDao dao;

    RoomEntrenoRepository(GymDatabase base) { this.dao = base.entrenoDao(); }

    @Override public Optional<PerfilEntreno> perfil() {
        return Optional.ofNullable(dao.perfil()).map(f -> new PerfilEntreno(PerfilEntreno.Disciplina.valueOf(f.disciplina),
                PerfilEntreno.Nivel.valueOf(f.nivel), f.dias, PerfilEntreno.Objetivo.valueOf(f.objetivo), f.minutos));
    }

    @Override public void guardar(PerfilEntreno perfil) {
        PerfilEntrenoFila f = new PerfilEntrenoFila();
        f.disciplina = perfil.disciplina().name();
        f.nivel = perfil.nivel().name();
        f.dias = perfil.diasPorSemana();
        f.objetivo = perfil.objetivo().name();
        f.minutos = perfil.minutos();
        dao.guardar(f);
    }

    @Override public List<Rutina> rutinas() {
        Map<Long, List<Ejercicio>> porRutina = new HashMap<>();
        for (EjercicioFila e : dao.ejercicios()) {
            porRutina.computeIfAbsent(e.rutinaId, k -> new ArrayList<>()).add(new Ejercicio(e.nombre, e.series, e.cantidad,
                    Ejercicio.Medida.valueOf(e.medida), e.kg == null ? OptionalDouble.empty() : OptionalDouble.of(e.kg)));
        }
        List<Rutina> rutinas = new ArrayList<>();
        for (RutinaFila r : dao.rutinas()) {
            rutinas.add(new Rutina(r.id, r.nombre, dias(r.dias), porRutina.getOrDefault(r.id, List.of()),
                    r.minutos == null ? OptionalInt.empty() : OptionalInt.of(r.minutos)));
        }
        return rutinas;
    }

    @Override public long guardar(Rutina rutina) {
        RutinaFila fila = new RutinaFila();
        fila.id = rutina.id();
        fila.nombre = rutina.nombre();
        fila.dias = bits(rutina.dias());
        fila.minutos = rutina.minutos().isPresent() ? rutina.minutos().getAsInt() : null;
        List<EjercicioFila> ejercicios = new ArrayList<>();
        for (int i = 0; i < rutina.ejercicios().size(); i++) {
            Ejercicio e = rutina.ejercicios().get(i);
            EjercicioFila f = new EjercicioFila();
            f.posicion = i;
            f.nombre = e.nombre();
            f.series = e.series();
            f.cantidad = e.cantidad();
            f.medida = e.medida().name();
            f.kg = e.kg().isPresent() ? e.kg().getAsDouble() : null;
            ejercicios.add(f);
        }
        return dao.guardar(fila, ejercicios);
    }

    @Override public void borrarRutina(long id) { dao.borrarRutina(id); }

    private static int bits(Set<DayOfWeek> dias) {
        int b = 0;
        for (DayOfWeek d : dias) b |= 1 << (d.getValue() - 1);
        return b;
    }

    private static Set<DayOfWeek> dias(int bits) {
        Set<DayOfWeek> dias = EnumSet.noneOf(DayOfWeek.class);
        for (DayOfWeek d : DayOfWeek.values()) if ((bits & 1 << (d.getValue() - 1)) != 0) dias.add(d);
        return dias;
    }

    @Override public List<Sesion> sesiones(LocalDate desde, LocalDate hasta) {
        List<Sesion> lista = new ArrayList<>();
        for (SesionFila f : dao.sesiones(desde.toString(), hasta.toString())) lista.add(new Sesion(LocalDate.parse(f.fecha), f.rutina, f.minutos));
        return lista;
    }

    @Override public void guardar(Sesion sesion) {
        SesionFila f = new SesionFila();
        f.fecha = sesion.fecha().toString();
        f.rutina = sesion.rutina();
        f.minutos = sesion.minutos();
        dao.guardar(f);
    }

    @Override public void borrarSesion(LocalDate fecha) { dao.borrarSesion(fecha.toString()); }
}
