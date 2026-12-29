package com.apkgym.app;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.os.Bundle;
import android.view.View;
import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import com.apkgym.app.databinding.ActivityMainBinding;
import com.apkgym.domain.Aviso;
import com.google.android.material.snackbar.Snackbar;
import java.util.Locale;

public class MainActivity extends AppCompatActivity {
    private static final String RUTINAS = "rutinas", COMIDA = "comida", PROGRESO = "progreso", BIENVENIDA_VISTA = "vista";
    /** Extra con el tipo de aviso que se tocó: decide qué pantalla abrir. */
    static final String DESTINO = "destino";
    private ActivityMainBinding vista;

    /** La app está solo en español: también el calendario, sea cual sea el idioma del teléfono. */
    @Override protected void attachBaseContext(Context base) {
        Locale.setDefault(Formato.ES);
        Configuration ajustes = new Configuration(base.getResources().getConfiguration());
        ajustes.setLocale(Formato.ES);
        super.attachBaseContext(base.createConfigurationContext(ajustes));
    }

    @Override protected void onCreate(Bundle estado) {
        super.onCreate(estado);
        EdgeToEdge.enable(this);
        vista = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(vista.getRoot());

        ViewCompat.setOnApplyWindowInsetsListener(vista.getRoot(), (v, insets) -> {
            Insets barras = insets.getInsets(WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.displayCutout());
            boolean teclado = insets.isVisible(WindowInsetsCompat.Type.ime());
            boolean completa = pantallaCompleta();
            vista.navegacion.setVisibility(teclado || completa ? View.GONE : View.VISIBLE);
            v.setPadding(barras.left, barras.top, barras.right,
                    Math.max(teclado ? insets.getInsets(WindowInsetsCompat.Type.ime()).bottom : 0, completa ? barras.bottom : 0));
            return insets;
        });

        vista.navegacion.setOnItemSelectedListener(item -> {
            if (item.getItemId() == R.id.nav_inicio) {
                getSupportFragmentManager().popBackStack(null, FragmentManager.POP_BACK_STACK_INCLUSIVE);
                return true;
            }
            if (item.getItemId() == R.id.nav_rutinas) return abrirRutinas();
            if (item.getItemId() == R.id.nav_comida) return abrir(new ComidaFragment(), COMIDA);
            if (item.getItemId() == R.id.nav_progreso) return abrir(new ProgresoFragment(), PROGRESO);
            return false;
        });
        vista.navegacion.setOnItemReselectedListener(item -> {
            if (item.getItemId() == R.id.nav_rutinas) getSupportFragmentManager().popBackStack(RUTINAS, 0);
            if (item.getItemId() == R.id.nav_comida) getSupportFragmentManager().popBackStack(COMIDA, 0);
            if (item.getItemId() == R.id.nav_progreso) getSupportFragmentManager().popBackStack(PROGRESO, 0);
        });
        getSupportFragmentManager().addOnBackStackChangedListener(this::marcarPestana);

        if (getSupportFragmentManager().findFragmentById(R.id.contenido) == null) empezar();
        else if (pantallaCompleta()) vista.navegacion.setVisibility(View.GONE);
    }

    /** La bienvenida solo sale la primera vez, y nunca a quien ya tiene datos guardados. */
    private void empezar() {
        if (ajustes().getBoolean(BIENVENIDA_VISTA, false)) {
            abrirPrimera(new InicioFragment());
            return;
        }
        vista.navegacion.setVisibility(View.GONE);
        AppContainer container = ((GymApp) getApplication()).container;
        container.segundoPlano.execute(() -> {
            boolean nueva = container.bienvenida.haceFalta();
            ContextCompat.getMainExecutor(this).execute(() -> {
                // Si la pantalla se cerró mientras tanto, la próxima vez vuelve a preguntar.
                if (isDestroyed() || getSupportFragmentManager().isStateSaved()) return;
                if (!nueva) recordarBienvenida();
                abrirPrimera(nueva ? new BienvenidaFragment() : new InicioFragment());
            });
        });
    }

    /** Si se salió de la app justo al arrancar, la pantalla sigue vacía. */
    @Override protected void onRestart() {
        super.onRestart();
        if (getSupportFragmentManager().findFragmentById(R.id.contenido) == null) empezar();
    }

    private void abrirPrimera(Fragment pantalla) {
        getSupportFragmentManager().beginTransaction().replace(R.id.contenido, pantalla).commitNow();
        acomodarBarra();
        abrirDestino();
    }

    @Override protected void onNewIntent(Intent nuevo) {
        super.onNewIntent(nuevo);
        setIntent(nuevo);
        abrirDestino();
    }

    /** Lleva a la pantalla del aviso que se tocó, una sola vez. */
    private void abrirDestino() {
        String destino = getIntent().getStringExtra(DESTINO);
        FragmentManager pantallas = getSupportFragmentManager();
        if (destino == null || pantallaCompleta() || pantallas.isStateSaved()) return;
        getIntent().removeExtra(DESTINO);
        if (destino.equals(Aviso.Tipo.ENTRENAMIENTO.name())) abrirRutinas();
        else if (destino.equals(Aviso.Tipo.COMIDA.name())) abrirComida();
        else {
            pantallas.popBackStackImmediate(null, FragmentManager.POP_BACK_STACK_INCLUSIVE);
            abrirPeso();
        }
    }

