package com.apkgym.data;

import static java.time.DayOfWeek.*;
import static org.junit.Assert.*;

import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import androidx.room.Room;
import androidx.test.core.app.ApplicationProvider;
import com.apkgym.domain.Ejercicio;
import com.apkgym.domain.PerfilEntreno;
import com.apkgym.domain.Rutina;
import java.util.List;
import java.util.OptionalDouble;
import java.util.Set;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 35)
public class RoomEntrenoRepositoryTest {
    private static final Ejercicio PRESS = new Ejercicio("Press banca", 4, 10, Ejercicio.Medida.REPETICIONES, OptionalDouble.of(40));
    private static final Ejercicio NADO = new Ejercicio("Crol", 3, 400, Ejercicio.Medida.METROS, OptionalDouble.empty());

    @Test public void guardaEditaYBorraRutinas() {
        GymDatabase base = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), GymDatabase.class)
                .allowMainThreadQueries().build();
        RoomEntrenoRepository repo = new RoomEntrenoRepository(base);
        PerfilEntreno perfil = new PerfilEntreno(PerfilEntreno.Disciplina.HIBRIDO, PerfilEntreno.Nivel.AVANZADO, 5,
                PerfilEntreno.Objetivo.RESISTENCIA, 90);
        repo.guardar(perfil);
        assertEquals(perfil, repo.perfil().get());

        long id = repo.guardar(new Rutina(0, "Mixto", Set.of(MONDAY, SUNDAY), List.of(PRESS, NADO)));
        assertEquals(List.of(new Rutina(id, "Mixto", Set.of(MONDAY, SUNDAY), List.of(PRESS, NADO))), repo.rutinas());
        repo.guardar(new Rutina(id, "Mixto", Set.of(TUESDAY), List.of(NADO)));
        assertEquals(List.of(new Rutina(id, "Mixto", Set.of(TUESDAY), List.of(NADO))), repo.rutinas());
        repo.borrarRutina(id);
        assertTrue(repo.rutinas().isEmpty());
        assertTrue("sus ejercicios se borran con ella", base.entrenoDao().ejercicios().isEmpty());

        java.time.LocalDate lunes = java.time.LocalDate.of(2026, 12, 21);
        repo.guardar(new com.apkgym.domain.Sesion(lunes, "Mixto", 90));
        repo.guardar(new com.apkgym.domain.Sesion(lunes, "Mixto", 60));
        repo.guardar(new com.apkgym.domain.Sesion(lunes.minusDays(10), "Mixto", 90));
        assertEquals(List.of(new com.apkgym.domain.Sesion(lunes, "Mixto", 60)), repo.sesiones(lunes.minusDays(6), lunes));
        repo.borrarSesion(lunes);
        assertTrue(repo.sesiones(lunes.minusDays(6), lunes).isEmpty());
        base.close();
    }

    @Test public void actualizarDesdeLaVersion2ConservaElPeso() {
        Context contexto = ApplicationProvider.getApplicationContext();
        SQLiteDatabase v2 = contexto.openOrCreateDatabase("gym.db", Context.MODE_PRIVATE, null);
        v2.execSQL("CREATE TABLE perfil (id INTEGER NOT NULL, alturaMetros REAL NOT NULL, metaKg REAL NOT NULL, PRIMARY KEY(id))");
        v2.execSQL("CREATE TABLE registro_peso (fecha TEXT NOT NULL, kg REAL NOT NULL, PRIMARY KEY(fecha))");
        v2.execSQL("CREATE TABLE meta_ritmo (id INTEGER NOT NULL, kg REAL NOT NULL, cada TEXT NOT NULL, PRIMARY KEY(id))");
        v2.execSQL("INSERT INTO registro_peso VALUES ('2026-12-21', 86.1)");
        v2.execSQL("INSERT INTO meta_ritmo VALUES (1, 1, 'SEMANA')");
        v2.setVersion(2);
        v2.close();

        GymDatabase base = GymDatabase.preparar(contexto).allowMainThreadQueries().build();
        assertEquals(1, new RoomPesoRepository(base).registros().size());
        assertTrue(new RoomPesoRepository(base).metaRitmo().isPresent());
        assertTrue(new RoomEntrenoRepository(base).rutinas().isEmpty());
        assertTrue("llega hasta la comida (v4)", new RoomNutricionRepository(base).perfil().isEmpty());
        assertTrue("y las sesiones (v5)", new RoomEntrenoRepository(base).sesiones(java.time.LocalDate.MIN, java.time.LocalDate.MAX).isEmpty());
        base.close();
    }

    /** Una rutina creada antes de poder decir cuánto demora sigue igual, y ya se le puede poner. */
    @Test public void migraDeOchoANueve() {
        android.content.Context c = androidx.test.core.app.ApplicationProvider.getApplicationContext();
        c.deleteDatabase("gym.db");
        GymDatabase nueva = GymDatabase.preparar(c).allowMainThreadQueries().build();
        nueva.getOpenHelper().getWritableDatabase();
        nueva.close();
        try (var vieja = c.openOrCreateDatabase("gym.db", 0, null)) {
            vieja.execSQL("ALTER TABLE rutina DROP COLUMN minutos");
            vieja.execSQL("INSERT INTO rutina (id, nombre, dias) VALUES (7, 'Empuje', 1)");
            vieja.execSQL("INSERT INTO ejercicio (rutinaId, posicion, nombre, series, cantidad, medida, kg) VALUES (7, 0, 'Press banca', 4, 8, 'REPETICIONES', 60)");
            vieja.setVersion(8);
        }
        GymDatabase base = GymDatabase.preparar(c).allowMainThreadQueries().build();
        RoomEntrenoRepository repo = new RoomEntrenoRepository(base);
        Rutina antes = repo.rutinas().get(0);
        assertEquals("Empuje", antes.nombre());
        assertEquals(1, antes.ejercicios().size());
        assertTrue(antes.minutos().isEmpty());
        Rutina con = new Rutina(7, "Empuje", antes.dias(), antes.ejercicios(), java.util.OptionalInt.of(150));
        repo.guardar(con);
        assertEquals(List.of(con), repo.rutinas());
        base.close();
    }
}
