package com.apkgym.usecase;

import com.apkgym.domain.PerfilEntreno;
import com.apkgym.domain.Rutina;
import com.apkgym.domain.Sesion;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/** Lo que el entrenamiento necesita guardar. La implementación vive fuera (módulo data). */
public interface EntrenoRepository {
    Optional<PerfilEntreno> perfil();

    void guardar(PerfilEntreno perfil);

    /** En el orden en que se crearon. */
    List<Rutina> rutinas();

    /** Crea la rutina si su id es 0; si no, la reemplaza con todos sus ejercicios. Devuelve el id. */
    long guardar(Rutina rutina);

    void borrarRutina(long id);

    /** Ordenadas por fecha, ambos extremos incluidos. */
    List<Sesion> sesiones(LocalDate desde, LocalDate hasta);

    /** Reemplaza la sesión de ese día si ya había una. */
    void guardar(Sesion sesion);

    void borrarSesion(LocalDate fecha);
}
