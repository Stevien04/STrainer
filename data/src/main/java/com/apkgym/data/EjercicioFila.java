package com.apkgym.data;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Index;
import androidx.room.PrimaryKey;

/** Se borra con su rutina. */
@Entity(tableName = "ejercicio",
        foreignKeys = @ForeignKey(entity = RutinaFila.class, parentColumns = "id", childColumns = "rutinaId", onDelete = ForeignKey.CASCADE),
        indices = @Index("rutinaId"))
class EjercicioFila {
    @PrimaryKey(autoGenerate = true) public long id;
    public long rutinaId;
    public int posicion;
    @NonNull public String nombre = "";
    public int series;
    public int cantidad;
    @NonNull public String medida = "";
    @Nullable public Double kg;
}
