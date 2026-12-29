package com.apkgym.data;

import androidx.annotation.Nullable;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Transaction;
import androidx.room.Upsert;
import java.util.List;

@Dao
abstract class EntrenoDao {
    @Nullable
    @Query("SELECT * FROM perfil_entreno WHERE id = 1")
    abstract PerfilEntrenoFila perfil();

    @Upsert
    abstract void guardar(PerfilEntrenoFila perfil);

    @Query("SELECT * FROM rutina ORDER BY id")
    abstract List<RutinaFila> rutinas();

    @Query("SELECT * FROM ejercicio ORDER BY rutinaId, posicion")
    abstract List<EjercicioFila> ejercicios();

    @Upsert
    abstract long guardar(RutinaFila rutina);

    @Insert
    abstract void insertar(List<EjercicioFila> ejercicios);

    @Query("DELETE FROM ejercicio WHERE rutinaId = :rutinaId")
    abstract void borrarEjercicios(long rutinaId);

    @Query("DELETE FROM rutina WHERE id = :id")
    abstract void borrarRutina(long id);

    @Query("SELECT * FROM sesion WHERE fecha BETWEEN :desde AND :hasta ORDER BY fecha")
    abstract List<SesionFila> sesiones(String desde, String hasta);

    @Upsert
    abstract void guardar(SesionFila sesion);

    @Query("DELETE FROM sesion WHERE fecha = :fecha")
    abstract void borrarSesion(String fecha);

    /** La rutina y sus ejercicios, o nada. */
    @Transaction
    long guardar(RutinaFila rutina, List<EjercicioFila> ejercicios) {
        long devuelto = guardar(rutina);
        long id = rutina.id != 0 ? rutina.id : devuelto;
        borrarEjercicios(id);
        for (EjercicioFila e : ejercicios) e.rutinaId = id;
        insertar(ejercicios);
        return id;
    }
}
