package com.apkgym.usecase;

import com.apkgym.domain.Consumo;
import com.apkgym.domain.Nutrientes;
import java.util.Map;
import com.apkgym.domain.PerfilNutricion;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/** Lo que la comida y el agua necesitan guardar. La implementación vive en el módulo data. */
public interface NutricionRepository {
    Optional<PerfilNutricion> perfil();

    void guardar(PerfilNutricion perfil);

    /** En el orden en que se anotaron. */
    List<Consumo> consumos(LocalDate fecha);

    /** Devuelve el id nuevo. */
    long agregar(Consumo consumo);

    /** Reemplaza el que tiene el mismo id. */
    void corregir(Consumo consumo);

    void borrarConsumo(long id);

    int vasos(LocalDate fecha);

    void guardarVasos(LocalDate fecha, int vasos);

    /** Nombres de los últimos alimentos anotados, sin repetir, del más reciente al más antiguo. */
    List<String> recientes(int limite);

    /** Lo comido cada día del rango que tiene algo anotado. */
    Map<LocalDate, Nutrientes> totalesPorDia(LocalDate desde, LocalDate hasta);

    /** Vasos de cada día del rango que tiene alguno. */
    Map<LocalDate, Integer> vasosPorDia(LocalDate desde, LocalDate hasta);
}
