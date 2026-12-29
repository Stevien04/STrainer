package com.apkgym.app;

import java.util.stream.Collectors;
import java.util.Map;
import java.util.HashMap;
import com.apkgym.usecase.NutricionRepository;
import com.apkgym.domain.PerfilNutricion;
import com.apkgym.domain.Consumo;
import static org.junit.Assert.*;

import android.view.View;
import android.widget.EditText;
import android.widget.TextView;
import androidx.appcompat.app.AlertDialog;
import android.widget.LinearLayout;
import com.apkgym.domain.Ejercicio;
import com.apkgym.domain.MetaRitmo;
import com.apkgym.domain.PerfilEntreno;
import com.apkgym.domain.Rutina;
import com.apkgym.usecase.EntrenoRepository;
import java.util.ArrayList;
import java.util.OptionalDouble;
import com.apkgym.domain.Perfil;
import com.apkgym.domain.RegistroPeso;
import com.apkgym.usecase.PesoRepository;
import com.google.android.material.textfield.TextInputLayout;
import java.time.Clock;
import java.time.Duration;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;
import java.util.TreeMap;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import org.robolectric.shadows.ShadowDialog;

/** Recorre las pantallas reales en la JVM, con los datos en memoria. */
@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.LEGACY)
@Config(sdk = 35, application = PantallasTest.AppDePrueba.class, qualifiers = "es-w360dp-h740dp-xhdpi")
public class PantallasTest {
    private static final LocalDate HOY = LocalDate.of(2026, 12, 21);
    private MainActivity actividad;

    public static class AppDePrueba extends GymApp {
        final Memoria repo = new Memoria();
        final EntrenoMemoria entreno = new EntrenoMemoria();
        final ComidaMemoria comida = new ComidaMemoria();

        @Override AppContainer crearContainer() {
            ZoneId zona = ZoneId.systemDefault();
            return new AppContainer(repo, entreno, comida, Clock.fixed(HOY.atTime(9, 0).atZone(zona).toInstant(), zona), Runnable::run);
        }
    }

    static final class Memoria implements PesoRepository {
        private Perfil perfil;
        private MetaRitmo meta;
        private final TreeMap<LocalDate, RegistroPeso> registros = new TreeMap<>();
        @Override public Optional<Perfil> perfil() { return Optional.ofNullable(perfil); }
        @Override public List<RegistroPeso> registros() { return List.copyOf(registros.values()); }
        @Override public void guardar(Perfil p) { perfil = p; }
        @Override public void guardar(RegistroPeso r) { registros.put(r.fecha(), r); }
        @Override public void guardar(Perfil p, RegistroPeso r) { guardar(p); guardar(r); }
        @Override public void borrar(LocalDate f) { registros.remove(f); }
        @Override public Optional<MetaRitmo> metaRitmo() { return Optional.ofNullable(meta); }
        @Override public void guardar(MetaRitmo m) { meta = m; }
        @Override public void borrarMetaRitmo() { meta = null; }
    }

