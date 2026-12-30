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
        final com.apkgym.usecase.UsuarioRepository usuario = new com.apkgym.usecase.UsuarioRepository() {
            private com.apkgym.domain.Usuario u;
            @Override public Optional<com.apkgym.domain.Usuario> usuario() { return Optional.ofNullable(u); }
            @Override public void guardar(com.apkgym.domain.Usuario nuevo) { u = nuevo; }
        };

        @Override AppContainer crearContainer() {
            ZoneId zona = ZoneId.systemDefault();
            return new AppContainer(repo, entreno, comida, usuario, Clock.fixed(HOY.atTime(9, 0).atZone(zona).toInstant(), zona), Runnable::run);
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
                ((TextView) fila(catalogo.findViewById(R.id.lista_catalogo), 0).findViewById(R.id.ejercicio_nombre)).getText().toString());
        fila(catalogo.findViewById(R.id.lista_catalogo), 0).findViewById(R.id.ver_tecnica).performClick();
        esperar();
        AlertDialog tecnica = (AlertDialog) ShadowDialog.getLatestDialog();
        assertEquals("Trabaja: Pectoral", ((TextView) tecnica.findViewById(R.id.tecnica_principal)).getText().toString());
        assertEquals(3, ((LinearLayout) tecnica.findViewById(R.id.tecnica_pasos)).getChildCount());
        assertEquals("flexiones tiene foto", View.VISIBLE, tecnica.findViewById(R.id.fotos).getVisibility());
        tecnica.getButton(AlertDialog.BUTTON_NEGATIVE).performClick();
        esperar();
        assertTrue("volver deja el catálogo abierto", catalogo.isShowing());
        ((EditText) catalogo.findViewById(R.id.buscar)).setText("crol");
        fila(catalogo.findViewById(R.id.lista_catalogo), 0).findViewById(R.id.ver_tecnica).performClick();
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
        androidx.recyclerview.widget.RecyclerView encontrados = catalogo.findViewById(R.id.lista_catalogo);
        assertEquals(1, encontrados.getAdapter().getItemCount());
        fila(encontrados, 0).performClick();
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
        fila(actividad.findViewById(R.id.lista), 0).performClick();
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
        org.robolectric.RuntimeEnvironment.getApplication().getSharedPreferences("bienvenida", 0).edit().putBoolean("vista", true).commit();
        actividad = Robolectric.buildActivity(MainActivity.class).setup().get();
        esperar();
    }

    /** Como la abre alguien que acaba de instalarla. */
    private org.robolectric.android.controller.ActivityController<MainActivity> primeraVez() {
        actividad.finish();
        actividad.getSharedPreferences("bienvenida", 0).edit().clear().commit();
        org.robolectric.android.controller.ActivityController<MainActivity> control = Robolectric.buildActivity(MainActivity.class).setup();
        actividad = control.get();
        esperar();
        return control;
    }

    private void elegirChip(int grupo, int i) {
        ((android.view.ViewGroup) actividad.findViewById(grupo)).getChildAt(i).performClick();
        esperar();
    }

    @Test public void bienvenidaCompleta() {
        AppDePrueba app = (AppDePrueba) actividad.getApplication();
        org.robolectric.android.controller.ActivityController<MainActivity> control = primeraVez();
        assertEquals("Tu entrenamiento empieza aquí", texto(R.id.escena_titulo));
        assertEquals(View.GONE, actividad.findViewById(R.id.navegacion).getVisibility());
        actividad.findViewById(R.id.continuar).performClick();
        pulsar(R.id.continuar);
        assertEquals("un doble toque no se salta la escena", "¿Cómo te llamas?", texto(R.id.escena_titulo));
        assertEquals("Omitir este paso", texto(R.id.continuar));
        escribir(R.id.b_edad, "28");
        assertEquals("Continuar", texto(R.id.continuar));
        pulsar(R.id.continuar);
        assertEquals("Escribe tu nombre.", String.valueOf(((TextInputLayout) actividad.findViewById(R.id.b_campo_nombre)).getError()));
        assertEquals(View.VISIBLE, actividad.findViewById(R.id.b_sexo_error).getVisibility());
        escribir(R.id.b_nombre, "Ana");
        pulsar(R.id.b_mujer);
        control.recreate();
        actividad = control.get();
        esperar();
        assertEquals("girar conserva lo escrito", "Ana", texto(R.id.b_nombre));
        pulsar(R.id.continuar);

        assertEquals("¿De dónde partes?", texto(R.id.escena_titulo));
        escribir(R.id.b_peso, "80");
        pulsar(R.id.continuar);
        assertTrue("falta la estatura", ((TextInputLayout) actividad.findViewById(R.id.b_campo_altura)).getError() != null);
        escribir(R.id.b_altura, "170");
        pulsar(R.id.continuar);
        assertEquals("sin meta, el peso saludable más cercano", 71.9, app.repo.perfil().get().metaKg(), 0.001);
        pulsar(R.id.escena_atras);
        escribir(R.id.b_meta, "72");
        pulsar(R.id.continuar);
        assertEquals(72, app.repo.perfil().get().metaKg(), 0);
        assertEquals("volver no duplica el registro", 1, app.repo.registros().size());

        assertEquals("¿Qué entrenas?", texto(R.id.escena_titulo));
        ((LinearLayout) ((LinearLayout) actividad.findViewById(R.id.paso_ejercicio)).getChildAt(0)).getChildAt(1).performClick();
        pulsar(R.id.continuar);
        elegirChip(R.id.plan_1, 1);
        assertEquals("falta el nivel", "Omitir este paso", texto(R.id.continuar));
        elegirChip(R.id.plan_2, 0);
        pulsar(R.id.continuar);
        elegirChip(R.id.plan_1, 1);
        elegirChip(R.id.plan_2, 2);
        pulsar(R.id.continuar);
        assertEquals(new PerfilEntreno(PerfilEntreno.Disciplina.CALISTENIA, PerfilEntreno.Nivel.PRINCIPIANTE, 3, PerfilEntreno.Objetivo.GANAR_MUSCULO, 60),
                app.entreno.perfil().get());

        assertEquals("Todo listo, Ana", texto(R.id.escena_titulo));
        assertEquals(4, ((LinearLayout) actividad.findViewById(R.id.paso_guia)).getChildCount());
        pulsar(R.id.continuar);
        assertEquals(View.VISIBLE, actividad.findViewById(R.id.navegacion).getVisibility());
        assertNotNull(actividad.findViewById(R.id.tarjeta_entrenamiento));
        assertEquals(28, app.comida.perfil.edad());
        assertTrue(actividad.getSharedPreferences("bienvenida", 0).getBoolean("vista", false));
    }

    @Test public void bienvenidaOmitida() {
        AppDePrueba app = (AppDePrueba) actividad.getApplication();
        primeraVez();
        for (int i = 0; i < 4; i++) pulsar(R.id.continuar); // cada paso vacío se omite
        assertEquals("sin disciplina no se pregunta el plan", "Todo listo", texto(R.id.escena_titulo));
        actividad.getOnBackPressedDispatcher().onBackPressed();
        esperar();
        assertEquals("atrás vuelve por el mismo camino", "¿Qué entrenas?", texto(R.id.escena_titulo));
        pulsar(R.id.omitir_todo);
        assertNotNull(actividad.findViewById(R.id.tarjeta_entrenamiento));
        assertTrue(app.usuario.usuario().isEmpty() && app.repo.perfil().isEmpty() && app.entreno.perfil().isEmpty());
        assertTrue("no vuelve a salir", actividad.getSharedPreferences("bienvenida", 0).getBoolean("vista", false));
    }

    @Test public void quienYaTieneDatosNoVeLaBienvenida() {
        ((AppDePrueba) actividad.getApplication()).repo.guardar(new Perfil(new com.apkgym.domain.Altura(1.75), 75), new RegistroPeso(HOY, 80));
        primeraVez();
        assertNotNull(actividad.findViewById(R.id.tarjeta_entrenamiento));
        assertEquals(View.VISIBLE, actividad.findViewById(R.id.navegacion).getVisibility());
    }

    @Test public void perfilDeUsuario() {
        AppDePrueba app = (AppDePrueba) actividad.getApplication();
        pulsar(R.id.abrir_configuracion);
        assertEquals("Completa tu perfil", texto(R.id.usuario_nombre));
        pulsar(R.id.tarjeta_usuario);
        AlertDialog ventana = (AlertDialog) ShadowDialog.getLatestDialog();
        ((EditText) ventana.findViewById(R.id.correo)).setText("ana@");
        ((EditText) ventana.findViewById(R.id.estatura)).setText("165");
        ((EditText) ventana.findViewById(R.id.edad)).setText("28");
        ventana.getButton(AlertDialog.BUTTON_POSITIVE).performClick();
        esperar();
        assertTrue(ventana.isShowing());
        assertEquals("Escribe tu nombre.", String.valueOf(((TextInputLayout) ventana.findViewById(R.id.campo_nombre)).getError()));
        assertTrue(((TextInputLayout) ventana.findViewById(R.id.campo_correo)).getError() != null);
        assertEquals("con edad hace falta el sexo", View.VISIBLE, ventana.findViewById(R.id.sexo_error).getVisibility());
        assertEquals("están todos", java.util.Locale.getISOCountries().length, Paises.CODIGOS.size());
        ventana.findViewById(R.id.pais).performClick();
        esperar();
        AlertDialog paises = (AlertDialog) ShadowDialog.getLatestDialog();
        android.widget.ListView lista = paises.findViewById(R.id.lista_paises);
        assertEquals("todos y «Sin país»", Paises.CODIGOS.size() + 1, lista.getAdapter().getCount());
        EditText buscar = paises.findViewById(R.id.buscar_pais);
        buscar.setText("narnia");
        assertEquals(View.VISIBLE, paises.findViewById(R.id.pais_sin_resultados).getVisibility());
        buscar.setText("PERU");
        assertEquals(1, lista.getAdapter().getCount());
        assertEquals("Perú", lista.getAdapter().getItem(0));
        lista.performItemClick(null, 0, 0);
        esperar();
        assertFalse(paises.isShowing());
        assertEquals("Perú", textoDe(ventana, R.id.pais));
        ventana.findViewById(R.id.mujer).performClick();
        ((EditText) ventana.findViewById(R.id.nombre_usuario)).setText(" Ana ");
        ((EditText) ventana.findViewById(R.id.apellido)).setText("Pérez");
        ((EditText) ventana.findViewById(R.id.correo)).setText("ana@correo.com");
        ventana.getButton(AlertDialog.BUTTON_POSITIVE).performClick();
        esperar();
        assertFalse(ventana.isShowing());
        assertEquals("Ana Pérez", texto(R.id.usuario_nombre));
        assertEquals("AP", texto(R.id.usuario_iniciales));
        assertEquals("28 años · 1.65 m · Perú", texto(R.id.usuario_datos));
        assertEquals("sirve para las calorías", 28, app.comida.perfil.edad());
        assertEquals("ana@correo.com", app.usuario.usuario().get().correo());

        pulsar(R.id.volver);
        assertTrue(texto(R.id.saludo).endsWith(", Ana"));
        pulsar(R.id.tarjeta_peso);
        assertEquals("Mi peso ya trae la estatura", "1.65", texto(R.id.altura));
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
        fila(alimentos.findViewById(R.id.lista_catalogo), 0).performClick();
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
        assertEquals("Ensalada de frutas", ((TextView) fila(snacks.findViewById(R.id.lista_catalogo), 0).findViewById(R.id.nombre)).getText().toString());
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

    @Test public void semanaDeComida() {
        AppDePrueba app = (AppDePrueba) actividad.getApplication();
        com.apkgym.domain.Alimento huevo = com.apkgym.domain.CatalogoAlimentos.buscar("huevo").get(0);
        LocalDate ayer = HOY.minusDays(1); // hoy es lunes: ayer cae en la semana anterior
        app.comida.agregar(Consumo.de(ayer, com.apkgym.domain.Comida.CENA, huevo, huevo.inicial().conCantidad(2)));
        app.comida.agregar(Consumo.de(HOY, com.apkgym.domain.Comida.DESAYUNO, huevo, huevo.inicial()));
        ((com.google.android.material.bottomnavigation.BottomNavigationView) actividad.findViewById(R.id.navegacion)).setSelectedItemId(R.id.nav_comida);
        esperar();
        assertEquals("sin meta también sale el total", "Hoy llevas", texto(R.id.total_etiqueta));
        assertEquals("63", texto(R.id.total_kcal));
        assertEquals("6", texto(R.id.total_proteina));
        assertEquals("63 kcal · 6 g proteína", ((TextView) ((LinearLayout) actividad.findViewById(R.id.comidas)).getChildAt(0).findViewById(R.id.comida_kcal)).getText().toString());
        assertEquals("Esta semana", texto(R.id.semana_titulo));
        LinearLayout dias = actividad.findViewById(R.id.semana_dias);
        assertTrue(dias.getChildAt(0).isSelected());
        assertFalse("mañana no se puede elegir", dias.getChildAt(1).isEnabled());

        pulsar(R.id.semana_anterior);
        assertEquals("Del 14 dic al 20 dic", texto(R.id.semana_titulo));
        dias.getChildAt(6).performClick();
        esperar();
        assertEquals("El domingo comiste", texto(R.id.total_etiqueta));
        assertEquals("126", texto(R.id.total_kcal));
        assertEquals("el agua es de hoy", View.GONE, actividad.findViewById(R.id.tarjeta_agua).getVisibility());
        ((LinearLayout) actividad.findViewById(R.id.comidas)).getChildAt(0).findViewById(R.id.comida_agregar).performClick();
        esperar();
        AlertDialog alimentos = (AlertDialog) ShadowDialog.getLatestDialog();
        ((EditText) alimentos.findViewById(R.id.buscar)).setText("huevo");
        fila(alimentos.findViewById(R.id.lista_catalogo), 0).performClick();
        esperar();
        ((AlertDialog) ShadowDialog.getLatestDialog()).getButton(AlertDialog.BUTTON_POSITIVE).performClick();
        esperar();
        assertEquals("se anota en el día elegido", 2, app.comida.consumos(ayer).size());
        assertEquals(1, app.comida.consumos(HOY).size());
        pulsar(R.id.semana_siguiente);
        assertEquals("Hoy llevas", texto(R.id.total_etiqueta));
    }

    @Test public void balanceConComidaYEntrenamiento() {
        AppDePrueba app = (AppDePrueba) actividad.getApplication();
        app.repo.guardar(new Perfil(new com.apkgym.domain.Altura(1.80), 75), new RegistroPeso(HOY.minusDays(2), 80));
        var pollo = com.apkgym.domain.CatalogoAlimentos.conNombre("Arroz con pollo").orElseThrow();
        for (int i = 0; i < 3; i++) app.comida.agregar(com.apkgym.domain.Consumo.de(HOY.minusDays(i), com.apkgym.domain.Comida.ALMUERZO, pollo, 4));
        app.repo.guardar(new RegistroPeso(HOY, 79.8));
        esperar();
        pulsar(R.id.tarjeta_peso);
        assertEquals("Calcula tu cambio aproximado", texto(R.id.balance_kg));
        assertTrue(actividad.findViewById(R.id.balance).isClickable());

        app.comida.guardar(new com.apkgym.domain.PerfilNutricion(com.apkgym.domain.PerfilNutricion.Sexo.HOMBRE, 30, java.util.OptionalInt.empty()));
        actividad.findViewById(R.id.ver_dia).performClick();
        actividad.findViewById(R.id.ver_mes).performClick();
        actividad.findViewById(R.id.ver_dia).performClick();
        esperar();
        assertEquals("-0.1 kg", texto(R.id.balance_kg));
        assertEquals("aprox. hoy", texto(R.id.balance_periodo));
        assertEquals("0 kcal", texto(R.id.balance_entreno));
        LinearLayout lista = actividad.findViewById(R.id.lista);
        assertEquals("Comida y entreno: aprox. -0.1 kg", ((TextView) lista.getChildAt(0).findViewById(R.id.aproximado)).getText().toString());
        assertEquals(View.GONE, lista.getChildAt(1).findViewById(R.id.aproximado).getVisibility());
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
        AlertDialog cuanto = (AlertDialog) ShadowDialog.getLatestDialog();
        assertEquals("viene con lo del perfil", "En total: 1 h", textoDe(cuanto, R.id.duracion_nota));
        ((EditText) cuanto.findViewById(R.id.duracion_horas)).setText("11");
        cuanto.getButton(AlertDialog.BUTTON_POSITIVE).performClick();
        esperar();
        assertEquals("once horas no valen", 0, app.entreno.sesiones.size());
        ((EditText) cuanto.findViewById(R.id.duracion_horas)).setText("2");
        ((EditText) cuanto.findViewById(R.id.duracion_minutos)).setText("30");
        cuanto.getButton(AlertDialog.BUTTON_POSITIVE).performClick();
        esperar();
        assertEquals(150, app.entreno.sesiones.get(HOY).minutos());
        assertEquals("Hecho · 2 h 30 min sumados a tu progreso", texto(R.id.hoy_detalle));

        ((com.google.android.material.bottomnavigation.BottomNavigationView) actividad.findViewById(R.id.navegacion)).setSelectedItemId(R.id.nav_progreso);
        esperar();
        assertEquals("-0.6 kg", texto(R.id.peso_cambio));
        assertEquals("1 de 1 sesiones", texto(R.id.entreno_cumplido));
        assertEquals("Racha: 1 seguidas · 2 h 30 min entrenados", texto(R.id.entreno_racha));
        assertEquals(7, ((LinearLayout) actividad.findViewById(R.id.entreno_dias)).getChildCount());
        assertEquals("—", texto(R.id.comida_promedio));
        actividad.findViewById(R.id.rango_mes).performClick();
        esperar();
        assertEquals(View.VISIBLE, actividad.findViewById(R.id.entreno_barras).getVisibility());
        assertEquals("en 30 días", texto(R.id.peso_cambio_nota));
    }

    private android.app.NotificationManager sistema() { return actividad.getSystemService(android.app.NotificationManager.class); }

    private void permitirAvisos() { Shadows.shadowOf(sistema()).setNotificationsEnabled(true); }

    private AppDePrueba app() { return (AppDePrueba) actividad.getApplication(); }

    private void lunesConRutina() {
        app().entreno.guardar(new PerfilEntreno(PerfilEntreno.Disciplina.GYM, PerfilEntreno.Nivel.INTERMEDIO, 3, PerfilEntreno.Objetivo.FUERZA, 60));
        app().entreno.guardar(new Rutina(0, "Tirón", java.util.Set.of(java.time.DayOfWeek.MONDAY),
                List.of(new Ejercicio("Dominadas", 4, 8, Ejercicio.Medida.REPETICIONES, OptionalDouble.empty()))));
    }

    private String titulo(android.app.Notification n) { return n.extras.getString(android.app.Notification.EXTRA_TITLE); }

    private Long proximaRevision() {
        var alarma = Shadows.shadowOf(actividad.getSystemService(android.app.AlarmManager.class)).peekNextScheduledAlarm();
        return alarma == null ? null : alarma.getTriggerAtMs();
    }

    private long a(LocalDate dia, int hora) { return dia.atTime(hora, 0).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli(); }

    @Test public void losAvisosVienenApagadosYSeEligeElMomento() {
        permitirAvisos();
        assertNull("sin activar nada no se programa", proximaRevision());
        actividad.abrirConfiguracion();
        esperar();
        assertEquals(View.GONE, actividad.findViewById(R.id.avisos_momento).getVisibility());
        actividad.findViewById(R.id.aviso_comida).performClick();
        esperar();
        assertTrue(Notificaciones.activa(actividad, com.apkgym.domain.Aviso.Tipo.COMIDA));
        assertFalse("solo el que se tocó", Notificaciones.activa(actividad, com.apkgym.domain.Aviso.Tipo.PESAJE));
        assertEquals(View.VISIBLE, actividad.findViewById(R.id.avisos_momento).getVisibility());
        assertEquals("de noche si no elige", a(HOY, 20), (long) proximaRevision());
        actividad.findViewById(R.id.momento_tarde).performClick();
        esperar();
        assertEquals(a(HOY, 14), (long) proximaRevision());
        actividad.findViewById(R.id.momento_manana).performClick();
        esperar();
        assertEquals("las 8 ya pasaron: desde mañana", a(HOY.plusDays(1), 8), (long) proximaRevision());
        actividad.findViewById(R.id.aviso_comida).performClick();
        esperar();
        assertNull("al apagarlo deja de programarse", proximaRevision());
    }

    @Test public void sinPermisoNoQuedaActivado() {
        Shadows.shadowOf(sistema()).setNotificationsEnabled(false);
        actividad.abrirConfiguracion();
        esperar();
        actividad.findViewById(R.id.aviso_entreno).performClick();
        esperar();
        assertFalse(Notificaciones.activa(actividad, com.apkgym.domain.Aviso.Tipo.ENTRENAMIENTO));
        assertFalse(((android.widget.CompoundButton) actividad.findViewById(R.id.aviso_entreno).findViewById(R.id.interruptor)).isChecked());
    }

    @Test public void yaTermineMarcaSoloElDiaDelAviso() {
        permitirAvisos();
        lunesConRutina();
        for (var t : com.apkgym.domain.Aviso.Tipo.values()) Notificaciones.activar(actividad, t, true, app().container.reloj);
        AvisosReceiver.revisar(actividad, app().container);
        assertEquals("entrenamiento y comida; sin pesos no hay pesaje", 2, Shadows.shadowOf(sistema()).size());
        android.app.Notification n = Shadows.shadowOf(sistema()).getNotification(0);
        assertEquals("¿Terminaste Tirón?", titulo(n));
        assertEquals("Ya terminé", n.actions[0].title.toString());
        assertEquals("el dibujo se puede armar fuera de la app", View.VISIBLE,
                n.contentView.apply(actividad, new android.widget.FrameLayout(actividad)).findViewById(R.id.anima_entreno).getVisibility());
        assertEquals("una sola vez al día", a(HOY.plusDays(1), 20), (long) proximaRevision());

        AvisosReceiver.terminar(actividad, app().container, HOY.minusDays(1).toString());
        assertTrue("el aviso de ayer no marca hoy", app().entreno.sesiones(HOY, HOY).isEmpty());
        AvisosReceiver.terminar(actividad, app().container, HOY.toString());
        assertEquals(1, app().entreno.sesiones(HOY, HOY).size());
        assertEquals("Entrenamiento terminado", titulo(Shadows.shadowOf(sistema()).getNotification(0)));
    }

    @Test public void tocarElAvisoAbreSuPantalla() {
        Class<?>[] pantallas = {EntrenoFragment.class, ComidaFragment.class, PesoFragment.class};
        for (var t : com.apkgym.domain.Aviso.Tipo.values()) {
            actividad.onNewIntent(new android.content.Intent().putExtra(MainActivity.DESTINO, t.name()));
            esperar();
            assertEquals(pantallas[t.ordinal()], actividad.getSupportFragmentManager().findFragmentById(R.id.contenido).getClass());
        }
    }

    /** Los de un solo músculo cerraban la app al abrirlos. */
    @Test public void todosLosEjerciciosAbrenSuTecnica() {
        actividad.abrirRutinas();
        esperar();
        actividad.abrirCatalogo(false);
        esperar();
        var pantalla = actividad.getSupportFragmentManager().findFragmentById(R.id.contenido).getChildFragmentManager();
        for (com.apkgym.domain.Catalogo.Base b : com.apkgym.domain.Catalogo.todos()) {
            TecnicaDialog d = TecnicaDialog.de(b, false);
            d.showNow(pantalla, "prueba");
            assertEquals(b.nombre(), b.secundarios().isEmpty() ? View.GONE : View.VISIBLE,
                    d.requireDialog().findViewById(R.id.tecnica_secundario).getVisibility());
            d.dismissNow();
        }
    }

    @Test public void losEjerciciosNuevosTienenSusDosFotos() throws Exception {
        for (String n : List.of("Curl femoral", "Curl femoral acostado", "Curl femoral sentado", "Prensa para femoral",
                "Tríceps con barra sobre la cabeza", "Tríceps en polea sobre la cabeza")) {
            for (int i = 0; i < 2; i++) actividad.getAssets().open(FotosEjercicio.ruta(n, i)).close();
        }
    }

    @Test public void cadaAlimentoTieneFotoYCredito() throws Exception {
        for (com.apkgym.domain.Alimento a : com.apkgym.domain.CatalogoAlimentos.todos()) {
            actividad.getAssets().open(FotosAlimento.ruta(a.nombre())).close();
            assertNotNull(a.nombre(), FotosAlimento.credito(actividad, a.nombre()));
        }
    }

    private static String textoDe(AlertDialog d, int id) { return ((TextView) d.findViewById(id)).getText().toString(); }

    private View fila(androidx.recyclerview.widget.RecyclerView lista, int i) {
        esperar();
        return lista.findViewHolderForAdapterPosition(i).itemView;
    }

    private void pulsar(int id) { actividad.findViewById(id).performClick(); esperar(); }

    private void escribir(int id, String valor) { ((EditText) actividad.findViewById(id)).setText(valor); esperar(); }

    private String texto(int id) { return ((TextView) actividad.findViewById(id)).getText().toString(); }

    @Test public void rutinaPorZonasConSuDuracion() {
        lunesConRutina();
        app().entreno.guardar(new Rutina(1, "Mixta", java.util.Set.of(java.time.DayOfWeek.MONDAY), List.of(
                new Ejercicio("Sentadilla", 4, 8, Ejercicio.Medida.REPETICIONES, OptionalDouble.of(60)),
                new Ejercicio("Mi invento", 3, 12, Ejercicio.Medida.REPETICIONES, OptionalDouble.empty()),
                new Ejercicio("Press banca", 4, 8, Ejercicio.Medida.REPETICIONES, OptionalDouble.of(50)))));
        actividad.abrirRutinas();
        esperar();
        assertEquals("Pecho · Piernas · Otros", texto(R.id.rutina_zonas));
        actividad.abrirRutina(1);
        esperar();
        LinearLayout lista = actividad.findViewById(R.id.lista_ejercicios);
        List<String> orden = new ArrayList<>();
        for (int i = 0; i < lista.getChildCount(); i++) {
            TextView t = lista.getChildAt(i).findViewById(R.id.zona_nombre);
            orden.add(((TextView) (t != null ? t : lista.getChildAt(i).findViewById(R.id.ejercicio_nombre))).getText().toString());
        }
        assertEquals(List.of("Pecho", "Press banca", "Piernas", "Sentadilla", "Otros", "Mi invento"), orden);
        lista.getChildAt(1).performClick();
        esperar();
        assertEquals("abre el que se tocó", "Press banca", ((EditText) ShadowDialog.getLatestDialog().findViewById(R.id.ejercicio_nombre)).getText().toString());
        ShadowDialog.getLatestDialog().dismiss();

        escribir(R.id.duracion_minutos, "150");
        assertEquals("En total: 2 h 30 min", texto(R.id.duracion_nota));
        pulsar(R.id.guardar_rutina);
        assertEquals(150, app().entreno.rutinas().get(0).minutos().getAsInt());
        assertEquals("Pecho · Piernas · Otros · 2 h 30 min", texto(R.id.rutina_zonas));
        actividad.abrirRutina(1);
        esperar();
        assertEquals("2", texto(R.id.duracion_horas));
        assertEquals("30", texto(R.id.duracion_minutos));
    }

    private void datosDeReporte() {
        lunesConRutina();
        app().entreno.sesiones.put(HOY, new com.apkgym.domain.Sesion(HOY, "Tirón", 150));
        app().usuario.guardar(new com.apkgym.domain.Usuario("Ana|Lu", "Secreto", "ana@correo.com", "PE", Optional.empty()));
        app().repo.guardar(new Perfil(new com.apkgym.domain.Altura(1.75), 75), new RegistroPeso(HOY.minusDays(5), 81));
        app().repo.guardar(new RegistroPeso(HOY, 80.4));
        app().comida.guardar(new PerfilNutricion(PerfilNutricion.Sexo.MUJER, 30, java.util.OptionalInt.of(2000)));
        app().comida.agregar(Consumo.de(HOY, com.apkgym.domain.Comida.ALMUERZO, com.apkgym.domain.CatalogoAlimentos.conNombre("Arroz con pollo").get(), 4));
    }

    private Documento reporte(com.apkgym.usecase.DatosReporte.Parte... partes) {
        return RedactarReporte.de(actividad, app().container.verReporte.ver(com.apkgym.domain.Rango.SEMANA, java.util.Set.of(partes)));
    }

    @Test public void elReadmeSeEntiendeSolo() {
        datosDeReporte();
        String t = ReporteMarkdown.escribir(reporte(com.apkgym.usecase.DatosReporte.Parte.values()));
        for (String s : List.of("# Reporte de Ana\\|Lu", "Del mar 15 dic 2026 al lun 21 dic 2026", "- **Peso actual:** 80.4 kg", "- **Edad:** 30 años",
                "## Progreso", "| lun 21 dic 2026 | 80.4 | -0.6 |", "## Entrenamiento", "| Espalda | Dominadas | 4 | 8 repeticiones | — |",
                "| lun 21 dic 2026 | Tirón | 2 h 30 min |", "## Comida", "| lun 21 dic 2026 | Almuerzo | Arroz con pollo |", "| lun 21 dic 2026 | 1963 |", "## Cómo leer este reporte"))
            assertTrue("falta: " + s + "\n" + t, t.contains(s));
        for (String s : List.of("Secreto", "ana@correo.com", "Perú")) assertFalse(s, t.contains(s));

        String solo = ReporteMarkdown.escribir(reporte(com.apkgym.usecase.DatosReporte.Parte.COMIDA));
        assertTrue(solo.contains("## Comida"));
        assertFalse(solo.contains("## Progreso") || solo.contains("## Entrenamiento"));
    }

    @Test public void reporteSinDatos() {
        String t = ReporteMarkdown.escribir(reporte(com.apkgym.usecase.DatosReporte.Parte.values()));
        for (String s : List.of("Sin registros de peso", "Todavía no hay rutinas", "Ningún entrenamiento", "Sin comidas anotadas")) assertTrue(s, t.contains(s));
    }

    @Test public void guardarReporte() throws Exception {
        datosDeReporte();
        ((com.google.android.material.bottomnavigation.BottomNavigationView) actividad.findViewById(R.id.navegacion)).setSelectedItemId(R.id.nav_progreso);
        esperar();
        pulsar(R.id.tarjeta_reporte);
        AlertDialog d = (AlertDialog) ShadowDialog.getLatestDialog();
        for (int parte : new int[]{R.id.parte_comida, R.id.parte_entreno, R.id.parte_progreso}) d.findViewById(parte).performClick();
        assertFalse("sin partes no hay reporte", d.getButton(AlertDialog.BUTTON_POSITIVE).isEnabled());
        d.findViewById(R.id.parte_comida).performClick();
        d.findViewById(R.id.formato_readme).performClick();
        d.getButton(AlertDialog.BUTTON_NEGATIVE).performClick();
        esperar();
        android.content.Intent pedido = Shadows.shadowOf(actividad).getNextStartedActivity();
        assertEquals("STrainer-reporte-2026-12-21.md", pedido.getStringExtra(android.content.Intent.EXTRA_TITLE));
        android.net.Uri destino = android.net.Uri.parse("content://prueba/reporte");
        var salida = new java.io.ByteArrayOutputStream();
        Shadows.shadowOf(actividad.getContentResolver()).registerOutputStream(destino, salida);
        Shadows.shadowOf(actividad).receiveResult(pedido, android.app.Activity.RESULT_OK, new android.content.Intent().setData(destino));
        esperar();
        String t = salida.toString(java.nio.charset.StandardCharsets.UTF_8);
        assertTrue(t.contains("## Comida") && !t.contains("## Progreso"));
        assertFalse(d.isShowing());
    }

    @Test public void comidaMuestraLaCargaYLuegoTodo() {
        datosDeReporte();
        actividad.abrirComida();
        actividad.getSupportFragmentManager().executePendingTransactions();
        assertEquals(View.VISIBLE, actividad.findViewById(R.id.comida_carga).getVisibility());
        assertEquals(View.INVISIBLE, actividad.findViewById(R.id.comida_contenido).getVisibility());
        esperar();
        assertEquals(View.INVISIBLE, actividad.findViewById(R.id.comida_carga).getVisibility());
        assertEquals(View.VISIBLE, actividad.findViewById(R.id.comida_contenido).getVisibility());
        assertEquals(1f, actividad.findViewById(R.id.comida_contenido).getAlpha(), 0);
        LinearLayout comidas = actividad.findViewById(R.id.comidas);
        assertEquals("una vez cada comida", com.apkgym.domain.Comida.values().length, comidas.getChildCount());
        View primera = comidas.getChildAt(0);
        new androidx.lifecycle.ViewModelProvider(actividad).get(ComidaViewModel.class).cargar();
        esperar();
        assertSame("si nada cambió no se vuelve a dibujar", primera, comidas.getChildAt(0));
    }

    @Test public void escribirEnElBuscadorSoloCreaLasFilasQueSeVen() {
        datosDeReporte();
        actividad.abrirComida();
        esperar();
        ((LinearLayout) actividad.findViewById(R.id.comidas)).getChildAt(0).findViewById(R.id.comida_agregar).performClick();
        esperar();
        AlertDialog d = (AlertDialog) ShadowDialog.getLatestDialog();
        androidx.recyclerview.widget.RecyclerView lista = d.findViewById(R.id.lista_catalogo);
        ((EditText) d.findViewById(R.id.buscar)).setText("a");
        esperar();
        int total = lista.getAdapter().getItemCount();
        assertTrue("casi todo tiene una a: " + total, total > 80);
        assertTrue("filas creadas: " + lista.getChildCount(), lista.getChildCount() > 0 && lista.getChildCount() < 15);
        ((EditText) d.findViewById(R.id.buscar)).setText("arroz chaufa");
        assertEquals("Arroz chaufa", ((TextView) fila(lista, 0).findViewById(R.id.nombre)).getText().toString());
        ((EditText) d.findViewById(R.id.buscar)).setText("zzz");
        esperar();
        assertEquals(0, lista.getAdapter().getItemCount());
        assertEquals(View.VISIBLE, d.findViewById(R.id.sin_resultados).getVisibility());
    }

    @Test public void entrenamientoMuestraLaCargaYLuegoTodo() {
        lunesConRutina();
        app().entreno.guardar(new Rutina(0, "Libre", java.util.Set.of(), List.of(new Ejercicio("Press banca", 4, 8, Ejercicio.Medida.REPETICIONES, OptionalDouble.of(60)))));
        actividad.abrirRutinas();
        actividad.getSupportFragmentManager().executePendingTransactions();
        assertEquals(View.INVISIBLE, actividad.findViewById(R.id.entreno_contenido).getVisibility());
        esperar();
        assertEquals(View.INVISIBLE, actividad.findViewById(R.id.entreno_carga).getVisibility());
        assertEquals(View.VISIBLE, actividad.findViewById(R.id.entreno_contenido).getVisibility());
        assertEquals(View.VISIBLE, actividad.findViewById(R.id.con_perfil).getVisibility());
        LinearLayout rutinas = actividad.findViewById(R.id.lista_rutinas);
        assertEquals("una vez cada rutina", 2, rutinas.getChildCount());
        assertEquals(4, ((LinearLayout) actividad.findViewById(R.id.catalogo_fotos)).getChildCount());
        View primera = rutinas.getChildAt(0);
        new androidx.lifecycle.ViewModelProvider(actividad).get(EntrenoViewModel.class).cargar();
        esperar();
        assertSame("si nada cambió no se vuelve a dibujar", primera, rutinas.getChildAt(0));

        // Responder otra vez lo mismo vuelve al perfil.
        pulsar(R.id.tarjeta_perfil);
        assertEquals(View.VISIBLE, actividad.findViewById(R.id.preguntas).getVisibility());
        int[] mismas = {0, 1, 1, 2, 2};
        for (int i : mismas) {
            ((LinearLayout) actividad.findViewById(R.id.opciones)).getChildAt(i).performClick();
            esperar();
        }
        assertEquals(View.GONE, actividad.findViewById(R.id.preguntas).getVisibility());
        assertEquals(View.VISIBLE, actividad.findViewById(R.id.con_perfil).getVisibility());
    }
}
