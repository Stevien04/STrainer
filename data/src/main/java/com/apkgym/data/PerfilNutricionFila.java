package com.apkgym.data;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

/** Una sola fila: sexo, edad y las kcal propias si la persona las escribió. */
@Entity(tableName = "perfil_nutricion")
class PerfilNutricionFila {
    @PrimaryKey public int id = 1;
    @NonNull public String sexo = "";
    public int edad;
    @Nullable public Integer kcalPropias;
}