    void terminarBienvenida(boolean omitida) {
        FragmentManager pantallas = getSupportFragmentManager();
        if (pantallas.isStateSaved()) return;
        recordarBienvenida();
        pantallas.beginTransaction().setCustomAnimations(R.anim.entra_derecha, R.anim.sale)
                .replace(R.id.contenido, new InicioFragment()).commitNow();
        acomodarBarra();
        if (omitida) avisar(getString(R.string.bienvenida_omitida));
    }

    private void acomodarBarra() {
        vista.navegacion.setVisibility(pantallaCompleta() ? View.GONE : View.VISIBLE);
        ViewCompat.requestApplyInsets(vista.getRoot());
    }

    /** Sin la barra de pestañas: la bienvenida, y el instante antes de saber qué mostrar. */
    private boolean pantallaCompleta() {
        Fragment actual = getSupportFragmentManager().findFragmentById(R.id.contenido);
        return actual == null || actual instanceof BienvenidaFragment;
    }

    private SharedPreferences ajustes() { return getSharedPreferences("bienvenida", MODE_PRIVATE); }

    private void recordarBienvenida() { ajustes().edit().putBoolean(BIENVENIDA_VISTA, true).apply(); }

    void abrirPeso() { abrirSobreInicio(new PesoFragment()); }

    void abrirConfiguracion() { abrirSobreInicio(new ConfiguracionFragment()); }

    private void abrirSobreInicio(Fragment pantalla) {
        FragmentManager pantallas = getSupportFragmentManager();
        if (pantallas.isStateSaved() || pantallas.getBackStackEntryCount() > 0) return;
        pantallas.beginTransaction()
                .setCustomAnimations(R.anim.entra_derecha, R.anim.sale, R.anim.entra_izquierda, R.anim.sale)
                .replace(R.id.contenido, pantalla)
                .addToBackStack(null)
                .commit();
    }

    /** Las rutinas se abren sobre Inicio: atrás vuelve a Inicio. */
    boolean abrirRutinas() {
        FragmentManager pantallas = getSupportFragmentManager();
        if (pantallas.isStateSaved()) return false;
        pantallas.popBackStack(null, FragmentManager.POP_BACK_STACK_INCLUSIVE);
        pantallas.beginTransaction()
                .setCustomAnimations(R.anim.entra_derecha, R.anim.sale, R.anim.entra_izquierda, R.anim.sale)
                .replace(R.id.contenido, new EntrenoFragment())
                .addToBackStack(RUTINAS)
                .commit();
        return true;
    }

    boolean abrirComida() { return abrir(new ComidaFragment(), COMIDA); }

    /** Como las rutinas: una pestaña se abre sobre Inicio y atrás vuelve a Inicio. */
    private boolean abrir(Fragment pantalla, String nombre) {
        FragmentManager pantallas = getSupportFragmentManager();
        if (pantallas.isStateSaved()) return false;
        pantallas.popBackStack(null, FragmentManager.POP_BACK_STACK_INCLUSIVE);
        pantallas.beginTransaction()
                .setCustomAnimations(R.anim.entra_derecha, R.anim.sale, R.anim.entra_izquierda, R.anim.sale)
                .replace(R.id.contenido, pantalla)
                .addToBackStack(nombre)
                .commit();
        return true;
    }

    void abrirRutina(long id) {
        FragmentManager pantallas = getSupportFragmentManager();
        if (pantallas.isStateSaved() || pantallas.findFragmentById(R.id.contenido) instanceof RutinaFragment) return;
        pantallas.beginTransaction()
                .setCustomAnimations(R.anim.entra_derecha, R.anim.sale, R.anim.entra_izquierda, R.anim.sale)
                .replace(R.id.contenido, RutinaFragment.para(id))
                .addToBackStack(null)
                .commit();
    }

    void abrirCatalogo(boolean buscar) {
        FragmentManager pantallas = getSupportFragmentManager();
        if (pantallas.isStateSaved() || pantallas.findFragmentById(R.id.contenido) instanceof CatalogoFragment) return;
        pantallas.beginTransaction()
                .setCustomAnimations(R.anim.entra_derecha, R.anim.sale, R.anim.entra_izquierda, R.anim.sale)
                .replace(R.id.contenido, CatalogoFragment.para(buscar))
                .addToBackStack(null)
                .commit();
    }

    /** La pestaña marcada sigue a la pantalla visible, también al volver atrás. */
    private void marcarPestana() {
        Fragment actual = getSupportFragmentManager().findFragmentById(R.id.contenido);
        boolean rutinas = actual instanceof EntrenoFragment || actual instanceof RutinaFragment || actual instanceof CatalogoFragment;
        vista.navegacion.getMenu().findItem(rutinas ? R.id.nav_rutinas : actual instanceof ComidaFragment ? R.id.nav_comida
                : actual instanceof ProgresoFragment ? R.id.nav_progreso : R.id.nav_inicio).setChecked(true);
    }


    void avisar(String texto) {
        Snackbar.make(vista.contenido, texto, Snackbar.LENGTH_SHORT).setAnchorView(vista.navegacion).show();
    }
}
