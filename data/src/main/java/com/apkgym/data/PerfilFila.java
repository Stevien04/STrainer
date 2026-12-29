package com.apkgym.data;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

/** Una sola fila: la app es de una persona. */
@Entity(tableName = "perfil")
class PerfilFila {
    @PrimaryKey public int id = 1;
    public double alturaMetros;
    public double metaKg;
}
