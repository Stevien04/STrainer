package com.apkgym.data;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

/** Una sola fila, o ninguna si no ha elegido meta. */
@Entity(tableName = "meta_ritmo")
class MetaRitmoFila {
    @PrimaryKey public int id = 1;
    public double kg;
    /** Nombre de MetaRitmo.Cada. */
    @NonNull public String cada = "";
}
