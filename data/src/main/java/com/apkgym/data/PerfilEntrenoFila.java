package com.apkgym.data;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

/** Una sola fila: las respuestas iniciales. Los textos son nombres de los enums del dominio. */
@Entity(tableName = "perfil_entreno")
class PerfilEntrenoFila {
    @PrimaryKey public int id = 1;
    @NonNull public String disciplina = "";
    @NonNull public String nivel = "";
    public int dias;
    @NonNull public String objetivo = "";
    public int minutos;
}
