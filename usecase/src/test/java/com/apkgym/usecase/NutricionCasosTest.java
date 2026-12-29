package com.apkgym.usecase;

import static org.junit.Assert.*;

import com.apkgym.domain.Altura;
import com.apkgym.domain.CatalogoAlimentos;
import com.apkgym.domain.Comida;
import com.apkgym.domain.Consumo;
import com.apkgym.domain.Perfil;
import com.apkgym.domain.PerfilNutricion;
import com.apkgym.domain.RegistroPeso;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;
import org.junit.Test;

public class NutricionCasosTest {
    static final class NutricionEnMemoria implements NutricionRepository {
        PerfilNutricion perfil;
        final List<Consumo> consumos = new ArrayList<>();
        final Map<LocalDate, Integer> vasos = new HashMap<>();
        long siguiente = 1;

        @Override public Optional<PerfilNutricion> perfil() { return Optional.ofNullable(perfil); }
        @Override public void guardar(PerfilNutricion p) { perfil = p; }
        @Override public List<Consumo> consumos(LocalDate f) { return consumos.stream().filter(c -> c.fecha().equals(f)).toList(); }
        @Override public long agregar(Consumo c) {
            long id = siguiente++;
            consumos.add(c.conId(id));
            return id;
        }
        @Override public void corregir(Consumo c) { consumos.replaceAll(x -> x.id() == c.id() ? c : x); }
        @Override public void borrarConsumo(long id) { consumos.removeIf(c -> c.id() == id); }
        @Override public int vasos(LocalDate f) { return vasos.getOrDefault(f, 0); }
        @Override public void guardarVasos(LocalDate f, int v) { vasos.put(f, v); }
        @Override public Map<LocalDate, com.apkgym.domain.Nutrientes> totalesPorDia(LocalDate desde, LocalDate hasta) {
            Map<LocalDate, com.apkgym.domain.Nutrientes> m = new java.util.TreeMap<>();
            for (Consumo c : consumos) if (!c.fecha().isBefore(desde) && !c.fecha().isAfter(hasta))
                m.merge(c.fecha(), c.nutrientes(), com.apkgym.domain.Nutrientes::mas);
            return m;
        }
        @Override public Map<LocalDate, Integer> vasosPorDia(LocalDate desde, LocalDate hasta) {
            Map<LocalDate, Integer> m = new java.util.TreeMap<>();
            vasos.forEach((f, v) -> { if (!f.isBefore(desde) && !f.isAfter(hasta) && v > 0) m.put(f, v); });
            return m;
        }
        @Override public List<String> recientes(int limite) {
            LinkedHashSet<String> r = new LinkedHashSet<>();
            for (int i = consumos.size() - 1; i >= 0 && r.size() < limite; i--) r.add(consumos.get(i).alimento());
            return List.copyOf(r);
        }
    }

    private final Clock reloj = Clock.fixed(Instant.parse("2026-12-21T12:00:00Z"), ZoneOffset.UTC);
    private final NutricionEnMemoria repo = new NutricionEnMemoria();
    private final PesoEnMemoria peso = new PesoEnMemoria();
    private final Nutricion casos = new Nutricion(repo, peso, new EntrenamientoTest.EntrenoEnMemoria(), reloj);

    @Test public void cadaDiaConSuSemana() {
        LocalDate hoy = LocalDate.of(2026, 12, 21), domingo = hoy.minusDays(1); // hoy es lunes
        com.apkgym.domain.Alimento huevo = CatalogoAlimentos.buscar("huevo").get(0);
        casos.agregar(domingo, Comida.CENA, huevo, huevo.inicial());
        casos.agregar(hoy.plusDays(3), Comida.DESAYUNO, huevo, huevo.inicial());
        assertEquals("un día futuro se anota hoy", 1, repo.consumos(hoy).size());

        DiaComida d = casos.dia(domingo);
        assertFalse(d.esHoy());
        assertEquals(LocalDate.of(2026, 12, 14), d.lunes());
        assertEquals(java.util.Set.of(domingo), d.semana().keySet());
        assertTrue(d.resumen().anotada(Comida.CENA));
        assertTrue(casos.dia(hoy.plusDays(9)).esHoy());
        assertEquals(java.util.Set.of(hoy), casos.dia(hoy).semana().keySet());
    }

    @Test public void sinPesoNoHayMetaYElAguaUsaOchoVasos() {
        repo.guardar(new PerfilNutricion(PerfilNutricion.Sexo.MUJER, 25, OptionalInt.empty()));
        ResumenComida r = casos.resumen();
        assertTrue(r.faltaPeso());
        assertTrue(r.meta().isEmpty());
        assertEquals(8, r.metaVasos());
    }

    @Test public void elAguaSaleDelPesoSinPedirEdadNiSexo() {
        peso.guardar(new com.apkgym.domain.RegistroPeso(LocalDate.now(reloj), 86.1));
        ResumenComida r = casos.resumen();
        assertTrue(r.perfil().isEmpty());
        assertEquals(13, r.metaVasos());         // 86,1·35 = 3014 ml → 13 vasos
    }

    @Test public void anotaSumaYQuita() {
        peso.guardar(new Perfil(new Altura(1.70), 70), new RegistroPeso(LocalDate.of(2026, 12, 20), 86.1));
        repo.guardar(new PerfilNutricion(PerfilNutricion.Sexo.HOMBRE, 28, OptionalInt.empty()));
        var huevo = CatalogoAlimentos.conNombre("Huevo").orElseThrow();
        var avena = CatalogoAlimentos.conNombre("Avena en hojuelas").orElseThrow();
        assertTrue(casos.agregar(casos.hoy(), Comida.DESAYUNO, huevo, huevo.inicial().conForma(2).conCantidad(2)));
        assertTrue(casos.agregar(casos.hoy(), Comida.DESAYUNO, avena, avena.inicial()));
        assertFalse("opción que no existe", casos.agregar(casos.hoy(), Comida.CENA, avena, avena.inicial().conModo(3)));

        ResumenComida r = casos.resumen();
        assertFalse(r.faltaPeso());
        assertTrue(r.meta().isPresent());
        assertTrue(r.anotada(Comida.DESAYUNO));
        assertFalse(r.anotada(Comida.CENA));
        assertEquals(2 * 71.5 + 151.6, r.total().kcal(), 0.01);
        assertEquals(Math.hypot(143 * 0.1, 151.6 * 0.1), r.margenKcal(), 0.01);
        assertEquals(List.of("Avena en hojuelas", "Huevo"), r.recientes());

        Consumo anotado = r.porComida().get(Comida.DESAYUNO).get(0);
        assertTrue(casos.corregir(anotado, huevo, anotado.eleccion().get().conCantidad(3)));
        assertEquals(3 * 71.5, casos.resumen().porComida().get(Comida.DESAYUNO).get(0).nutrientes().kcal(), 0.01);
        assertEquals(2, casos.resumen().porComida().get(Comida.DESAYUNO).size());

        casos.quitar(r.porComida().get(Comida.DESAYUNO).get(0).id());
        assertEquals(151.6, casos.resumen().total().kcal(), 0.01);
    }

    @Test public void vasosEntreCeroYTreinta() {
        assertEquals(0, casos.quitarVaso());
        assertEquals(1, casos.sumarVaso());
        for (int i = 0; i < 40; i++) casos.sumarVaso();
        assertEquals(Nutricion.VASOS_MAXIMO, casos.resumen().vasos());
    }
}