    static final class ComidaMemoria implements NutricionRepository {
        PerfilNutricion perfil;
        final List<Consumo> consumos = new ArrayList<>();
        final Map<LocalDate, Integer> vasos = new HashMap<>();
        long siguiente = 1;
        @Override public Optional<PerfilNutricion> perfil() { return Optional.ofNullable(perfil); }
        @Override public void guardar(PerfilNutricion p) { perfil = p; }
        @Override public List<Consumo> consumos(LocalDate f) { return consumos.stream().filter(c -> c.fecha().equals(f)).collect(Collectors.toList()); }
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
            Map<LocalDate, com.apkgym.domain.Nutrientes> m = new TreeMap<>();
            for (Consumo c : consumos) if (!c.fecha().isBefore(desde) && !c.fecha().isAfter(hasta))
                m.merge(c.fecha(), c.nutrientes(), com.apkgym.domain.Nutrientes::mas);
            return m;
        }
        @Override public Map<LocalDate, Integer> vasosPorDia(LocalDate desde, LocalDate hasta) {
            Map<LocalDate, Integer> m = new TreeMap<>();
            vasos.forEach((f, v) -> { if (!f.isBefore(desde) && !f.isAfter(hasta) && v > 0) m.put(f, v); });
            return m;
        }
        @Override public List<String> recientes(int limite) {
            List<String> r = new ArrayList<>();
            for (int i = consumos.size() - 1; i >= 0 && r.size() < limite; i--) if (!r.contains(consumos.get(i).alimento())) r.add(consumos.get(i).alimento());
            return r;
        }
    }

    static final class EntrenoMemoria implements EntrenoRepository {
        private PerfilEntreno perfil;
        private final List<Rutina> rutinas = new ArrayList<>();
        private long siguiente = 1;
        @Override public Optional<PerfilEntreno> perfil() { return Optional.ofNullable(perfil); }
        @Override public void guardar(PerfilEntreno p) { perfil = p; }
        @Override public List<Rutina> rutinas() { return List.copyOf(rutinas); }
        @Override public long guardar(Rutina r) {
            Rutina guardada = r.id() == 0 ? r.conId(siguiente++) : r;
            rutinas.removeIf(x -> x.id() == guardada.id());
            rutinas.add(guardada);
            return guardada.id();
        }
        @Override public void borrarRutina(long id) { rutinas.removeIf(x -> x.id() == id); }
        final TreeMap<LocalDate, com.apkgym.domain.Sesion> sesiones = new TreeMap<>();
        @Override public List<com.apkgym.domain.Sesion> sesiones(LocalDate desde, LocalDate hasta) {
            return List.copyOf(sesiones.subMap(desde, true, hasta, true).values());
        }
        @Override public void guardar(com.apkgym.domain.Sesion x) { sesiones.put(x.fecha(), x); }
        @Override public void borrarSesion(LocalDate f) { sesiones.remove(f); }
    }

    @Test public void preguntasYRutinas() {
        assertEquals("Empieza aquí", texto(R.id.entreno_titulo));
        pulsar(R.id.tarjeta_entrenamiento);
        assertEquals("¿Qué entrenas?", texto(R.id.pregunta));
        int[] elegidas = {1, 1, 2, 1, 1}; // calistenia, intermedio, 4 días, ganar músculo, 45 min
        for (int i = 0; i < elegidas.length; i++) {
            if (i == 2) { // volver atrás conserva lo elegido
                pulsar(R.id.paso_atras);
                assertTrue(((LinearLayout) actividad.findViewById(R.id.opciones)).getChildAt(1).isSelected());
                ((LinearLayout) actividad.findViewById(R.id.opciones)).getChildAt(1).performClick();
                esperar();
            }
            ((LinearLayout) actividad.findViewById(R.id.opciones)).getChildAt(elegidas[i]).performClick();
            esperar();
        }
        assertEquals("Calistenia", texto(R.id.perfil_disciplina));
        assertEquals("Intermedio · 4 días · 45 min · Ganar músculo", texto(R.id.perfil_detalle));

        pulsar(R.id.nueva_rutina);
        pulsar(R.id.guardar_rutina);
        assertEquals(View.VISIBLE, actividad.findViewById(R.id.ejercicios_error).getVisibility());
        escribir(R.id.nombre, "Tirón");
        pulsar(R.id.dia_1);
        pulsar(R.id.agregar_ejercicio);
        AlertDialog catalogo = (AlertDialog) ShadowDialog.getLatestDialog();
        assertEquals("en calistenia, primero lo de peso corporal", "Flexiones",
                ((TextView) ((LinearLayout) catalogo.findViewById(R.id.lista_catalogo)).getChildAt(0).findViewById(R.id.ejercicio_nombre)).getText().toString());
        ((LinearLayout) catalogo.findViewById(R.id.lista_catalogo)).getChildAt(0).findViewById(R.id.ver_tecnica).performClick();
        esperar();
        AlertDialog tecnica = (AlertDialog) ShadowDialog.getLatestDialog();
        assertEquals("Trabaja: Pectoral", ((TextView) tecnica.findViewById(R.id.tecnica_principal)).getText().toString());
        assertEquals(3, ((LinearLayout) tecnica.findViewById(R.id.tecnica_pasos)).getChildCount());
        assertEquals("flexiones tiene foto", View.VISIBLE, tecnica.findViewById(R.id.fotos).getVisibility());
        tecnica.getButton(AlertDialog.BUTTON_NEGATIVE).performClick();
        esperar();
        assertTrue("volver deja el catálogo abierto", catalogo.isShowing());
        ((EditText) catalogo.findViewById(R.id.buscar)).setText("crol");
        ((LinearLayout) catalogo.findViewById(R.id.lista_catalogo)).getChildAt(0).findViewById(R.id.ver_tecnica).performClick();
        esperar();
        AlertDialog nado = (AlertDialog) ShadowDialog.getLatestDialog();
        assertEquals("crol tiene GIF", View.VISIBLE, nado.findViewById(R.id.gif_caja).getVisibility());
        assertEquals(View.GONE, nado.findViewById(R.id.simulacion).getVisibility());
        assertEquals("Animación: fxqf · CC BY-SA 4.0 · Wikimedia Commons", ((TextView) nado.findViewById(R.id.gif_credito)).getText().toString());
        assertEquals("Tu meta como intermedio", ((TextView) nado.findViewById(R.id.guia_titulo)).getText().toString());
        assertEquals("Distancia: 800 a 1300 m por sesión", ((TextView) nado.findViewById(R.id.guia_distancia)).getText().toString());
        nado.getButton(AlertDialog.BUTTON_NEGATIVE).performClick();
        esperar();
        ((EditText) catalogo.findViewById(R.id.buscar)).setText("dominadas sup");
        LinearLayout encontrados = catalogo.findViewById(R.id.lista_catalogo);
        assertEquals(1, encontrados.getChildCount());
        encontrados.getChildAt(0).performClick();
        esperar();
        AlertDialog ventana = (AlertDialog) ShadowDialog.getLatestDialog();
        assertEquals("Dominadas supinas", ((EditText) ventana.findViewById(R.id.ejercicio_nombre)).getText().toString());
        ((EditText) ventana.findViewById(R.id.ejercicio_nombre)).setText("Dominadas");
        ((EditText) ventana.findViewById(R.id.series)).setText("4");
        ventana.getButton(AlertDialog.BUTTON_POSITIVE).performClick();
        esperar();
        assertTrue("sin repeticiones no se cierra", ventana.isShowing());
        ((EditText) ventana.findViewById(R.id.cantidad)).setText("8");
        ventana.getButton(AlertDialog.BUTTON_POSITIVE).performClick();
        esperar();
        assertFalse(ventana.isShowing());
        assertEquals("Ejercicios (1)", texto(R.id.ejercicios_titulo));
        pulsar(R.id.guardar_rutina);
        assertEquals("Tirón", ((AppDePrueba) actividad.getApplication()).entreno.rutinas().get(0).nombre());

        pulsar(R.id.nueva_rutina);
        escribir(R.id.nombre, "Pierna");
        pulsar(R.id.dia_1);
        ((RutinaFragment) actividad.getSupportFragmentManager().findFragmentById(R.id.contenido)).borrador().ejercicios
                .add(new Ejercicio("Sentadilla", 4, 12, Ejercicio.Medida.REPETICIONES, OptionalDouble.empty()));
        pulsar(R.id.guardar_rutina);
        assertEquals("El lunes ya tiene «Tirón». Cada día puede tener una sola rutina.", texto(R.id.dias_nota));

        actividad.getOnBackPressedDispatcher().onBackPressed();
        esperar();
        // Catálogo para explorar, desde su panel
        assertTrue(texto(R.id.catalogo_cuenta).endsWith("con foto o animación"));
        pulsar(R.id.catalogo_buscar);
        assertTrue(actividad.findViewById(R.id.buscar).hasFocus());
        escribir(R.id.buscar, "mariposa");
        assertEquals("1 ejercicio", texto(R.id.cuenta));
        ((LinearLayout) actividad.findViewById(R.id.lista)).getChildAt(0).performClick();
        esperar();
        AlertDialog explorar = (AlertDialog) ShadowDialog.getLatestDialog();
        assertEquals("solo para mirar", View.GONE, explorar.getButton(AlertDialog.BUTTON_NEGATIVE).getVisibility());
        explorar.getButton(AlertDialog.BUTTON_POSITIVE).performClick();
        esperar();
        escribir(R.id.buscar, "zzz");
        assertEquals(View.VISIBLE, actividad.findViewById(R.id.sin_resultados).getVisibility());
        actividad.getOnBackPressedDispatcher().onBackPressed();
        esperar();
        assertTrue("vuelve a tus rutinas", actividad.findViewById(R.id.tarjeta_catalogo) != null);
        actividad.getOnBackPressedDispatcher().onBackPressed();
        esperar();
        assertEquals("Tirón", texto(R.id.entreno_titulo));
        assertEquals("1 ejercicio · 45 min", texto(R.id.entreno_detalle));
    }

    /** Android guarda en un estático la fábrica de ViewModels con la app de la primera prueba; sin esto se filtra a la siguiente. */
    @Before public void abrir() throws ReflectiveOperationException {
        java.lang.reflect.Field fabrica = androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.class.getDeclaredField("_instance");
        fabrica.setAccessible(true);
        fabrica.set(null, null);
        actividad = Robolectric.buildActivity(MainActivity.class).setup().get();
        esperar();
    }

    @Test public void elegirColores() {
        assertEquals("empieza en celeste", Apariencia.Tema.CELESTE, Apariencia.elegida(actividad));
        pulsar(R.id.abrir_configuracion);
        assertTrue(actividad.findViewById(R.id.tema_celeste).isSelected());
        pulsar(R.id.tema_nocturno);
        assertEquals("queda guardado", Apariencia.Tema.NOCTURNO, Apariencia.elegida(actividad.getApplication()));
        assertTrue(actividad.findViewById(R.id.tema_nocturno).isSelected());
        assertFalse(actividad.findViewById(R.id.tema_celeste).isSelected());
        pulsar(R.id.tema_celeste);
        assertEquals(Apariencia.Tema.CELESTE, Apariencia.elegida(actividad));
    }

    /** Un color que falte en Gym nocturno saldría celeste sobre fondo oscuro. */
    @Test public void losDosTemasTienenLosMismosColores() throws Exception {
        assertEquals(colores("values"), colores("values-night"));
    }

    private static java.util.Set<String> colores(String carpeta) throws Exception {
        java.util.Set<String> nombres = new java.util.TreeSet<>();
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("<color name=\"(\\w+)\"").matcher(
                new String(java.nio.file.Files.readAllBytes(java.nio.file.Paths.get("src/main/res", carpeta, "colors.xml")), java.nio.charset.StandardCharsets.UTF_8));
        while (m.find()) nombres.add(m.group(1));
        assertFalse(nombres.isEmpty());
        return nombres;
    }

    @Test public void recorridoCompleto() {
        pulsar(R.id.tarjeta_peso);
        assertEquals("Tus datos iniciales", texto(R.id.titulo));

        escribir(R.id.actual, "87,3");
        escribir(R.id.altura, "175");
        escribir(R.id.meta, "50");
        pulsar(R.id.guardar);
        assertEquals("Es un peso demasiado bajo para tu altura. Elige 56.7 kg o más.",
                ((TextInputLayout) actividad.findViewById(R.id.campo_meta)).getError().toString());
        assertTrue(memoria().registros().isEmpty());

        escribir(R.id.meta, "75");
        pulsar(R.id.guardar);
        assertEquals("Mi peso", texto(R.id.titulo));
        assertEquals("Ponte un reto", texto(R.id.mi_meta));

        pulsar(R.id.tarjeta_meta);
        AlertDialog meta = (AlertDialog) ShadowDialog.getLatestDialog();
        TextView consejo = meta.findViewById(R.id.consejo);
        assertEquals("la recomendación no sale sin pedirla", View.GONE, consejo.getVisibility());
        meta.getButton(AlertDialog.BUTTON_POSITIVE).performClick();
        esperar();
        assertTrue("sin cantidad no se cierra", meta.isShowing());
        meta.findViewById(R.id.recomendar).performClick();
        assertEquals("Te recomendamos 0.4 a 0.9 kg por semana.", consejo.getText().toString());
        meta.findViewById(R.id.cada_mes).performClick();
        ((EditText) meta.findViewById(R.id.kg_meta)).setText("6");
        assertTrue(consejo.getText().toString().endsWith("pero puedes guardarlo."));
        ((EditText) meta.findViewById(R.id.kg_meta)).setText("2");
        meta.getButton(AlertDialog.BUTTON_POSITIVE).performClick();
        esperar();
        assertFalse(meta.isShowing());
        assertEquals("2 kg", texto(R.id.mi_meta));
        assertEquals("menos cada mes", texto(R.id.meta_unidad));

        double[] pesos = {88.0, 88.1, 87.8, 87.9, 87.6, 87.4};
        for (int i = 0; i < pesos.length; i++) memoria().guardar(new RegistroPeso(HOY.minusDays(6 - i), pesos[i]));
        memoria().guardar(new RegistroPeso(HOY.minusDays(40), 92));
        pulsar(R.id.tarjeta_registrar);
        AlertDialog ventana = (AlertDialog) ShadowDialog.getLatestDialog();
        ventana.getButton(AlertDialog.BUTTON_POSITIVE).performClick();
        esperar();
        assertTrue("sin peso no se cierra", ventana.isShowing());
        TextInputLayout campo = ventana.findViewById(R.id.campo_peso);
        ((EditText) ventana.findViewById(R.id.nuevo_peso)).setText("57");
        for (int i = 0; i < 2; i++) { ventana.getButton(AlertDialog.BUTTON_POSITIVE).performClick(); esperar(); }
        assertTrue("imposible: ni insistiendo", String.valueOf(campo.getError()).startsWith("Es un cambio imposible"));
        ((EditText) ventana.findViewById(R.id.nuevo_peso)).setText("83");
        ventana.getButton(AlertDialog.BUTTON_POSITIVE).performClick();
        esperar();
        assertTrue(campo.getError().toString().endsWith("toca Guardar otra vez."));
        ((EditText) ventana.findViewById(R.id.nuevo_peso)).setText("87.2");
        assertNull("escribir borra el aviso", campo.getError());
        ventana.getButton(AlertDialog.BUTTON_POSITIVE).performClick();
        esperar();
        assertFalse(ventana.isShowing());
        assertEquals("87.2 kg", texto(R.id.resumen_actual));

        pulsar(R.id.editar);
        escribir(R.id.actual, "87.1");
        pulsar(R.id.guardar);
        assertEquals("87.1 kg", texto(R.id.resumen_actual));
        assertEquals("corrige el de hoy, no agrega otro", 8, memoria().registros().size());

        pulsar(R.id.ver_mes);
        assertEquals("Promedio de cada mes", texto(R.id.nota));

        pulsar(R.id.volver);
        assertEquals("-0.9 kg", texto(R.id.tendencia_valor));
        assertEquals("4.9 kg menos desde el inicio", texto(R.id.logrado));
    }

    private Memoria memoria() { return ((AppDePrueba) actividad.getApplication()).repo; }

    private void esperar() { Shadows.shadowOf(actividad.getMainLooper()).idleFor(Duration.ofSeconds(1)); }

    @Test public void comidaYAgua() {
        AppDePrueba app = (AppDePrueba) actividad.getApplication();
        app.repo.guardar(new Perfil(new com.apkgym.domain.Altura(1.75), 75), new RegistroPeso(HOY, 80));

        // El agua sale solo del peso: 80 kg · 35 ml → 12 vasos.
        actividad.getSupportFragmentManager().findFragmentById(R.id.contenido).onResume();
        esperar();
        assertEquals("3 L", texto(R.id.inicio_agua_total));
        assertEquals("Pendiente", texto(R.id.inicio_desayuno_estado));

        ((com.google.android.material.bottomnavigation.BottomNavigationView) actividad.findViewById(R.id.navegacion)).setSelectedItemId(R.id.nav_comida);
        esperar();
        assertEquals("Calcula cuánto comer", texto(R.id.meta_vacia_titulo));
        pulsar(R.id.tarjeta_meta);
        AlertDialog meta = (AlertDialog) ShadowDialog.getLatestDialog();
        meta.getButton(AlertDialog.BUTTON_POSITIVE).performClick();
        assertTrue("pide la edad", meta.isShowing());
        meta.findViewById(R.id.hombre).performClick();
        ((EditText) meta.findViewById(R.id.edad)).setText("30");
        meta.getButton(AlertDialog.BUTTON_POSITIVE).performClick();
        esperar();
        assertEquals(View.VISIBLE, actividad.findViewById(R.id.meta_datos).getVisibility());
        assertEquals("0", texto(R.id.kcal_comidas));
        // 10·80 + 6,25·175 − 150 + 5 = 1748,75 × 1,375 = 2404,5; sin entreno, meta 75 < 79 → ×0,85 = 2043,9
        assertEquals("de 2.040 kcal", texto(R.id.kcal_meta));

        LinearLayout comidas = actividad.findViewById(R.id.comidas);
        comidas.getChildAt(0).findViewById(R.id.comida_agregar).performClick();
        esperar();
        AlertDialog alimentos = (AlertDialog) ShadowDialog.getLatestDialog();
        ((EditText) alimentos.findViewById(R.id.buscar)).setText("huevo");
        ((LinearLayout) alimentos.findViewById(R.id.lista_catalogo)).getChildAt(0).performClick();
        esperar();
        AlertDialog porcion = (AlertDialog) ShadowDialog.getLatestDialog();
        porcion.findViewById(R.id.mas).performClick();
        porcion.findViewById(R.id.mas).performClick();
        assertEquals("huevos", textoDe(porcion, R.id.porciones_texto));
        assertEquals("Unas 126 kcal", textoDe(porcion, R.id.porcion_kcal));
        ((com.google.android.material.chip.ChipGroup) porcion.findViewById(R.id.grupo_modo)).getChildAt(1).performClick();   // frito
        assertEquals("Unas 158 kcal", textoDe(porcion, R.id.porcion_kcal));
        assertEquals("Entre 143 y 174 kcal", textoDe(porcion, R.id.porcion_rango));
        assertEquals("11 g de proteína (entre 10 y 12)", textoDe(porcion, R.id.porcion_proteina));
        porcion.getButton(AlertDialog.BUTTON_POSITIVE).performClick();
        esperar();
        assertEquals("158", texto(R.id.kcal_comidas));
        assertEquals("Te quedan 1.882 kcal", texto(R.id.kcal_resta));
        assertEquals("Comiste entre 143 y 174 kcal", texto(R.id.kcal_rango));
        LinearLayout desayuno = comidas.getChildAt(0).findViewById(R.id.comida_lista);
        assertEquals("2 × Mediano, frito o revuelto (44 g) · 11 g proteína", ((TextView) desayuno.getChildAt(0).findViewById(R.id.consumo_detalle)).getText().toString());

        // Los snacks van debajo del desayuno y del almuerzo, y abren primero la fruta.
        assertEquals("Snack de la mañana", ((TextView) comidas.getChildAt(1).findViewById(R.id.snack_nombre)).getText().toString());
        assertEquals("Snack de la tarde", ((TextView) comidas.getChildAt(3).findViewById(R.id.snack_nombre)).getText().toString());
        comidas.getChildAt(3).performClick();
        esperar();
        AlertDialog snacks = (AlertDialog) ShadowDialog.getLatestDialog();
        LinearLayout listaSnacks = snacks.findViewById(R.id.lista_catalogo);
        assertEquals("Ensalada de frutas", ((TextView) listaSnacks.getChildAt(0).findViewById(R.id.nombre)).getText().toString());
        snacks.dismiss();
        esperar();

        assertEquals("3 L", texto(R.id.agua_total));
        assertEquals("Son 12 vasos de 250 ml, según tu peso", texto(R.id.agua_vasos));

        // Corregir lo anotado: pasa a la balanza y pesa 100 g.
        desayuno.getChildAt(0).performClick();
        esperar();
        AlertDialog corregir = (AlertDialog) ShadowDialog.getLatestDialog();
        assertEquals("2", textoDe(corregir, R.id.porciones));
        corregir.findViewById(R.id.usar_balanza).performClick();
        assertFalse("sin peso no guarda", corregir.getButton(AlertDialog.BUTTON_POSITIVE).isEnabled());
        ((EditText) corregir.findViewById(R.id.gramos)).setText("100");
        assertEquals("Unas 180 kcal", textoDe(corregir, R.id.porcion_kcal));
        corregir.getButton(AlertDialog.BUTTON_POSITIVE).performClick();
        esperar();
        assertEquals(1, app.comida.consumos(HOY).size());
        assertEquals("180", texto(R.id.kcal_comidas));

        desayuno = ((LinearLayout) actividad.findViewById(R.id.comidas)).getChildAt(0).findViewById(R.id.comida_lista);
        assertEquals("Frito o revuelto, 100 g · 13 g proteína", ((TextView) desayuno.getChildAt(0).findViewById(R.id.consumo_detalle)).getText().toString());
        desayuno.getChildAt(0).performClick();
        esperar();
        ((AlertDialog) ShadowDialog.getLatestDialog()).getButton(AlertDialog.BUTTON_NEUTRAL).performClick();
        esperar();
        assertTrue(app.comida.consumos(HOY).isEmpty());
        assertEquals("Pendiente", ((TextView) ((LinearLayout) actividad.findViewById(R.id.comidas)).getChildAt(0).findViewById(R.id.comida_kcal)).getText().toString());
    }

    @Test public void marcarHechoYProgreso() {
        AppDePrueba app = (AppDePrueba) actividad.getApplication();
        app.entreno.guardar(new PerfilEntreno(PerfilEntreno.Disciplina.GYM, PerfilEntreno.Nivel.INTERMEDIO, 3,
                PerfilEntreno.Objetivo.FUERZA, 60));
        app.entreno.guardar(new Rutina(0, "Empuje", java.util.Set.of(HOY.getDayOfWeek()),
                List.of(new Ejercicio("Press banca", 4, 8, Ejercicio.Medida.REPETICIONES, OptionalDouble.of(60)))));
        app.repo.guardar(new Perfil(new com.apkgym.domain.Altura(1.75), 75), new RegistroPeso(HOY.minusDays(5), 81));
        app.repo.guardar(new RegistroPeso(HOY, 80.4));

        ((com.google.android.material.bottomnavigation.BottomNavigationView) actividad.findViewById(R.id.navegacion)).setSelectedItemId(R.id.nav_rutinas);
        esperar();
        assertEquals(View.VISIBLE, actividad.findViewById(R.id.tarjeta_hoy).getVisibility());
        assertEquals("Empuje", texto(R.id.hoy_nombre));
        pulsar(R.id.marcar_hecho);
        assertEquals(1, app.entreno.sesiones.size());
        assertEquals("Hecho · 60 min sumados a tu progreso", texto(R.id.hoy_detalle));

        ((com.google.android.material.bottomnavigation.BottomNavigationView) actividad.findViewById(R.id.navegacion)).setSelectedItemId(R.id.nav_progreso);
        esperar();
        assertEquals("-0.6 kg", texto(R.id.peso_cambio));
        assertEquals("1 de 1 sesiones", texto(R.id.entreno_cumplido));
        assertEquals("Racha: 1 seguidas · 60 min entrenados", texto(R.id.entreno_racha));
        assertEquals(7, ((LinearLayout) actividad.findViewById(R.id.entreno_dias)).getChildCount());
        assertEquals("—", texto(R.id.comida_promedio));
        actividad.findViewById(R.id.rango_mes).performClick();
        esperar();
        assertEquals(View.VISIBLE, actividad.findViewById(R.id.entreno_barras).getVisibility());
        assertEquals("en 30 días", texto(R.id.peso_cambio_nota));
    }

    @Test public void cadaAlimentoTieneFotoYCredito() throws Exception {
        for (com.apkgym.domain.Alimento a : com.apkgym.domain.CatalogoAlimentos.todos()) {
            actividad.getAssets().open(FotosAlimento.ruta(a.nombre())).close();
            assertNotNull(a.nombre(), FotosAlimento.credito(actividad, a.nombre()));
        }
    }

    private static String textoDe(AlertDialog d, int id) { return ((TextView) d.findViewById(id)).getText().toString(); }

    private void pulsar(int id) { actividad.findViewById(id).performClick(); esperar(); }

    private void escribir(int id, String valor) { ((EditText) actividad.findViewById(id)).setText(valor); esperar(); }

    private String texto(int id) { return ((TextView) actividad.findViewById(id)).getText().toString(); }
}
