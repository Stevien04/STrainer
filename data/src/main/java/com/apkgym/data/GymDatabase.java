package com.apkgym.data;

import android.content.Context;
import androidx.annotation.NonNull;
import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;
import androidx.room.migration.Migration;
import androidx.sqlite.db.SupportSQLiteDatabase;

@Database(entities = {PerfilFila.class, RegistroFila.class, MetaRitmoFila.class,
        PerfilEntrenoFila.class, RutinaFila.class, EjercicioFila.class,
        PerfilNutricionFila.class, ConsumoFila.class, AguaFila.class, SesionFila.class, UsuarioFila.class}, version = 9, exportSchema = false)
abstract class GymDatabase extends RoomDatabase {
    /** Añade la meta por semana o mes sin tocar los datos anteriores. */
    static final Migration DE_1_A_2 = new Migration(1, 2) {
        @Override public void migrate(@NonNull SupportSQLiteDatabase base) {
            base.execSQL("CREATE TABLE IF NOT EXISTS meta_ritmo (id INTEGER NOT NULL, kg REAL NOT NULL, cada TEXT NOT NULL, PRIMARY KEY(id))");
        }
    };

    /** Añade el entrenamiento: respuestas iniciales, rutinas y sus ejercicios. */
    static final Migration DE_2_A_3 = new Migration(2, 3) {
        @Override public void migrate(@NonNull SupportSQLiteDatabase base) {
            base.execSQL("CREATE TABLE IF NOT EXISTS `perfil_entreno` (`id` INTEGER NOT NULL, `disciplina` TEXT NOT NULL, `nivel` TEXT NOT NULL, `dias` INTEGER NOT NULL, `objetivo` TEXT NOT NULL, `minutos` INTEGER NOT NULL, PRIMARY KEY(`id`))");
            base.execSQL("CREATE TABLE IF NOT EXISTS `rutina` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `nombre` TEXT NOT NULL, `dias` INTEGER NOT NULL)");
            base.execSQL("CREATE TABLE IF NOT EXISTS `ejercicio` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `rutinaId` INTEGER NOT NULL, `posicion` INTEGER NOT NULL, `nombre` TEXT NOT NULL, `series` INTEGER NOT NULL, `cantidad` INTEGER NOT NULL, `medida` TEXT NOT NULL, `kg` REAL, FOREIGN KEY(`rutinaId`) REFERENCES `rutina`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )");
            base.execSQL("CREATE INDEX IF NOT EXISTS `index_ejercicio_rutinaId` ON `ejercicio` (`rutinaId`)");
        }
    };

    /** Añade la comida y el agua. */
    static final Migration DE_3_A_4 = new Migration(3, 4) {
        @Override public void migrate(@NonNull SupportSQLiteDatabase base) {
            base.execSQL("CREATE TABLE IF NOT EXISTS `perfil_nutricion` (`id` INTEGER NOT NULL, `sexo` TEXT NOT NULL, `edad` INTEGER NOT NULL, `kcalPropias` INTEGER, PRIMARY KEY(`id`))");
            base.execSQL("CREATE TABLE IF NOT EXISTS `consumo` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `fecha` TEXT NOT NULL, `comida` TEXT NOT NULL, `alimento` TEXT NOT NULL, `porcion` TEXT NOT NULL, `porciones` REAL NOT NULL, `kcal` REAL NOT NULL, `proteina` REAL NOT NULL, `carbos` REAL NOT NULL, `grasa` REAL NOT NULL)");
            base.execSQL("CREATE INDEX IF NOT EXISTS `index_consumo_fecha` ON `consumo` (`fecha`)");
            base.execSQL("CREATE TABLE IF NOT EXISTS `agua` (`fecha` TEXT NOT NULL, `vasos` INTEGER NOT NULL, PRIMARY KEY(`fecha`))");
        }
    };

    /** Añade los entrenamientos hechos. */
    static final Migration DE_4_A_5 = new Migration(4, 5) {
        @Override public void migrate(@NonNull SupportSQLiteDatabase base) {
            base.execSQL("CREATE TABLE IF NOT EXISTS `sesion` (`fecha` TEXT NOT NULL, `rutina` TEXT NOT NULL, `minutos` INTEGER NOT NULL, PRIMARY KEY(`fecha`))");
        }
    };

    /** Añade el margen de cada alimento y cómo se midió, para poder corregirlo. */
    static final Migration DE_5_A_6 = new Migration(5, 6) {
        @Override public void migrate(@NonNull SupportSQLiteDatabase base) {
            base.execSQL("ALTER TABLE `consumo` ADD COLUMN `margen` REAL NOT NULL DEFAULT 0.15");
            base.execSQL("ALTER TABLE `consumo` ADD COLUMN `eleccion` TEXT NOT NULL DEFAULT ''");
        }
    };

    /** Añade el nombre, el correo y la estatura de la persona. */
    static final Migration DE_6_A_7 = new Migration(6, 7) {
        @Override public void migrate(@NonNull SupportSQLiteDatabase base) {
            base.execSQL("CREATE TABLE IF NOT EXISTS `usuario` (`id` INTEGER NOT NULL, `nombre` TEXT NOT NULL, `apellido` TEXT NOT NULL, `correo` TEXT NOT NULL, `alturaMetros` REAL, PRIMARY KEY(`id`))");
        }
    };

    /** Añade el país al usuario. */
    static final Migration DE_7_A_8 = new Migration(7, 8) {
        @Override public void migrate(@NonNull SupportSQLiteDatabase base) {
            base.execSQL("ALTER TABLE `usuario` ADD COLUMN `pais` TEXT NOT NULL DEFAULT ''");
        }
    };

    /** Añade cuánto demora cada rutina. */
    static final Migration DE_8_A_9 = new Migration(8, 9) {
        @Override public void migrate(@NonNull SupportSQLiteDatabase base) {
            base.execSQL("ALTER TABLE `rutina` ADD COLUMN `minutos` INTEGER");
        }
    };

    static Builder<GymDatabase> preparar(Context contexto) {
        return Room.databaseBuilder(contexto.getApplicationContext(), GymDatabase.class, "gym.db").addMigrations(DE_1_A_2, DE_2_A_3, DE_3_A_4, DE_4_A_5, DE_5_A_6, DE_6_A_7, DE_7_A_8, DE_8_A_9);
    }

    abstract PesoDao pesoDao();

    abstract EntrenoDao entrenoDao();

    abstract NutricionDao nutricionDao();

    abstract UsuarioDao usuarioDao();
}
