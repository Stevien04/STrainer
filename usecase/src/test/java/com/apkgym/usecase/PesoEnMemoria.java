package com.apkgym.usecase;

import com.apkgym.domain.MetaRitmo;
import com.apkgym.domain.Perfil;
import com.apkgym.domain.RegistroPeso;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.TreeMap;

final class PesoEnMemoria implements PesoRepository {
    private Perfil perfil;
    private MetaRitmo meta;
    private final TreeMap<LocalDate, RegistroPeso> registros = new TreeMap<>();

    @Override public Optional<Perfil> perfil() { return Optional.ofNullable(perfil); }
    @Override public List<RegistroPeso> registros() { return List.copyOf(registros.values()); }
    @Override public void guardar(Perfil p) { perfil = p; }
    @Override public void guardar(RegistroPeso r) { registros.put(r.fecha(), r); }
    @Override public void guardar(Perfil p, RegistroPeso r) { guardar(p); guardar(r); }
    @Override public void borrar(LocalDate fecha) { registros.remove(fecha); }
    @Override public Optional<MetaRitmo> metaRitmo() { return Optional.ofNullable(meta); }
    @Override public void guardar(MetaRitmo m) { meta = m; }
    @Override public void borrarMetaRitmo() { meta = null; }
}
