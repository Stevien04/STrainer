package com.apkgym.usecase;

import com.apkgym.domain.Alimento;
import com.apkgym.domain.Comida;
import com.apkgym.domain.Consumo;
import com.apkgym.domain.Eleccion;
import com.apkgym.domain.MetaNutricion;
import com.apkgym.domain.Nutrientes;
import com.apkgym.domain.Perfil;
import com.apkgym.domain.PerfilNutricion;
import com.apkgym.domain.RegistroPeso;
import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Casos de uso de la comida y el agua del día. La meta sale del peso, la estatura y el entrenamiento. */
public final class Nutricion {
    public static final int VASOS_MAXIMO = 30, RECIENTES = 8;

    private final NutricionRepository repositorio;
    private final PesoRepository peso;
    private final EntrenoRepository entreno;
    private final Clock reloj;

    public Nutricion(NutricionRepository repositorio, PesoRepository peso, EntrenoRepository entreno, Clock reloj) {
        this.repositorio = repositorio;
        this.peso = peso;
        this.entreno = entreno;
        this.reloj = reloj;
    }

    public ResumenComida resumen() {
        LocalDate hoy = LocalDate.now(reloj);
        Optional<PerfilNutricion> perfil = repositorio.perfil();
        Optional<Perfil> perfilPeso = peso.perfil();
        List<RegistroPeso> registros = peso.registros();
        boolean faltaPeso = perfilPeso.isEmpty() || registros.isEmpty();

        Optional<MetaNutricion> meta = Optional.empty();
        if (perfil.isPresent() && !faltaPeso) {
            double actual = registros.get(registros.size() - 1).kg();
            meta = Optional.of(MetaNutricion.calcular(perfil.get(), actual, perfilPeso.get().altura(), perfilPeso.get().metaKg(), entreno.perfil()));
        }

        Map<Comida, List<Consumo>> porComida = new EnumMap<>(Comida.class);
        for (Comida c : Comida.values()) porComida.put(c, new ArrayList<>());
        Nutrientes total = Nutrientes.CERO;
        List<Consumo> anotados = repositorio.consumos(hoy);
        for (Consumo c : anotados) {
            porComida.get(c.comida()).add(c);
            total = total.mas(c.nutrientes());
        }
        for (Comida c : Comida.values()) porComida.put(c, List.copyOf(porComida.get(c)));

        int metaVasos = registros.isEmpty() ? MetaNutricion.VASOS_POR_DEFECTO
                : MetaNutricion.vasosAlDia(registros.get(registros.size() - 1).kg(), entreno.perfil().isPresent());
        return new ResumenComida(hoy, perfil, meta, faltaPeso, Map.copyOf(porComida), total, Consumo.margenKcal(anotados),
                repositorio.vasos(hoy), metaVasos, repositorio.recientes(RECIENTES));
    }

    public void guardarPerfil(PerfilNutricion perfil) { repositorio.guardar(perfil); }

    /** Falso si el alimento no tiene esas opciones; entonces no guarda nada. */
    public boolean agregar(Comida comida, Alimento alimento, Eleccion eleccion) {
        if (!alimento.admite(eleccion)) return false;
        repositorio.agregar(Consumo.de(LocalDate.now(reloj), comida, alimento, eleccion));
        return true;
    }

    /** Vuelve a medir algo ya anotado, sin moverlo de día ni de comida. */
    public boolean corregir(Consumo anotado, Alimento alimento, Eleccion eleccion) {
        if (!alimento.admite(eleccion)) return false;
        repositorio.corregir(Consumo.de(anotado.fecha(), anotado.comida(), alimento, eleccion).conId(anotado.id()));
        return true;
    }

    public void quitar(long id) { repositorio.borrarConsumo(id); }

    /** Suma un vaso hoy, hasta {@link #VASOS_MAXIMO}. Devuelve los vasos que quedan. */
    public int sumarVaso() { return cambiarVasos(1); }

    /** Quita un vaso hoy, sin bajar de cero. */
    public int quitarVaso() { return cambiarVasos(-1); }

    private int cambiarVasos(int cambio) {
        LocalDate hoy = LocalDate.now(reloj);
        int vasos = Math.max(0, Math.min(VASOS_MAXIMO, repositorio.vasos(hoy) + cambio));
        repositorio.guardarVasos(hoy, vasos);
        return vasos;
    }
}
