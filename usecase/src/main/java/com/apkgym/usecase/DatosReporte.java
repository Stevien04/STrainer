package com.apkgym.usecase;

import com.apkgym.domain.Consumo;
import com.apkgym.domain.MetaNutricion;
import com.apkgym.domain.PerfilEntreno;
import com.apkgym.domain.RegistroPeso;
import com.apkgym.domain.Rutina;
import com.apkgym.domain.Sesion;
import java.util.List;
import java.util.Optional;
import java.util.OptionalDouble;
import java.util.Set;

/**
 * Todo lo que puede contar un reporte. Las listas de las partes que no se pidieron vienen vacías.
 *
 * @param ultimoPeso el más reciente, aunque sea de antes del rango
 */
public record DatosReporte(Set<Parte> partes, ResumenProgreso progreso, DatosUsuario.Datos persona, Optional<RegistroPeso> ultimoPeso,
                           OptionalDouble metaKg, Optional<PerfilEntreno> entreno, List<Rutina> rutinas, List<Sesion> sesiones,
                           Optional<MetaNutricion> meta, List<Consumo> consumos) {
    public enum Parte { COMIDA, ENTRENAMIENTO, PROGRESO }
}
