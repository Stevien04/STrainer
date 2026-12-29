package com.apkgym.data;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "rutina")
class RutinaFila {
    @PrimaryKey(autoGenerate = true) public long id;
    @NonNull public String nombre = "";
    /** Bit 0 = lunes … bit 6 = domingo. */
    public int dias;
    /** Cuánto demora; null si no lo dijo. */
    @Nullable public Integer minutos;
}
