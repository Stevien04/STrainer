package com.apkgym.app;

import android.animation.ValueAnimator;
import android.app.Dialog;
import android.graphics.Bitmap;
import android.graphics.drawable.Animatable;
import android.graphics.drawable.Drawable;
import android.widget.ImageView;
import android.widget.TextView;
import android.view.animation.AnimationUtils;
import android.os.Bundle;
import android.view.View;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.fragment.app.DialogFragment;
import com.apkgym.app.databinding.DialogoTecnicaBinding;
import com.apkgym.app.databinding.PasoTecnicaBinding;
import com.apkgym.domain.Catalogo;
import com.apkgym.domain.GuiaCardio;
import com.apkgym.domain.PerfilEntreno;
import com.apkgym.usecase.ResumenEntreno;
import com.apkgym.domain.Musculo;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/** Cómo es un ejercicio del catálogo: los músculos que trabaja, los pasos y un consejo. */
public class TecnicaDialog extends DialogFragment {
    private static final String NOMBRE = "nombre", USAR = "usar";

    /** @param usar si se abrió desde el catálogo y puede elegirse desde aquí */
    static TecnicaDialog de(Catalogo.Base base, boolean usar) {
        TecnicaDialog d = new TecnicaDialog();
        Bundle args = new Bundle();
        args.putString(NOMBRE, base.nombre());
        args.putBoolean(USAR, usar);
        d.setArguments(args);
        return d;
    }

    @NonNull @Override public Dialog onCreateDialog(@Nullable Bundle estado) {
        Catalogo.Base base = Catalogo.conNombre(requireArguments().getString(NOMBRE)).orElseThrow(IllegalStateException::new);
        DialogoTecnicaBinding vista = DialogoTecnicaBinding.inflate(getLayoutInflater());

        vista.tecnicaTipo.setText(getString(R.string.tecnica_tipo, getString(CatalogoDialog.nombreGrupo(base.grupo())),
                getString(CatalogoDialog.nombreEquipo(base.equipo()))));
        vista.mapa.mostrar(base.principales(), base.secundarios());
        String principales = nombres(base.principales()), secundarios = nombres(base.secundarios());
        vista.tecnicaPrincipal.setText(getString(R.string.trabaja, principales));
        vista.tecnicaSecundario.setText(getString(R.string.tambien, secundarios));
        vista.tecnicaSecundario.setVisibility(base.secundarios().isEmpty() ? View.GONE : View.VISIBLE);
        vista.mapa.setContentDescription(base.secundarios().isEmpty() ? getString(R.string.trabaja, principales)
                : getString(R.string.trabaja, principales) + ". " + getString(R.string.tambien, secundarios));
        for (int i = 0; i < base.pasos().size(); i++) {
            PasoTecnicaBinding paso = PasoTecnicaBinding.inflate(getLayoutInflater(), vista.tecnicaPasos, true);
            paso.pasoNumero.setText(getString(R.string.numero_paso, i + 1));
            paso.pasoTexto.setText(getString(R.string.paso_con_punto, base.pasos().get(i)));
        }
        vista.tecnicaConsejo.setText(base.consejo());
        mostrarFotos(vista, base);
        SimulacionView.Movimiento movimiento = SimulacionView.para(base.nombre());
        mostrarGif(vista, base);
        if (movimiento != null && vista.fotos.getVisibility() != View.VISIBLE && vista.gifCaja.getVisibility() != View.VISIBLE) {
            vista.simulacion.setVisibility(View.VISIBLE);
            vista.simulacion.mostrar(movimiento);
            vista.simulacion.setContentDescription(getString(R.string.simulacion, base.nombre()));
        }
        ResumenEntreno resumen = ((ConResumen) requireParentFragment()).resumen();
        if (resumen != null) GuiaCardio.para(base.nombre(), resumen.perfil()).ifPresent(g -> mostrarGuia(vista, g, resumen.perfil()));

        MaterialAlertDialogBuilder ventana = new MaterialAlertDialogBuilder(requireContext())
                .setTitle(base.nombre())
                .setView(vista.getRoot());
        if (requireArguments().getBoolean(USAR)) {
            ventana.setNegativeButton(R.string.volver_catalogo, null)
                    .setPositiveButton(R.string.usar_ejercicio, (d, w) -> ((RutinaFragment) requireParentFragment()).usarDelCatalogo(base));
        } else {
            ventana.setPositiveButton(R.string.cerrar, null);
        }
        return ventana.create();
    }

