package com.apkgym.data;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

/** Vasos de agua de un día. */
@Entity(tableName = "agua")
class AguaFila {
    /** AAAA-MM-DD */
    @PrimaryKey @NonNull public String fecha = "";
    public int vasos;
}
