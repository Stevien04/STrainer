package com.apkgym.data;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

/** Una sola fila: la app es de una persona. */
@Entity(tableName = "usuario")
class UsuarioFila {
    @PrimaryKey public int id = 1;
    @NonNull public String nombre = "";
    @NonNull public String apellido = "";
    @NonNull public String correo = "";
    @NonNull @ColumnInfo(defaultValue = "") public String pais = "";
    @Nullable public Double alturaMetros;
}
