package com.apkgym.app;

import android.Manifest;
import android.content.Intent;
import android.graphics.drawable.Animatable;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.text.format.DateFormat;
import android.view.View;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.view.ViewCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import com.apkgym.app.databinding.FragmentConfiguracionBinding;
import com.apkgym.app.databinding.FilaAvisoBinding;
import com.apkgym.domain.Aviso;
import com.apkgym.domain.Usuario;
import com.apkgym.usecase.DatosUsuario;
import java.util.ArrayList;
import java.util.List;

public class ConfiguracionFragment extends Fragment {
    /** Lo que duran los dibujos animados de cada aviso: un ciclo empieza y termina en reposo. */
    private static final long CICLO = 2400;
    private static final Aviso.Momento[] MOMENTOS = Aviso.Momento.values();

    private FragmentConfiguracionBinding avisos;
    private AvisosViewModel modeloAvisos;
    /** El aviso que se quiso activar y espera el permiso. */
    @Nullable private Aviso.Tipo pendiente;
    private final ActivityResultLauncher<String> permiso = registerForActivityResult(new ActivityResultContracts.RequestPermission(), si -> {
        if (!si) {
            pendiente = null;
            ((MainActivity) requireActivity()).avisar(getString(R.string.avisos_sin_permiso));
        }
        // Con permiso, onResume activa el pendiente.
        if (isResumed()) activarPendiente();
    });

    public ConfiguracionFragment() { super(R.layout.fragment_configuracion); }

    @Override public void onViewCreated(@NonNull View raiz, @Nullable Bundle estado) {
        FragmentConfiguracionBinding vista = FragmentConfiguracionBinding.bind(raiz);
        vista.volver.setOnClickListener(v -> requireActivity().getOnBackPressedDispatcher().onBackPressed());
        UsuarioViewModel usuario = new ViewModelProvider(requireActivity()).get(UsuarioViewModel.class);
        usuario.datos().observe(getViewLifecycleOwner(), d -> mostrarUsuario(vista, d));
        usuario.cargar();
        vista.tarjetaUsuario.setOnClickListener(v -> {
            if (usuario.datos().getValue() != null && getChildFragmentManager().findFragmentByTag("usuario") == null)
                new UsuarioDialog().showNow(getChildFragmentManager(), "usuario");
        });
        prepararAvisos(vista, estado);
        marcar(vista, Apariencia.elegida(requireContext()));
        vista.temaCeleste.setOnClickListener(v -> elegir(vista, Apariencia.Tema.CELESTE));
        vista.temaNocturno.setOnClickListener(v -> elegir(vista, Apariencia.Tema.NOCTURNO));
    }

    /* ---- Notificaciones ---- */

    private void prepararAvisos(FragmentConfiguracionBinding vista, @Nullable Bundle estado) {
        avisos = vista;
        if (estado != null && estado.getString("pendiente") != null) pendiente = Aviso.Tipo.valueOf(estado.getString("pendiente"));
        modeloAvisos = new ViewModelProvider(this).get(AvisosViewModel.class);
        prepararFila(Aviso.Tipo.ENTRENAMIENTO, R.string.aviso_entrenamiento, R.drawable.anima_entreno);
        prepararFila(Aviso.Tipo.COMIDA, R.string.aviso_comida, R.drawable.anima_comida);
        prepararFila(Aviso.Tipo.PESAJE, R.string.aviso_peso, R.drawable.anima_pesaje);
        vista.avisoComida.detalle.setText(R.string.aviso_comida_detalle);
        modeloAvisos.estado().observe(getViewLifecycleOwner(), e -> {
            vista.avisoEntreno.detalle.setText(e.hayRutinas() ? R.string.aviso_entrenamiento_detalle : R.string.aviso_entrenamiento_sin_rutina);
            vista.avisoPesaje.detalle.setText(e.proximoPesaje().map(f -> getString(R.string.aviso_peso_detalle, Formato.fecha(f, "EEEE d 'de' MMMM")))
                    .orElseGet(() -> getString(R.string.aviso_peso_sin_peso)));
        });
        modeloAvisos.cargar();
        vista.verEjemplo.setOnClickListener(v -> Notificaciones.ejemplo(requireContext(), modeloAvisos.reloj()));
    }

    @Override public void onViewStateRestored(@Nullable Bundle estado) {
        super.onViewStateRestored(estado);
        // Después de restaurar la vista, para que repetir la selección guardada no cuente como una elección.
        int[] botones = {R.id.momento_manana, R.id.momento_tarde, R.id.momento_noche};
        avisos.momentos.check(botones[Notificaciones.momento(requireContext()).ordinal()]);
        avisos.momentos.addOnButtonCheckedListener((grupo, id, marcado) -> {
            if (!marcado) return;
            for (int i = 0; i < botones.length; i++) if (botones[i] == id) Notificaciones.elegir(requireContext(), MOMENTOS[i], modeloAvisos.reloj());
            mostrarAvisos();
        });
    }

    @Override public void onResume() {
        super.onResume();
        activarPendiente(); // el permiso también se cambia desde los ajustes del teléfono
    }

    @Override public void onSaveInstanceState(@NonNull Bundle estado) {
        super.onSaveInstanceState(estado);
        if (pendiente != null) estado.putString("pendiente", pendiente.name());
    }

