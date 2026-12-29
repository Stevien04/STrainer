package com.apkgym.data;

import androidx.annotation.Nullable;
import androidx.room.Dao;
import androidx.room.Query;
import androidx.room.Upsert;

@Dao
interface UsuarioDao {
    @Nullable
    @Query("SELECT * FROM usuario WHERE id = 1")
    UsuarioFila usuario();

    @Upsert
    void guardar(UsuarioFila usuario);
}
