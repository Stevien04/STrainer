package com.apkgym.data;

import static org.junit.Assert.*;

import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import androidx.room.Room;
import androidx.test.core.app.ApplicationProvider;
import com.apkgym.domain.Altura;
import com.apkgym.domain.MetaRitmo;
import com.apkgym.domain.Perfil;
import com.apkgym.domain.RegistroPeso;
import java.time.LocalDate;
import java.util.List;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 35)
public class RoomPesoRepositoryTest {
    private static final LocalDate HOY = LocalDate.of(2026, 12, 21);
    private GymDatabase base;
    private RoomPesoRepository repo;

    @Before public void abrir() {
        base = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), GymDatabase.class)
                .allowMainThreadQueries().build();
        repo = new RoomPesoRepository(base);
    }

    @After public void cerrar() { base.close(); }

    @Test public void guardaYRecuperaOrdenado() {
        assertFalse(repo.perfil().isPresent());
        Perfil perfil = new Perfil(new Altura(1.75), 75);
        RegistroPeso hoy = new RegistroPeso(HOY, 87.3);
        RegistroPeso antes = new RegistroPeso(HOY.minusDays(30), 90);
        repo.guardar(perfil, hoy);
        repo.guardar(antes);
        assertEquals(perfil, repo.perfil().get());
        assertEquals(List.of(antes, hoy), repo.registros());
    }

    @Test public void guardaCambiaYQuitaLaMetaPorPeriodo() {
        assertFalse(repo.metaRitmo().isPresent());
        repo.guardar(new MetaRitmo(0.5, MetaRitmo.Cada.SEMANA));
        repo.guardar(new MetaRitmo(2, MetaRitmo.Cada.MES));
        assertEquals(new MetaRitmo(2, MetaRitmo.Cada.MES), repo.metaRitmo().get());
        repo.borrarMetaRitmo();
        assertFalse(repo.metaRitmo().isPresent());
    }

    @Test public void actualizarLaBaseConservaLosDatos() {
        Context contexto = ApplicationProvider.getApplicationContext();
        SQLiteDatabase v1 = contexto.openOrCreateDatabase("gym.db", Context.MODE_PRIVATE, null);
        v1.execSQL("CREATE TABLE perfil (id INTEGER NOT NULL, alturaMetros REAL NOT NULL, metaKg REAL NOT NULL, PRIMARY KEY(id))");
        v1.execSQL("CREATE TABLE registro_peso (fecha TEXT NOT NULL, kg REAL NOT NULL, PRIMARY KEY(fecha))");
        v1.execSQL("INSERT INTO perfil VALUES (1, 1.7, 70)");
        v1.execSQL("INSERT INTO registro_peso VALUES ('2026-12-21', 87.1)");
        v1.setVersion(1);
        v1.close();

        GymDatabase actual = GymDatabase.preparar(contexto).allowMainThreadQueries().build();
        RoomPesoRepository r = new RoomPesoRepository(actual);
        assertEquals(new Perfil(new Altura(1.7), 70), r.perfil().get());
        assertEquals(List.of(new RegistroPeso(HOY, 87.1)), r.registros());
        assertFalse(r.metaRitmo().isPresent());
        actual.close();
    }

    @Test public void reemplazaElMismoDiaYBorra() {
        repo.guardar(new RegistroPeso(HOY, 87.3));
        repo.guardar(new RegistroPeso(HOY, 86.9));
        assertEquals(List.of(new RegistroPeso(HOY, 86.9)), repo.registros());
        repo.borrar(HOY);
        assertTrue(repo.registros().isEmpty());
    }
}
