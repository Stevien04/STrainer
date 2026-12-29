package com.apkgym.usecase;

import com.apkgym.domain.MetaRitmo;
import com.apkgym.domain.Perfil;
import com.apkgym.domain.RegistroPeso;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/** Lo que los casos de uso necesitan guardar. La implementación vive fuera (módulo data). */
public interface PesoRepository {
    Optional<Perfil> perfil();

    /** Ordenados por fecha, del más antiguo al más reciente. */
    List<RegistroPeso> registros();

    void guardar(Perfil perfil);

    /** Reemplaza el registro de esa fecha si ya existe. */
    void guardar(RegistroPeso registro);

    /** Guarda ambos o ninguno. */
    void guardar(Perfil perfil, RegistroPeso registro);

    void borrar(LocalDate fecha);

    Optional<MetaRitmo> metaRitmo();

    void guardar(MetaRitmo meta);

    void borrarMetaRitmo();
}