    @Override public void onDestroyView() {
        super.onDestroyView();
        avisos = null;
    }

    private FilaAvisoBinding fila(Aviso.Tipo tipo) {
        return tipo == Aviso.Tipo.ENTRENAMIENTO ? avisos.avisoEntreno : tipo == Aviso.Tipo.COMIDA ? avisos.avisoComida : avisos.avisoPesaje;
    }

    private void prepararFila(Aviso.Tipo tipo, int titulo, int dibujo) {
        FilaAvisoBinding fila = fila(tipo);
        fila.titulo.setText(titulo);
        fila.anima.setImageResource(dibujo);
        // Las tres filas comparten ids: lo que está activo se lee de los ajustes, no de la vista guardada.
        fila.interruptor.setSaveEnabled(false);
        fila.getRoot().setOnClickListener(v -> tocar(tipo));
    }

    private void tocar(Aviso.Tipo tipo) {
        if (fila(tipo).interruptor.isChecked()) {
            Notificaciones.activar(requireContext(), tipo, false, modeloAvisos.reloj());
            mostrarAvisos();
            return;
        }
        pendiente = tipo;
        if (Notificaciones.permitidas(requireContext())) {
            activarPendiente();
        } else if (Build.VERSION.SDK_INT >= 33 && (!Notificaciones.yaPregunto(requireContext())
                || shouldShowRequestPermissionRationale(Manifest.permission.POST_NOTIFICATIONS))) {
            Notificaciones.recordarPregunta(requireContext());
            permiso.launch(Manifest.permission.POST_NOTIFICATIONS);
        } else {
            // Android ya no vuelve a preguntar: solo queda activarlo en sus ajustes.
            startActivity(new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, requireContext().getPackageName()));
        }
    }

    private void activarPendiente() {
        if (pendiente != null && Notificaciones.permitidas(requireContext())) {
            Notificaciones.activar(requireContext(), pendiente, true, modeloAvisos.reloj());
            animar(fila(pendiente));
        }
        pendiente = null;
        mostrarAvisos();
    }

    private void mostrarAvisos() {
        boolean permitidas = Notificaciones.permitidas(requireContext()), alguna = false;
        for (Aviso.Tipo tipo : Aviso.Tipo.values()) {
            boolean activa = permitidas && Notificaciones.activa(requireContext(), tipo);
            alguna |= activa;
            FilaAvisoBinding fila = fila(tipo);
            fila.interruptor.setChecked(activa);
            ViewCompat.setStateDescription(fila.getRoot(), getString(activa ? R.string.activado : R.string.desactivado));
        }
        avisos.avisosMomento.setVisibility(alguna ? View.VISIBLE : View.GONE);
        avisos.momentoNota.setText(getString(R.string.momento_nota, DateFormat.getTimeFormat(requireContext())
                .format(java.util.Date.from(Notificaciones.momento(requireContext()).hora().atDate(java.time.LocalDate.now()).atZone(java.time.ZoneId.systemDefault()).toInstant()))));
    }

    /** Una sola vuelta, como respuesta a activarlo. */
    private static void animar(FilaAvisoBinding fila) {
        Animatable dibujo = (Animatable) fila.anima.getDrawable();
        dibujo.stop();
        dibujo.start();
        fila.anima.postDelayed(dibujo::stop, CICLO);
    }

    private void mostrarUsuario(FragmentConfiguracionBinding vista, DatosUsuario.Datos d) {
        Usuario u = d.usuario().orElse(null);
        vista.usuarioIniciales.setText(u == null ? "?" : u.iniciales());
        vista.usuarioNombre.setText(u == null ? getString(R.string.perfil_vacio) : u.nombreCompleto());
        vista.usuarioCorreo.setText(u == null ? getString(R.string.perfil_vacio_detalle) : u.correo());
        vista.usuarioCorreo.setVisibility(u != null && u.correo().isEmpty() ? View.GONE : View.VISIBLE);
        List<String> datos = new ArrayList<>();
        d.nutricion().ifPresent(p -> datos.add(getString(R.string.edad_valor, p.edad())));
        d.altura().ifPresent(a -> datos.add(getString(R.string.valor_m, Formato.altura(a.metros()))));
        if (u != null && !u.pais().isEmpty()) datos.add(Paises.nombre(u.pais()));
        vista.usuarioDatos.setText(String.join(" · ", datos));
        vista.usuarioDatos.setVisibility(u == null || datos.isEmpty() ? View.GONE : View.VISIBLE);
        vista.usuarioEditar.setVisibility(u == null ? View.GONE : View.VISIBLE);
    }

    private void elegir(FragmentConfiguracionBinding vista, Apariencia.Tema tema) {
        if (tema == Apariencia.elegida(requireContext())) return;
        marcar(vista, tema);
        Apariencia.elegir(requireContext(), tema);
    }

    private static void marcar(FragmentConfiguracionBinding vista, Apariencia.Tema tema) {
        boolean nocturno = tema == Apariencia.Tema.NOCTURNO;
        vista.temaCeleste.setSelected(!nocturno);
        vista.temaNocturno.setSelected(nocturno);
        vista.celesteEnUso.setVisibility(nocturno ? View.GONE : View.VISIBLE);
        vista.nocturnoEnUso.setVisibility(nocturno ? View.VISIBLE : View.GONE);
    }
}
