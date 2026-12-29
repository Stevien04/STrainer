package com.apkgym.data;

import androidx.annotation.NonNull;
import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.Index;
import androidx.room.PrimaryKey;

/** Un alimento anotado. Los nutrientes ya vienen multiplicados por las porciones. */
@Entity(tableName = "consumo", indices = @Index("fecha"))
class ConsumoFila {
    @PrimaryKey(autoGenerate = true) public long id;
    /** AAAA-MM-DD */
    @NonNull public String fecha = "";
    @NonNull public String comida = "";
    @NonNull public String alimento = "";
    @NonNull public String porcion = "";
    public double porciones;
    public double kcal;
    public double proteina;
    public double carbos;
    public double grasa;
    /** Desviación relativa posible. Lo anotado antes de la versión 6 queda con un margen general. */
    @ColumnInfo(defaultValue = "0.15") public double margen;
    /** «forma;modo;tamaño;cantidad;gramos;crudo», o vacía si se anotó antes de la versión 6. */
    @NonNull @ColumnInfo(defaultValue = "") public String eleccion = "";
}
