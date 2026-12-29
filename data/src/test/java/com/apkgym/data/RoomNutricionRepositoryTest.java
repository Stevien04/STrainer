package com.apkgym.data;

import static org.junit.Assert.*;

import androidx.room.Room;
import androidx.test.core.app.ApplicationProvider;
import com.apkgym.domain.CatalogoAlimentos;
import com.apkgym.domain.Comida;
import com.apkgym.domain.Consumo;
import com.apkgym.domain.PerfilNutricion;
import java.time.LocalDate;
import java.util.List;
import java.util.OptionalInt;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 35)
public class RoomNutricionRepositoryTest {
    /** Lo anotado con la versión 5 sigue ahí, con el margen general y sin elección. */
    @Test public void migraDeCincoASeis() {
        android.content.Context c = ApplicationProvider.getApplicationContext();
        c.deleteDatabase("gym.db");
        GymDatabase nueva = GymDatabase.preparar(c).allowMainThreadQueries().build();
        nueva.getOpenHelper().getWritableDatabase();
        nueva.close();
        try (var vieja = c.openOrCreateDatabase("gym.db", 0, null)) {
            vieja.execSQL("DROP TABLE usuario");
            vieja.execSQL("ALTER TABLE consumo DROP COLUMN margen");
            vieja.execSQL("ALTER TABLE consumo DROP COLUMN eleccion");
            vieja.execSQL("INSERT INTO consumo (fecha, comida, alimento, porcion, porciones, kcal, proteina, carbos, grasa) VALUES ('2026-12-20', 'CENA', 'Pizza', '1 porción (107 g)', 1, 285, 12, 36, 10)");
            vieja.execSQL("ALTER TABLE rutina DROP COLUMN minutos");
            vieja.setVersion(5);
        }
        GymDatabase base = GymDatabase.preparar(c).allowMainThreadQueries().build();
        Consumo pizza = new RoomNutricionRepository(base).consumos(LocalDate.of(2026, 12, 20)).get(0);
        assertEquals("1 porción (107 g)", pizza.porcion());
        assertEquals(285, pizza.nutrientes().kcal(), 0);
        assertEquals(0.15, pizza.margen(), 0);
        assertTrue(pizza.eleccion().isEmpty());
        base.close();
    }

    /** El usuario se añade sin tocar el peso que ya estaba. */
    @Test public void migraDeSeisASieteYGuardaElUsuario() {
        android.content.Context c = ApplicationProvider.getApplicationContext();
        c.deleteDatabase("gym.db");
        GymDatabase nueva = GymDatabase.preparar(c).allowMainThreadQueries().build();
        nueva.getOpenHelper().getWritableDatabase();
        nueva.close();
        try (var vieja = c.openOrCreateDatabase("gym.db", 0, null)) {
            vieja.execSQL("DROP TABLE usuario");
            vieja.execSQL("INSERT INTO perfil (id, alturaMetros, metaKg) VALUES (1, 1.7, 70)");
            vieja.execSQL("ALTER TABLE rutina DROP COLUMN minutos");
            vieja.setVersion(6);
        }
        GymDatabase base = GymDatabase.preparar(c).allowMainThreadQueries().build();
        RoomUsuarioRepository repo = new RoomUsuarioRepository(base);
        assertTrue(repo.usuario().isEmpty());
        assertEquals(70, new RoomPesoRepository(base).perfil().get().metaKg(), 0);
        var ana = new com.apkgym.domain.Usuario("Ana", "", "", "", java.util.Optional.empty());
        repo.guardar(ana);
        assertEquals(ana, repo.usuario().get());
        var completa = new com.apkgym.domain.Usuario("Ana", "Pérez", "ana@correo.com", "PE", java.util.Optional.of(new com.apkgym.domain.Altura(1.65)));
        repo.guardar(completa);
        assertEquals(completa, repo.usuario().get());
        base.close();
    }

    /** Un perfil guardado antes de tener país sigue completo. */
    @Test public void migraDeSieteAOcho() {
        android.content.Context c = ApplicationProvider.getApplicationContext();
        c.deleteDatabase("gym.db");
        GymDatabase nueva = GymDatabase.preparar(c).allowMainThreadQueries().build();
        nueva.getOpenHelper().getWritableDatabase();
        nueva.close();
        try (var vieja = c.openOrCreateDatabase("gym.db", 0, null)) {
            vieja.execSQL("ALTER TABLE usuario DROP COLUMN pais");
            vieja.execSQL("INSERT INTO usuario (id, nombre, apellido, correo, alturaMetros) VALUES (1, 'Ana', 'Pérez', '', 1.65)");
            vieja.execSQL("ALTER TABLE rutina DROP COLUMN minutos");
            vieja.setVersion(7);
        }
        GymDatabase base = GymDatabase.preparar(c).allowMainThreadQueries().build();
        var ana = new RoomUsuarioRepository(base).usuario().get();
        assertEquals("Ana Pérez", ana.nombreCompleto());
        assertEquals("", ana.pais());
        base.close();
    }

    @Test public void guardaPerfilComidasYAgua() {
        GymDatabase base = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), GymDatabase.class)
                .allowMainThreadQueries().build();
        RoomNutricionRepository repo = new RoomNutricionRepository(base);
        LocalDate hoy = LocalDate.of(2026, 12, 21);

        PerfilNutricion perfil = new PerfilNutricion(PerfilNutricion.Sexo.MUJER, 31, OptionalInt.of(1900));
        repo.guardar(perfil);
        assertEquals(perfil, repo.perfil().get());

        Consumo huevos = Consumo.de(hoy, Comida.DESAYUNO, CatalogoAlimentos.conNombre("Huevo").get(), 2);
        long id = repo.agregar(huevos);
        repo.agregar(Consumo.de(hoy.minusDays(1), Comida.CENA, CatalogoAlimentos.conNombre("Pizza").get(), 1.5));
        List<Consumo> deHoy = repo.consumos(hoy);
        assertEquals(1, deHoy.size());
        assertEquals(new Consumo(id, hoy, Comida.DESAYUNO, "Huevo", "Mediano, sancochado (44 g)", 2, huevos.nutrientes(), 0.1, huevos.eleccion()), deHoy.get(0));
        var huevo = CatalogoAlimentos.conNombre("Huevo").get();
        Consumo pesado = Consumo.de(hoy, Comida.DESAYUNO, huevo, huevo.inicial().conModo(1).pesado(120, false)).conId(id);
        repo.corregir(pesado);
        assertEquals(List.of(pesado), repo.consumos(hoy));
        assertEquals(List.of("Pizza", "Huevo"), repo.recientes(5));
        repo.borrarConsumo(id);
        assertTrue(repo.consumos(hoy).isEmpty());

        assertEquals(0, repo.vasos(hoy));
        repo.guardarVasos(hoy, 5);
        repo.guardarVasos(hoy, 6);
        assertEquals(6, repo.vasos(hoy));
        repo.guardarVasos(hoy.minusDays(3), 0);
        assertEquals(java.util.Map.of(hoy, 6), repo.vasosPorDia(hoy.minusDays(7), hoy));
        repo.agregar(huevos);
        repo.agregar(huevos);
        var totales = repo.totalesPorDia(hoy.minusDays(7), hoy);
        assertEquals(2, totales.size());
        assertEquals(4 * 44 * 1.43, totales.get(hoy).kcal(), 0.01);
        assertEquals(1.5 * 107 * 2.68, totales.get(hoy.minusDays(1)).kcal(), 0.01);
        base.close();
    }
}