    /** La posición inicial y la final se turnan, como un GIF. Tocar la foto la detiene en la otra. */
    private void mostrarFotos(DialogoTecnicaBinding vista, Catalogo.Base base) {
        Bitmap inicio = FotosEjercicio.foto(requireContext(), base.nombre(), 0);
        Bitmap fin = FotosEjercicio.foto(requireContext(), base.nombre(), 1);
        if (inicio == null || fin == null) return;
        vista.fotos.setVisibility(View.VISIBLE);
        vista.fotoInicio.setImageBitmap(inicio);
        vista.fotoFinal.setImageBitmap(fin);
        vista.fotoFinal.setAlpha(0f);
        vista.fotos.setContentDescription(getString(R.string.foto_ejercicio, base.nombre()));
        fotoFinal = vista.fotoFinal;
        // Con las animaciones del sistema apagadas no se mueve sola: se cambia tocando.
        animar = ValueAnimator.areAnimatorsEnabled();
        vista.fotos.setOnClickListener(v -> {
            animar = false;
            fotoFinal.removeCallbacks(turno);
            cambiar();
        });
    }

    @Nullable private View fotoFinal;
    private boolean animar;
    private final Runnable turno = new Runnable() {
        @Override public void run() {
            if (fotoFinal == null || !animar) return;
            cambiar();
            fotoFinal.postDelayed(this, CADA);
        }
    };
    private static final long CADA = 1100;

    private void cambiar() {
        if (fotoFinal == null || !isAdded()) return;
        fotoFinal.animate().cancel();
        fotoFinal.animate().alpha(fotoFinal.getAlpha() > 0.5f ? 0f : 1f).setDuration(220)
                .setInterpolator(AnimationUtils.loadInterpolator(fotoFinal.getContext(), R.anim.salida_suave));
    }

    @Override public void onStart() {
        super.onStart();
        if (fotoFinal != null && animar) fotoFinal.postDelayed(turno, CADA);
    }

    @Override public void onStop() {
        super.onStop();
        if (fotoFinal != null) fotoFinal.removeCallbacks(turno);
    }

    @Override public void onDismiss(@NonNull android.content.DialogInterface dialogo) {
        if (fotoFinal != null) fotoFinal.removeCallbacks(turno);
        fotoFinal = null;
        if (gif != null) {
            gif.removeCallbacks(siguienteEstilo);
            if (gif.getDrawable() instanceof Animatable) ((Animatable) gif.getDrawable()).stop();
        }
        gif = null;
        super.onDismiss(dialogo);
    }

    /** Los GIF de natación; en estilos combinados se turnan cada pocos segundos. */
    private void mostrarGif(DialogoTecnicaBinding vista, Catalogo.Base base) {
        List<GifsNatacion.Gif> gifs = GifsNatacion.de(base.nombre());
        if (gifs.isEmpty() || GifsNatacion.cargar(requireContext(), gifs.get(0)) == null) return;
        vista.gifCaja.setVisibility(View.VISIBLE);
        vista.gif.setContentDescription(getString(R.string.simulacion, base.nombre()));
        gif = vista.gif;
        credito = vista.gifCredito;
        listaGifs = gifs;
        indiceGif = 0;
        ponerGif();
    }

    @Nullable private ImageView gif;
    @Nullable private TextView credito;
    private List<GifsNatacion.Gif> listaGifs = List.of();
    private int indiceGif;
    private static final long CADA_ESTILO = 3200;
    private final Runnable siguienteEstilo = () -> {
        indiceGif = (indiceGif + 1) % listaGifs.size();
        ponerGif();
    };

