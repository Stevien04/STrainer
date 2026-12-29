package com.apkgym.data;

import androidx.annotation.Nullable;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;
import androidx.room.Upsert;
import java.util.List;

@Dao
interface NutricionDao {
    @Nullable
    @Query("SELECT * FROM perfil_nutricion WHERE id = 1")
    PerfilNutricionFila perfil();

    @Upsert
    void guardar(PerfilNutricionFila perfil);

    @Query("SELECT * FROM consumo WHERE fecha = :fecha ORDER BY id")
    List<ConsumoFila> consumos(String fecha);

    @Insert
    long agregar(ConsumoFila consumo);

    @Update
    void corregir(ConsumoFila consumo);

    @Query("DELETE FROM consumo WHERE id = :id")
    void borrarConsumo(long id);

    @Nullable
    @Query("SELECT vasos FROM agua WHERE fecha = :fecha")
    Integer vasos(String fecha);

    @Upsert
    void guardar(AguaFila agua);

    @Query("SELECT alimento FROM consumo GROUP BY alimento ORDER BY MAX(id) DESC LIMIT :limite")
    List<String> recientes(int limite);

    @Query("SELECT fecha, SUM(kcal) AS kcal, SUM(proteina) AS proteina, SUM(carbos) AS carbos, SUM(grasa) AS grasa FROM consumo WHERE fecha BETWEEN :desde AND :hasta GROUP BY fecha ORDER BY fecha")
    List<TotalDia> totalesPorDia(String desde, String hasta);

    @Query("SELECT * FROM agua WHERE fecha BETWEEN :desde AND :hasta AND vasos > 0 ORDER BY fecha")
    List<AguaFila> vasosPorDia(String desde, String hasta);
}
