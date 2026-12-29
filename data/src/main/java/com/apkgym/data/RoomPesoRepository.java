package com.apkgym.data;

import com.apkgym.domain.Altura;
import com.apkgym.domain.MetaRitmo;
import com.apkgym.domain.Perfil;
import com.apkgym.domain.RegistroPeso;
import com.apkgym.usecase.PesoRepository;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

/** Guarda el peso en SQLite. Se debe llamar fuera del hilo principal. */
final class RoomPesoRepository implements PesoRepository {
    private final PesoDao dao;

    RoomPesoRepository(GymDatabase base) { this.dao = base.pesoDao(); }

    @Override public Optional<Perfil> perfil() {
        return Optional.ofNullable(dao.perfil()).map(f -> new Perfil(new Altura(f.alturaMetros), f.metaKg));
    }

    @Override public List<RegistroPeso> registros() {
        return dao.registros().stream()
                .map(f -> new RegistroPeso(LocalDate.parse(f.fecha), f.kg))
                .collect(Collectors.toList());
    }

    @Override public void guardar(Perfil perfil) { dao.guardar(fila(perfil)); }

    @Override public void guardar(RegistroPeso registro) { dao.guardar(fila(registro)); }

    @Override public void guardar(Perfil perfil, RegistroPeso registro) { dao.guardar(fila(perfil), fila(registro)); }

    @Override public void borrar(LocalDate fecha) { dao.borrar(fecha.toString()); }

    @Override public Optional<MetaRitmo> metaRitmo() {
        return Optional.ofNullable(dao.metaRitmo())
                .filter(f -> MetaRitmo.esValida(f.kg, MetaRitmo.Cada.valueOf(f.cada))) // guardada con límites anteriores
                .map(f -> new MetaRitmo(f.kg, MetaRitmo.Cada.valueOf(f.cada)));
    }

    @Override public void guardar(MetaRitmo meta) {
        MetaRitmoFila f = new MetaRitmoFila();
        f.kg = meta.kg();
        f.cada = meta.cada().name();
        dao.guardar(f);
    }

    @Override public void borrarMetaRitmo() { dao.borrarMetaRitmo(); }

    private static PerfilFila fila(Perfil perfil) {
        PerfilFila f = new PerfilFila();
        f.alturaMetros = perfil.altura().metros();
        f.metaKg = perfil.metaKg();
        return f;
    }

    private static RegistroFila fila(RegistroPeso registro) {
        RegistroFila f = new RegistroFila();
        f.fecha = registro.fecha().toString();
        f.kg = registro.kg();
        return f;
    }
}
