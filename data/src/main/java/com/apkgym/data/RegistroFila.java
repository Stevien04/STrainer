package com.apkgym.data;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "registro_peso")
class RegistroFila {
    /** AAAA-MM-DD: ordena igual como texto que como fecha. */
    @PrimaryKey @NonNull public String fecha = "";
    public double kg;
}
