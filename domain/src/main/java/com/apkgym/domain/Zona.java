package com.apkgym.domain;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Los ejercicios de una rutina que trabajan la misma parte del cuerpo.
 *
 * @param grupo      vacío para los que la persona escribió a mano: no están en el catálogo
 * @param posiciones lugar de cada uno en la rutina, en su orden
 */
public record Zona(Optional<Catalogo.Grupo> grupo, List<Integer> posiciones) {
    /** Solo las zonas con algún ejercicio, en el orden del catálogo y al final los propios. */
    public static List<Zona> de(List<Ejercicio> ejercicios) {
        List<Zona> zonas = new ArrayList<>();
        for (Catalogo.Grupo g : Catalogo.Grupo.values()) agregar(zonas, ejercicios, Optional.of(g));
        agregar(zonas, ejercicios, Optional.empty());
        return zonas;
    }

    private static void agregar(List<Zona> zonas, List<Ejercicio> ejercicios, Optional<Catalogo.Grupo> grupo) {
        List<Integer> posiciones = new ArrayList<>();
        for (int i = 0; i < ejercicios.size(); i++) {
            if (Catalogo.conNombre(ejercicios.get(i).nombre()).map(Catalogo.Base::grupo).equals(grupo)) posiciones.add(i);
        }
        if (!posiciones.isEmpty()) zonas.add(new Zona(grupo, List.copyOf(posiciones)));
    }
}
