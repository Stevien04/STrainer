package com.apkgym.data;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

/** Un entrenamiento hecho; uno por día. */
@Entity(tableName = "sesion")
class SesionFila {
    /** AAAA-MM-DD */
    @PrimaryKey @NonNull public String fecha = "";
    @NonNull public String rutina = "";
    public int minutos;
}
