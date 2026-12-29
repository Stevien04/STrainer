package com.apkgym.app;

import android.content.Context;
import android.content.res.Configuration;
import android.os.Bundle;
import android.view.View;
import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import com.apkgym.app.databinding.ActivityMainBinding;
import com.google.android.material.snackbar.Snackbar;
import java.util.Locale;

public class MainActivity extends AppCompatActivity {
    private static final String RUTINAS = "rutinas", COMIDA = "comida", PROGRESO = "progreso";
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
            vista.navegacion.setVisibility(teclado ? View.GONE : View.VISIBLE);
            v.setPadding(barras.left, barras.top, barras.right,
                    teclado ? insets.getInsets(WindowInsetsCompat.Type.ime()).bottom : 0);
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

        if (estado == null) {
            getSupportFragmentManager().beginTransaction().replace(R.id.contenido, new InicioFragment()).commit();
        }
    }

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
