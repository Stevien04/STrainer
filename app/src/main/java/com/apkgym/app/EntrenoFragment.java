package com.apkgym.app;

import java.util.List;
import com.google.android.material.shape.ShapeAppearanceModel;
import com.google.android.material.imageview.ShapeableImageView;
import com.apkgym.domain.Catalogo;
import android.widget.LinearLayout;
import android.widget.ImageView;
import android.os.Bundle;
import android.view.View;
import android.view.animation.AnimationUtils;
import androidx.activity.OnBackPressedCallback;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import com.apkgym.app.databinding.FilaRutinaBinding;
import com.apkgym.app.databinding.FragmentEntrenoBinding;
import com.apkgym.app.databinding.OpcionBinding;
import com.apkgym.domain.PerfilEntreno;
import com.apkgym.domain.PerfilEntreno.Disciplina;
import com.apkgym.domain.PerfilEntreno.Nivel;
import com.apkgym.domain.PerfilEntreno.Objetivo;
import com.apkgym.domain.Rutina;
import com.apkgym.usecase.ResumenEntreno;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Objects;
import java.util.Optional;

/** La pestaña Rutinas: las preguntas iniciales y luego el perfil con las rutinas de la persona. */
public class EntrenoFragment extends Fragment {
    private static final String PASO = "paso", RESPUESTAS = "respuestas", EDITANDO = "editando";
    private static final int PASOS = 5;
    private static final int[] DIAS = {2, 3, 4, 5, 6};

    private FragmentEntrenoBinding vista;
    private EntrenoViewModel modelo;
    @Nullable private ResumenEntreno resumen;
    private CargaPorPartes carga;
    private int paso;
    /** Índice de la opción elegida en cada paso; -1 si falta. */
    private int[] respuestas = {-1, -1, -1, -1, -1};
    private boolean editando;
    private boolean avanzando;

    private final OnBackPressedCallback atras = new OnBackPressedCallback(false) {
        @Override public void handleOnBackPressed() { retroceder(); }
    };

    public EntrenoFragment() { super(R.layout.fragment_entreno); }

    @Override public void onViewCreated(@NonNull View raiz, @Nullable Bundle estado) {
        vista = FragmentEntrenoBinding.bind(raiz);
        modelo = new ViewModelProvider(requireActivity()).get(EntrenoViewModel.class);
        if (estado != null) {
            paso = estado.getInt(PASO);
            respuestas = estado.getIntArray(RESPUESTAS);
            editando = estado.getBoolean(EDITANDO);
        }
        requireActivity().getOnBackPressedDispatcher().addCallback(getViewLifecycleOwner(), atras);
        vista.pasoAtras.setOnClickListener(v -> retroceder());
        vista.tarjetaPerfil.setOnClickListener(v -> editarPerfil());
        vista.nuevaRutina.setOnClickListener(v -> ((MainActivity) requireActivity()).abrirRutina(0));
        vista.tarjetaCatalogo.setOnClickListener(v -> ((MainActivity) requireActivity()).abrirCatalogo(false));
        vista.catalogoBuscar.setOnClickListener(v -> ((MainActivity) requireActivity()).abrirCatalogo(true));
        carga = new CargaPorPartes(vista.entrenoCarga, vista.entrenoContenido);

        modelo.resumen().observe(getViewLifecycleOwner(), r -> {
            ResumenEntreno nuevo = r.orElse(null);
            if (carga.lista() && !editando && Objects.equals(nuevo, resumen)) return; // nada cambió
            resumen = nuevo;
            mostrar();
        });
        modelo.cargar();
    }

    @Override public void onSaveInstanceState(@NonNull Bundle estado) {
        super.onSaveInstanceState(estado);
        estado.putInt(PASO, paso);
        estado.putIntArray(RESPUESTAS, respuestas);
        estado.putBoolean(EDITANDO, editando);
    }

