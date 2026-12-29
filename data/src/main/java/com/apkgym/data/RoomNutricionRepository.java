package com.apkgym.data;

import com.apkgym.domain.Comida;
import com.apkgym.domain.Consumo;
import com.apkgym.domain.Eleccion;
import com.apkgym.domain.Nutrientes;
import com.apkgym.domain.PerfilNutricion;
import com.apkgym.usecase.NutricionRepository;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.Optional;
import java.util.OptionalInt;

/** Guarda la comida y el agua en SQLite. Se debe llamar fuera del hilo principal. */
final class RoomNutricionRepository implements NutricionRepository {
    private final NutricionDao dao;

    RoomNutricionRepository(GymDatabase base) { this.dao = base.nutricionDao(); }

    @Override public Optional<PerfilNutricion> perfil() {
        return Optional.ofNullable(dao.perfil()).map(f -> new PerfilNutricion(PerfilNutricion.Sexo.valueOf(f.sexo), f.edad,
                f.kcalPropias == null ? OptionalInt.empty() : OptionalInt.of(f.kcalPropias)));
    }

    @Override public void guardar(PerfilNutricion perfil) {
        PerfilNutricionFila f = new PerfilNutricionFila();
        f.sexo = perfil.sexo().name();
        f.edad = perfil.edad();
        f.kcalPropias = perfil.kcalPropias().isPresent() ? perfil.kcalPropias().getAsInt() : null;
        dao.guardar(f);
    }

    @Override public List<Consumo> consumos(LocalDate fecha) {
        List<Consumo> lista = new ArrayList<>();
        for (ConsumoFila f : dao.consumos(fecha.toString())) {
            lista.add(new Consumo(f.id, LocalDate.parse(f.fecha), Comida.valueOf(f.comida), f.alimento, f.porcion, f.porciones,
                    new Nutrientes(f.kcal, f.proteina, f.carbos, f.grasa), f.margen, eleccion(f.eleccion)));
        }
        return lista;
    }

    @Override public long agregar(Consumo c) { return dao.agregar(fila(c)); }

    @Override public void corregir(Consumo c) { dao.corregir(fila(c)); }

    private static ConsumoFila fila(Consumo c) {
        ConsumoFila f = new ConsumoFila();
        f.id = c.id();
        f.fecha = c.fecha().toString();
        f.comida = c.comida().name();
        f.alimento = c.alimento();
        f.porcion = c.porcion();
        f.porciones = c.porciones();
        f.kcal = c.nutrientes().kcal();
        f.proteina = c.nutrientes().proteina();
        f.carbos = c.nutrientes().carbos();
        f.grasa = c.nutrientes().grasa();
        f.margen = c.margen();
        f.eleccion = c.eleccion().map(e -> e.forma() + ";" + e.modo() + ";" + e.tamano() + ";" + e.cantidad() + ";" + e.gramos() + ";" + e.crudo()).orElse("");
        return f;
    }

    private static Optional<Eleccion> eleccion(String texto) {
        if (texto.isEmpty()) return Optional.empty();
        String[] p = texto.split(";");
        return Optional.of(new Eleccion(Integer.parseInt(p[0]), Integer.parseInt(p[1]), Integer.parseInt(p[2]),
                Double.parseDouble(p[3]), Double.parseDouble(p[4]), Boolean.parseBoolean(p[5])));
    }

    @Override public void borrarConsumo(long id) { dao.borrarConsumo(id); }

    @Override public int vasos(LocalDate fecha) {
        Integer v = dao.vasos(fecha.toString());
        return v == null ? 0 : v;
    }

    @Override public void guardarVasos(LocalDate fecha, int vasos) {
        AguaFila f = new AguaFila();
        f.fecha = fecha.toString();
        f.vasos = vasos;
        dao.guardar(f);
    }

    @Override public List<String> recientes(int limite) { return dao.recientes(limite); }

    @Override public Map<LocalDate, Nutrientes> totalesPorDia(LocalDate desde, LocalDate hasta) {
        Map<LocalDate, Nutrientes> dias = new TreeMap<>();
        for (TotalDia t : dao.totalesPorDia(desde.toString(), hasta.toString()))
            dias.put(LocalDate.parse(t.fecha), new Nutrientes(t.kcal, t.proteina, t.carbos, t.grasa));
        return dias;
    }

    @Override public Map<LocalDate, Integer> vasosPorDia(LocalDate desde, LocalDate hasta) {
        Map<LocalDate, Integer> dias = new TreeMap<>();
        for (AguaFila a : dao.vasosPorDia(desde.toString(), hasta.toString())) dias.put(LocalDate.parse(a.fecha), a.vasos);
        return dias;
    }
}