    private void ponerGif() {
        if (gif == null || credito == null || !isAdded()) return;
        GifsNatacion.Gif actual = listaGifs.get(indiceGif);
        Drawable d = GifsNatacion.cargar(requireContext(), actual);
        gif.setImageDrawable(d);
        // Con las animaciones del sistema apagadas queda en el primer cuadro.
        if (d instanceof Animatable && ValueAnimator.areAnimatorsEnabled()) ((Animatable) d).start();
        credito.setText(getString(R.string.credito_gif, actual.licencia()));
        if (listaGifs.size() > 1 && ValueAnimator.areAnimatorsEnabled()) gif.postDelayed(siguienteEstilo, CADA_ESTILO);
    }

    private void mostrarGuia(DialogoTecnicaBinding vista, GuiaCardio g, PerfilEntreno perfil) {
        vista.guia.setVisibility(View.VISIBLE);
        vista.guiaTitulo.setText(getString(R.string.tu_meta, getString(TextoEntreno.nivel(perfil.nivel())).toLowerCase(Formato.ES)));
        String rapido = minutos(g.ritmoMin()), lento = minutos(g.ritmoMax());
        // El tiempo de referencia es para la distancia más larga recomendada.
        int desde = Math.round(g.segundos(g.metrosMax(), g.ritmoMin()) / 60f), hasta = Math.round(g.segundos(g.metrosMax(), g.ritmoMax()) / 60f);
        if (g.tipo() == GuiaCardio.Tipo.CORRER) {
            vista.guiaDistancia.setText(getString(R.string.meta_distancia_km, Formato.exacto(g.metrosMin() / 1000.0), Formato.exacto(g.metrosMax() / 1000.0)));
            vista.guiaRitmo.setText(getString(R.string.meta_ritmo_km, rapido, lento));
            vista.guiaTiempo.setText(getString(R.string.meta_tiempo_km, Formato.exacto(g.metrosMax() / 1000.0), desde, hasta));
            vista.guiaNota.setText(R.string.meta_correr_nota);
        } else {
            vista.guiaDistancia.setText(getString(R.string.meta_distancia_m, g.metrosMin(), g.metrosMax()));
            vista.guiaRitmo.setText(getString(R.string.meta_ritmo_100, rapido, lento));
            vista.guiaTiempo.setText(getString(R.string.meta_tiempo_m, g.metrosMax(), desde, hasta));
            vista.guiaNota.setText(R.string.meta_nadar_nota);
        }
    }

    /** 345 → «5:45» */
    private static String minutos(int segundos) { return String.format(Formato.ES, "%d:%02d", segundos / 60, segundos % 60); }

    private String nombres(Set<Musculo> musculos) {
        List<String> lista = new ArrayList<>();
        for (Musculo m : musculos) lista.add(getString(nombre(m)));
        return Formato.mayuscula(String.join(", ", lista).toLowerCase(Formato.ES));
    }

    @StringRes static int nombre(Musculo m) {
        switch (m) {
            case PECTORAL: return R.string.m_pectoral;
            case DELTOIDES: return R.string.m_deltoides;
            case BICEPS: return R.string.m_biceps;
            case ANTEBRAZO: return R.string.m_antebrazo;
            case ABDOMINAL: return R.string.m_abdominal;
            case OBLICUOS: return R.string.m_oblicuos;
            case CUADRICEPS: return R.string.m_cuadriceps;
            case TRAPECIO: return R.string.m_trapecio;
            case DORSAL: return R.string.m_dorsal;
            case TRICEPS: return R.string.m_triceps;
            case LUMBAR: return R.string.m_lumbar;
            case GLUTEO: return R.string.m_gluteo;
            case ISQUIOS: return R.string.m_isquios;
            default: return R.string.m_gemelos;
        }
    }
}