    /** Cuántos hay y cuatro fotos de muestra, de los grupos más distintos. */
    private void mostrarCatalogo() {
        List<Catalogo.Base> todos = Catalogo.todos();
        int conFoto = 0;
        for (Catalogo.Base b : todos) if (Miniaturas.tiene(b.nombre())) conFoto++;
        vista.catalogoCuenta.setText(getString(R.string.catalogo_cuenta, todos.size(), conFoto));
        vista.catalogoFotos.removeAllViews();
        int espacio = getResources().getDimensionPixelSize(R.dimen.separacion_fotos);
        String[] muestra = {"Press banca", "Sentadilla", "Dominadas", "Crol"};
        for (int i = 0; i < muestra.length; i++) {
            ShapeableImageView foto = new ShapeableImageView(requireContext());
            foto.setShapeAppearanceModel(ShapeAppearanceModel.builder(requireContext(), R.style.Miniatura, 0).build());
            foto.setScaleType(ImageView.ScaleType.CENTER_CROP);
            foto.setBackgroundResource(R.drawable.fondo_miniatura);
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1);
            if (i > 0) p.setMarginStart(espacio);
            vista.catalogoFotos.addView(foto, p);
            Miniaturas.cargar(requireContext(), muestra[i], foto);
        }
    }

    @Override public void onDestroyView() {
        super.onDestroyView();
        carga.cancelar();
        vista = null;
    }

    private boolean preguntando() { return resumen == null || editando; }

    private void mostrar() {
        boolean preguntas = preguntando();
        vista.preguntas.setVisibility(preguntas ? View.VISIBLE : View.GONE);
        vista.conPerfil.setVisibility(preguntas ? View.GONE : View.VISIBLE);
        if (preguntas) mostrarPaso(0);
        else if (carga.lista()) mostrarPerfil(resumen);
        else cargarPorPartes(resumen);
        actualizarAtras();
    }

    /* ---------- Preguntas ---------- */

    private void editarPerfil() {
        PerfilEntreno p = resumen.perfil();
        respuestas = new int[]{p.disciplina().ordinal(), p.nivel().ordinal(),
                Arrays.binarySearch(DIAS, p.diasPorSemana()), p.objetivo().ordinal(),
                Math.max(0, Arrays.binarySearch(PerfilEntreno.MINUTOS, p.minutos()))};
        editando = true;
        paso = 0;
        mostrar();
        vista.getRoot().scrollTo(0, 0);
    }

    /** @param direccion 1 si avanza, -1 si retrocede, 0 sin animación */
    private void mostrarPaso(int direccion) {
        vista.paso.setText(getString(R.string.paso, paso + 1, PASOS));
        vista.pasoBarra.setProgressCompat(paso + 1, direccion != 0);
        vista.pasoAtras.setVisibility(paso > 0 || editando ? View.VISIBLE : View.INVISIBLE);

        int[][] opciones;
        @StringRes int pregunta, nota;
        switch (paso) {
            case 0:
                pregunta = R.string.p_disciplina; nota = R.string.p_disciplina_nota;
                opciones = new int[][]{{R.string.gym, R.string.gym_nota}, {R.string.calistenia, R.string.calistenia_nota},
                        {R.string.natacion, R.string.natacion_nota}, {R.string.hibrido, R.string.hibrido_nota}};
                break;
            case 1:
                pregunta = R.string.p_nivel; nota = R.string.p_nivel_nota;
                opciones = new int[][]{{R.string.principiante, R.string.principiante_nota},
                        {R.string.intermedio, R.string.intermedio_nota}, {R.string.avanzado, R.string.avanzado_nota}};
                break;
            case 2:
                pregunta = R.string.p_dias; nota = R.string.p_dias_nota;
                opciones = new int[][]{{0, R.string.dias_2_nota}, {0, R.string.dias_3_nota}, {0, R.string.dias_4_nota},
                        {0, R.string.dias_5_nota}, {0, R.string.dias_6_nota}};
                break;
            case 3:
                pregunta = R.string.p_objetivo; nota = R.string.p_objetivo_nota;
                opciones = new int[][]{{R.string.bajar_grasa, R.string.bajar_grasa_nota},
                        {R.string.ganar_musculo, R.string.ganar_musculo_nota}, {R.string.fuerza, R.string.fuerza_nota},
                        {R.string.resistencia, R.string.resistencia_nota}};
                break;
            default:
                pregunta = R.string.p_minutos; nota = R.string.p_minutos_nota;
                opciones = new int[][]{{0, R.string.minutos_30_nota}, {0, R.string.minutos_45_nota},
                        {0, R.string.minutos_60_nota}, {0, R.string.minutos_90_nota}};
        }
        vista.pregunta.setText(pregunta);
        vista.preguntaNota.setText(nota);
        vista.opciones.removeAllViews();
        for (int i = 0; i < opciones.length; i++) {
            OpcionBinding o = OpcionBinding.inflate(getLayoutInflater(), vista.opciones, true);
            o.opcionTitulo.setText(paso == 2 ? getString(R.string.dias_n, DIAS[i])
                    : paso == 4 ? getString(R.string.minutos_n, PerfilEntreno.MINUTOS[i]) : getString(opciones[i][0]));
            o.opcionDetalle.setText(opciones[i][1]);
            o.getRoot().setSelected(respuestas[paso] == i);
            int elegida = i;
            o.getRoot().setOnClickListener(v -> elegir(elegida));
        }
        if (direccion != 0) entrar(direccion);
    }

    /** El contenido llega desde el lado hacia el que se avanza. */
    private void entrar(int direccion) {
        View contenido = vista.pasoContenido;
        contenido.animate().cancel();
        contenido.setAlpha(0);
        contenido.setTranslationX(direccion * 24 * getResources().getDisplayMetrics().density);
        contenido.animate().alpha(1).translationX(0).setDuration(220)
                .setInterpolator(AnimationUtils.loadInterpolator(requireContext(), R.anim.salida_suave));
    }

    private void elegir(int opcion) {
        if (avanzando) return;
        respuestas[paso] = opcion;
        for (int i = 0; i < vista.opciones.getChildCount(); i++) vista.opciones.getChildAt(i).setSelected(i == opcion);
        avanzando = true;
        // Un instante para ver la opción marcada antes de pasar a la siguiente pregunta.
        vista.opciones.postDelayed(() -> {
            avanzando = false;
            if (vista == null) return;
            if (paso < PASOS - 1) {
                paso++;
                mostrarPaso(1);
                actualizarAtras();
            } else {
                terminar();
            }
        }, 160);
    }

    private void terminar() {
        PerfilEntreno perfil = new PerfilEntreno(Disciplina.values()[respuestas[0]], Nivel.values()[respuestas[1]],
                DIAS[respuestas[2]], Objetivo.values()[respuestas[3]], PerfilEntreno.MINUTOS[respuestas[4]]);
        modelo.guardarPerfil(perfil, () -> {
            editando = false;
            paso = 0;
            if (vista == null) return;
            mostrar();
            vista.getRoot().scrollTo(0, 0);
        });
    }

    private void retroceder() {
        if (paso > 0) {
            paso--;
            mostrarPaso(-1);
        } else if (editando) {
            editando = false;
            mostrar();
        }
        actualizarAtras();
    }

    private void actualizarAtras() { atras.setEnabled(preguntando() && (paso > 0 || editando)); }

    /* ---------- Perfil y rutinas ---------- */

    /** La primera vez se arma con la barra de carga. */
    private void cargarPorPartes(ResumenEntreno r) {
        List<Runnable> pasos = new ArrayList<>();
        pasos.add(() -> {
            vista.listaRutinas.removeAllViews();
            mostrarCabecera(r);
        });
        for (Rutina rutina : r.rutinas()) pasos.add(() -> mostrarRutina(r, rutina));
        pasos.add(this::mostrarCatalogo);
        carga.empezar(pasos);
    }

    private void mostrarPerfil(ResumenEntreno r) {
        mostrarCabecera(r);
        vista.listaRutinas.removeAllViews();
        for (Rutina rutina : r.rutinas()) mostrarRutina(r, rutina);
    }

    private void mostrarCabecera(ResumenEntreno r) {
        vista.perfilDisciplina.setText(TextoEntreno.disciplina(r.perfil().disciplina()));
        vista.perfilDetalle.setText(TextoEntreno.perfil(requireContext(), r.perfil()));

        mostrarHoy(r);
        int conDia = 0;
        for (Rutina rutina : r.rutinas()) conDia += rutina.dias().size();
        vista.nuevaNota.setText(r.rutinas().isEmpty() ? getString(R.string.nueva_nota_vacia)
                : getString(R.string.nueva_nota, conDia, r.perfil().diasPorSemana()));
    }

    private void mostrarRutina(ResumenEntreno r, Rutina rutina) {
        FilaRutinaBinding fila = FilaRutinaBinding.inflate(getLayoutInflater(), vista.listaRutinas, true);
        fila.rutinaNombre.setText(rutina.nombre());
        fila.rutinaDias.setText(getResources().getQuantityString(R.plurals.ejercicios_rutina, rutina.ejercicios().size(),
                rutina.ejercicios().size(), TextoEntreno.dias(requireContext(), rutina)));
        fila.rutinaZonas.setText(TextoEntreno.zonasYDuracion(requireContext(), rutina));
        fila.rutinaHoy.setVisibility(r.hoy().filter(h -> h.id() == rutina.id()).isPresent() ? View.VISIBLE : View.GONE);
        fila.getRoot().setOnClickListener(v -> ((MainActivity) requireActivity()).abrirRutina(rutina.id()));
    }

    private void mostrarHoy(ResumenEntreno r) {
        vista.tarjetaHoy.setVisibility(r.hoy().isPresent() ? View.VISIBLE : View.GONE);
        if (r.hoy().isEmpty()) return;
        Rutina rutina = r.hoy().get();
        boolean hecho = r.hechaHoy().isPresent();
        vista.hoyNombre.setText(rutina.nombre());
        int n = rutina.ejercicios().size();
        vista.hoyDetalle.setText(hecho ? getString(R.string.hecho_detalle, Formato.duracion(r.hechaHoy().get().minutos()))
                : getResources().getQuantityString(R.plurals.ejercicios_hoy, n, n, Formato.duracion(r.minutosHoy())));
        vista.marcarHecho.setText(hecho ? R.string.deshacer : R.string.marcar_hecho);
        vista.marcarHecho.setIconResource(hecho ? 0 : R.drawable.ic_hecho);
        vista.marcarHecho.setBackgroundTintList(android.content.res.ColorStateList.valueOf(
                androidx.core.content.ContextCompat.getColor(requireContext(), hecho ? R.color.pista : R.color.cian_profundo)));
        vista.marcarHecho.setTextColor(androidx.core.content.ContextCompat.getColor(requireContext(), hecho ? R.color.cian_profundo : R.color.sobre_principal));
        vista.marcarHecho.setOnClickListener(v -> {
            if (hecho) modelo.deshacerHecho();
            else if (getChildFragmentManager().findFragmentByTag("hecho") == null)
                HechoDialog.con(r.minutosHoy()).show(getChildFragmentManager(), "hecho");
        });
    }

    static Optional<Rutina> buscar(@Nullable ResumenEntreno r, long id) {
        return r == null ? Optional.empty() : r.rutinas().stream().filter(x -> x.id() == id).findFirst();
    }
}
