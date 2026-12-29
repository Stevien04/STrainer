package com.apkgym.data;

import androidx.annotation.Nullable;
import androidx.room.Dao;
import androidx.room.Query;
import androidx.room.Transaction;
import androidx.room.Upsert;
import java.util.List;

@Dao
abstract class PesoDao {
    @Nullable
    @Query("SELECT * FROM perfil WHERE id = 1")
    abstract PerfilFila perfil();

    @Query("SELECT * FROM registro_peso ORDER BY fecha")
    abstract List<RegistroFila> registros();

    @Upsert
    abstract void guardar(PerfilFila perfil);

    @Upsert
    abstract void guardar(RegistroFila registro);

    @Transaction
    void guardar(PerfilFila perfil, RegistroFila registro) {
        guardar(perfil);
        guardar(registro);
    }

    @Nullable
    @Query("SELECT * FROM meta_ritmo WHERE id = 1")
    abstract MetaRitmoFila metaRitmo();

    @Upsert
    abstract void guardar(MetaRitmoFila meta);

    @Query("DELETE FROM meta_ritmo")
    abstract void borrarMetaRitmo();

    @Query("DELETE FROM registro_peso WHERE fecha = :fecha")
    abstract void borrar(String fecha);
}
