package com.apkgym.app;

import android.content.res.ColorStateList;
import android.os.Bundle;
import android.os.SystemClock;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.AnimationUtils;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.activity.OnBackPressedCallback;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import com.apkgym.app.databinding.EscenaEjercicioBinding;
import com.apkgym.app.databinding.FilaGuiaBinding;
import com.apkgym.app.databinding.FragmentBienvenidaBinding;
import com.apkgym.domain.Altura;
import com.apkgym.domain.PerfilEntreno;
import com.apkgym.domain.PerfilNutricion;
import com.apkgym.domain.RegistroPeso;
import com.apkgym.usecase.ErrorPeso;
import com.apkgym.usecase.ErrorUsuario;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import java.util.ArrayList;
import java.util.Optional;
import java.util.Set;

/** La primera vez: una escena por tema. Cada una se guarda al continuar, y todas se pueden omitir. */
public class BienvenidaFragment extends Fragment {
    private static final int INICIO = 0, DATOS = 1, CUERPO = 2, EJERCICIO = 3, OBJETIVO = 4, RITMO = 5, GUIA = 6;
    private static final int[] DIAS = {2, 3, 4, 5, 6};
    /** Lugares en respuestas. */
    private static final int DISCIPLINA = 0, META = 1, NIVEL = 2, CUANTOS = 3, TIEMPO = 4;
    private static final String PASO = "paso", RESPUESTAS = "respuestas", RECORRIDO = "recorrido";

    private FragmentBienvenidaBinding vista;
    private UsuarioViewModel usuario;
    private PesoViewModel peso;
    private EntrenoViewModel entreno;
    private int paso;
    private int[] respuestas = {-1, -1, -1, -1, -1};
    /** Las escenas ya vistas, para volver por el mismo camino. */
    private ArrayList<Integer> recorrido = new ArrayList<>();
    private boolean guardando;
    /** Cuándo apareció la escena actual. */
    private long llegada;

    private final OnBackPressedCallback atras = new OnBackPressedCallback(false) {
        @Override public void handleOnBackPressed() { retroceder(); }
    };

    public BienvenidaFragment() { super(R.layout.fragment_bienvenida); }

    @Override public void onViewCreated(@NonNull View raiz, @Nullable Bundle estado) {
        vista = FragmentBienvenidaBinding.bind(raiz);
        ViewModelProvider modelos = new ViewModelProvider(requireActivity());
        usuario = modelos.get(UsuarioViewModel.class);
        peso = modelos.get(PesoViewModel.class);
        entreno = modelos.get(EntrenoViewModel.class);
        usuario.cargar();
        if (estado != null) {
            paso = estado.getInt(PASO);
            respuestas = estado.getIntArray(RESPUESTAS);
            recorrido = estado.getIntegerArrayList(RECORRIDO);
        }
        requireActivity().getOnBackPressedDispatcher().addCallback(getViewLifecycleOwner(), atras);
        vista.escenaAtras.setOnClickListener(v -> retroceder());
        vista.omitirTodo.setOnClickListener(v -> ((MainActivity) requireActivity()).terminarBienvenida(true));
        vista.continuar.setOnClickListener(v -> continuar());
        vista.corredor.mostrar(SimulacionView.Movimiento.CORRER);
        ViewCompat.setOnApplyWindowInsetsListener(raiz, (v, insets) -> {
            // Con el teclado abierto el dibujo cede sitio a los campos.
            alturaHeroe(insets.isVisible(WindowInsetsCompat.Type.ime()));
            return insets;
        });
        ponerEjercicios();
        ponerGuia();
        mostrar(0);
        if (estado == null) presentar();
    }

    /** Los campos ya recuperaron su texto: a partir de aquí cada cambio se nota en el dibujo. */
    @Override public void onViewStateRestored(@Nullable Bundle estado) {
        super.onViewStateRestored(estado);
        vista.bNombre.addTextChangedListener(Escucha.alCambiar(() -> { vista.bCampoNombre.setError(null); alEscribir(); }));
        vista.bEdad.addTextChangedListener(Escucha.alCambiar(() -> { vista.bCampoEdad.setError(null); alEscribir(); }));
        vista.bSexo.addOnButtonCheckedListener((g, id, marcado) -> { vista.bSexoError.setVisibility(View.GONE); alEscribir(); });
        vista.bPeso.addTextChangedListener(Escucha.alCambiar(() -> { vista.bCampoPeso.setError(null); alEscribir(); }));
        vista.bAltura.addTextChangedListener(Escucha.alCambiar(() -> { vista.bCampoAltura.setError(null); alEscribir(); }));
        vista.bMeta.addTextChangedListener(Escucha.alCambiar(() -> { vista.bCampoMeta.setError(null); alEscribir(); }));
        alEscribir();
    }

    @Override public void onSaveInstanceState(@NonNull Bundle estado) {
        super.onSaveInstanceState(estado);
        estado.putInt(PASO, paso);
        estado.putIntArray(RESPUESTAS, respuestas);
        estado.putIntegerArrayList(RECORRIDO, recorrido);
    }

    @Override public void onDestroyView() {
        super.onDestroyView();
        vista = null;
    }

    /* ---------- Escenas ---------- */

    /** @param direccion 1 si avanza, -1 si retrocede, 0 sin animación */
    private void mostrar(int direccion) {
        boolean plan = paso == OBJETIVO || paso == RITMO;
        ver(vista.pasoDatos, paso == DATOS);
        ver(vista.pasoCuerpo, paso == CUERPO);
        ver(vista.pasoEjercicio, paso == EJERCICIO);
        ver(vista.pasoPlan, plan);
        ver(vista.pasoGuia, paso == GUIA);
        ver(vista.heroe, paso != EJERCICIO);
        ver(vista.corredor, paso == INICIO);
        vista.escenaAtras.setVisibility(paso == INICIO ? View.INVISIBLE : View.VISIBLE);
        vista.escenaBarra.setVisibility(paso == INICIO ? View.INVISIBLE : View.VISIBLE);
        vista.escenaBarra.setProgressCompat(paso, direccion != 0);
        vista.omitirTodo.setVisibility(paso == GUIA ? View.INVISIBLE : View.VISIBLE);
        alturaHeroe(false);

        EscenaView.Escena[] dibujos = {EscenaView.Escena.CORRER, EscenaView.Escena.SALUDO, EscenaView.Escena.BALANZA, null,
                EscenaView.Escena.MONTANA, EscenaView.Escena.SEMANA, EscenaView.Escena.LISTO};
        if (dibujos[paso] != null) vista.escena.mostrar(dibujos[paso]);
        int[] titulos = {R.string.b_inicio, R.string.b_datos, R.string.b_cuerpo, R.string.p_disciplina, R.string.b_objetivo, R.string.b_ritmo, R.string.b_guia};
        int[] notas = {R.string.b_inicio_nota, R.string.b_datos_nota, R.string.b_cuerpo_nota, R.string.p_disciplina_nota,
                R.string.b_objetivo_nota, R.string.b_ritmo_nota, R.string.b_guia_nota};
        String nombre = texto(vista.bNombre);
        vista.escenaTitulo.setText(paso == GUIA && !nombre.isEmpty() ? getString(R.string.b_guia_nombre, nombre) : getString(titulos[paso]));
        vista.escenaNota.setText(notas[paso]);

        if (paso == OBJETIVO) {
            chips(vista.plan1, vista.planTitulo1, R.string.p_objetivo, META, getString(R.string.bajar_grasa), getString(R.string.ganar_musculo),
                    getString(R.string.fuerza), getString(R.string.resistencia));
            chips(vista.plan2, vista.planTitulo2, R.string.p_nivel, NIVEL, getString(R.string.principiante), getString(R.string.intermedio), getString(R.string.avanzado));
        } else if (paso == RITMO) {
            String[] dias = new String[DIAS.length], minutos = new String[PerfilEntreno.MINUTOS.length];
            for (int i = 0; i < dias.length; i++) dias[i] = getString(R.string.dias_n, DIAS[i]);
            for (int i = 0; i < minutos.length; i++) minutos[i] = getString(R.string.min_n, PerfilEntreno.MINUTOS[i]);
            chips(vista.plan1, vista.planTitulo1, R.string.p_dias, CUANTOS, dias);
            chips(vista.plan2, vista.planTitulo2, R.string.p_minutos, TIEMPO, minutos);
        }
        alElegir();
        vista.escenaScroll.scrollTo(0, 0);
        atras.setEnabled(paso != INICIO);
        if (direccion != 0) entrar(direccion);
    }

    private static void ver(View v, boolean visible) { v.setVisibility(visible ? View.VISIBLE : View.GONE); }

    private void alturaHeroe(boolean teclado) {
        if (vista == null) return;
        int alto = Math.round((teclado ? 120 : paso == INICIO ? 330 : paso == GUIA ? 170 : 230) * getResources().getDisplayMetrics().density);
        ViewGroup.LayoutParams p = vista.heroe.getLayoutParams();
        if (p.height == alto) return;
        p.height = alto;
        vista.heroe.setLayoutParams(p);
    }

    /** El texto llega desde el lado hacia el que se avanza; el dibujo solo aparece. */
    private void entrar(int direccion) {
        float dp = getResources().getDisplayMetrics().density;
        aparecer(vista.heroe, 0, 0, 0, 320);
        aparecer(vista.escenaContenido, direccion * 32 * dp, 0, 0, 260);
    }

    /** La primera escena se presenta por orden: dibujo, título, nota y botón. */
    private void presentar() {
        float dp = getResources().getDisplayMetrics().density;
        aparecer(vista.heroe, 0, 24 * dp, 0, 600);
        aparecer(vista.escenaTitulo, 0, 16 * dp, 160, 500);
        aparecer(vista.escenaNota, 0, 12 * dp, 260, 500);
        aparecer(vista.continuar, 0, 8 * dp, 340, 450);
    }

    private void aparecer(View v, float desdeX, float desdeY, long espera, long duracion) {
        v.animate().cancel();
        v.setAlpha(0);
        v.setTranslationX(desdeX);
        v.setTranslationY(desdeY);
        v.animate().alpha(1).translationX(0).translationY(0).setStartDelay(espera).setDuration(duracion)
                .setInterpolator(AnimationUtils.loadInterpolator(requireContext(), R.anim.salida_suave));
    }

    private void ponerEjercicios() {
        int[][] textos = {{R.string.gym, R.string.gym_nota}, {R.string.calistenia, R.string.calistenia_nota},
                {R.string.natacion, R.string.natacion_nota}, {R.string.hibrido, R.string.hibrido_nota}};
        String[] fotos = {"Press banca", "Dominadas", "Crol", "Cinta de correr"};
        int espacio = getResources().getDimensionPixelSize(R.dimen.separacion_fotos);
        LinearLayout fila = null;
        for (int i = 0; i < textos.length; i++) {
            if (i % 2 == 0) {
                fila = new LinearLayout(requireContext());
                LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                p.topMargin = espacio;
                vista.pasoEjercicio.addView(fila, p);
            }
            EscenaEjercicioBinding e = EscenaEjercicioBinding.inflate(getLayoutInflater(), fila, true);
            if (i % 2 == 1) ((LinearLayout.LayoutParams) e.getRoot().getLayoutParams()).setMarginStart(espacio);
            e.ejercicioTitulo.setText(textos[i][0]);
            e.ejercicioNota.setText(textos[i][1]);
            Miniaturas.cargar(requireContext(), fotos[i], e.ejercicioFoto);
            int elegida = i;
            e.getRoot().setOnClickListener(v -> {
                respuestas[DISCIPLINA] = respuestas[DISCIPLINA] == elegida ? -1 : elegida;
                alElegir();
            });
        }
    }

    private void ponerGuia() {
        int[][] partes = {{R.drawable.ic_inicio, R.string.nav_inicio, R.string.guia_inicio}, {R.drawable.ic_rutinas, R.string.nav_rutinas, R.string.guia_rutinas},
                {R.drawable.ic_comida, R.string.nav_comida, R.string.guia_comida}, {R.drawable.ic_progreso, R.string.nav_progreso, R.string.guia_progreso}};
        for (int[] parte : partes) {
            FilaGuiaBinding f = FilaGuiaBinding.inflate(getLayoutInflater(), vista.pasoGuia, true);
            f.guiaIcono.setImageResource(parte[0]);
            f.guiaNombre.setText(parte[1]);
            f.guiaDetalle.setText(parte[2]);
        }
    }

    private void chips(ChipGroup grupo, TextView titulo, @StringRes int pregunta, int respuesta, String... nombres) {
        titulo.setText(pregunta);
        grupo.setOnCheckedStateChangeListener(null);
        grupo.removeAllViews();
        for (int i = 0; i < nombres.length; i++) {
            Chip chip = (Chip) getLayoutInflater().inflate(R.layout.chip_grupo, grupo, false);
            chip.setId(View.generateViewId());
            chip.setText(nombres[i]);
            chip.setTag(i);
            chip.setSaveEnabled(false); // la elección se guarda en respuestas
            grupo.addView(chip);
            if (i == respuestas[respuesta]) chip.setChecked(true);
        }
        grupo.setOnCheckedStateChangeListener((g, ids) -> {
            respuestas[respuesta] = ids.isEmpty() ? -1 : (int) g.findViewById(ids.get(0)).getTag();
            alElegir();
        });
    }

    /* ---------- El dibujo y el botón siguen a la persona ---------- */

    private void alEscribir() {
        String nombre = texto(vista.bNombre);
        vista.escena.letras(nombre.isEmpty() ? "" : nombre.substring(0, nombre.offsetByCodePoints(0, 1)).toUpperCase(Formato.ES));
        double kg = Formato.numero(vista.bPeso.getText()), metros = Formato.metros(vista.bAltura.getText());
        vista.escena.peso(RegistroPeso.esValido(kg) ? kg : Double.NaN);
        vista.bCampoMeta.setPlaceholderText(RegistroPeso.esValido(kg) && Altura.esValida(metros)
                ? Formato.corto(new Altura(metros).metaSugerida(kg)) : getString(R.string.ejemplo_meta));
        ponerBoton();
    }

    private void alElegir() {
        for (int i = 0; i < 4; i++) ((ViewGroup) vista.pasoEjercicio.getChildAt(i / 2)).getChildAt(i % 2).setSelected(respuestas[DISCIPLINA] == i);
        float cima = 0.06f + (respuestas[META] >= 0 ? 0.14f : 0) + (respuestas[NIVEL] >= 0 ? 0.1f + 0.25f * respuestas[NIVEL] : 0);
        vista.escena.cima(cima);
        vista.escena.semana(respuestas[CUANTOS] < 0 ? 0 : DIAS[respuestas[CUANTOS]], respuestas[TIEMPO] < 0 ? 0 : PerfilEntreno.MINUTOS[respuestas[TIEMPO]]);
        ponerBoton();
    }

    private void ponerBoton() {
        // Omitir se ve más apagado que avanzar.
        vista.continuar.setBackgroundTintList(ColorStateList.valueOf(requireContext().getColor(vacia() ? R.color.nav_activo : R.color.cian_profundo)));
        vista.continuar.setTextColor(requireContext().getColor(vacia() ? R.color.tinta : R.color.sobre_principal));
        vista.continuar.setText(paso == INICIO ? R.string.b_empezar : paso == GUIA ? R.string.b_entrar : vacia() ? R.string.omitir_paso : R.string.continuar);
    }

    /** No hay nada que guardar en esta escena: continuar es omitirla. */
    private boolean vacia() {
        switch (paso) {
            case DATOS: return texto(vista.bNombre).isEmpty() && texto(vista.bEdad).isEmpty() && vista.bSexo.getCheckedButtonId() == View.NO_ID;
            case CUERPO: return texto(vista.bPeso).isEmpty() && texto(vista.bAltura).isEmpty() && texto(vista.bMeta).isEmpty();
            case EJERCICIO: return respuestas[DISCIPLINA] < 0;
            case OBJETIVO: return respuestas[META] < 0 || respuestas[NIVEL] < 0;
            case RITMO: return respuestas[CUANTOS] < 0 || respuestas[TIEMPO] < 0;
            default: return false;
        }
    }

    /* ---------- Avanzar y guardar ---------- */

    private void continuar() {
        // Un doble toque no debe saltarse la escena que acaba de llegar.
        if (guardando || SystemClock.uptimeMillis() - llegada < 400) return;
        // Sin disciplina, objetivo o nivel no hay plan que completar; Rutinas lo volverá a preguntar.
        if (vacia()) ir(paso >= EJERCICIO ? GUIA : paso + 1);
        else if (paso == DATOS) guardarDatos();
        else if (paso == CUERPO) guardarCuerpo();
        else if (paso == RITMO) guardarPlan();
        else if (paso == GUIA) ((MainActivity) requireActivity()).terminarBienvenida(false);
        else ir(paso + 1);
    }

    private void ir(int siguiente) {
        View foco = vista.getRoot().findFocus();
        if (foco != null) {
            foco.clearFocus();
            requireContext().getSystemService(android.view.inputmethod.InputMethodManager.class).hideSoftInputFromWindow(foco.getWindowToken(), 0);
        }
        recorrido.add(paso);
        paso = siguiente;
        llegada = SystemClock.uptimeMillis();
        mostrar(1);
    }

    private void retroceder() {
        if (guardando || recorrido.isEmpty()) return;
        paso = recorrido.remove(recorrido.size() - 1);
        mostrar(-1);
    }

    private void guardarDatos() {
        guardando = true;
        int sexo = vista.bSexo.getCheckedButtonId();
        Optional<Double> altura = usuario.datos().getValue() == null ? Optional.empty() : usuario.datos().getValue().altura().map(Altura::metros);
        usuario.guardar(texto(vista.bNombre), "", "", "", altura,
                sexo == View.NO_ID ? Optional.empty() : Optional.of(sexo == R.id.b_hombre ? PerfilNutricion.Sexo.HOMBRE : PerfilNutricion.Sexo.MUJER),
                texto(vista.bEdad).isEmpty() ? Optional.empty() : Optional.of(Integer.parseInt(texto(vista.bEdad))), this::alGuardarDatos);
    }

    private void alGuardarDatos(Set<ErrorUsuario> errores) {
        guardando = false;
        if (vista == null) return;
        if (errores.isEmpty()) {
            ir(CUERPO);
            return;
        }
        vista.bCampoNombre.setError(errores.contains(ErrorUsuario.NOMBRE_INVALIDO) ? getString(R.string.error_nombre) : null);
        vista.bCampoEdad.setError(errores.contains(ErrorUsuario.EDAD_INVALIDA) ? getString(R.string.edad_error) : null);
        vista.bSexoError.setVisibility(errores.contains(ErrorUsuario.SEXO_FALTA) ? View.VISIBLE : View.GONE);
    }

    private void guardarCuerpo() {
        double kg = Formato.numero(vista.bPeso.getText()), metros = Formato.metros(vista.bAltura.getText());
        double meta = !texto(vista.bMeta).isEmpty() ? Formato.numero(vista.bMeta.getText())
                : RegistroPeso.esValido(kg) && Altura.esValida(metros) ? new Altura(metros).metaSugerida(kg) : Double.NaN;
        guardando = true;
        peso.guardarInicial(kg, metros, meta, errores -> alGuardarCuerpo(errores, metros));
    }

    private void alGuardarCuerpo(Set<ErrorPeso> errores, double metros) {
        guardando = false;
        if (vista == null) return;
        if (errores.isEmpty()) {
            usuario.cargar();
            ir(EJERCICIO);
            return;
        }
        int mensaje = MensajePeso.de(errores);
        vista.bCampoPeso.setError(mensaje == 0 ? null : getString(mensaje));
        vista.bCampoAltura.setError(errores.contains(ErrorPeso.ALTURA_INVALIDA) ? getString(R.string.error_altura) : null);
        if (texto(vista.bMeta).isEmpty()) return;
        vista.bCampoMeta.setError(errores.contains(ErrorPeso.META_INVALIDA) ? getString(R.string.error_peso)
                : errores.contains(ErrorPeso.META_DEMASIADO_BAJA) ? getString(R.string.error_meta_baja, Formato.decimal(new Altura(metros).rangoIndicado().minimo()))
                : errores.contains(ErrorPeso.META_DEMASIADO_ALTA) ? getString(R.string.error_meta_alta,
                        Formato.decimal(new Altura(metros).pesoParaImc(com.apkgym.domain.Perfil.IMC_MAXIMO_AL_SUBIR))) : null);
    }

    private void guardarPlan() {
        guardando = true;
        entreno.guardarPerfil(new PerfilEntreno(PerfilEntreno.Disciplina.values()[respuestas[DISCIPLINA]], PerfilEntreno.Nivel.values()[respuestas[NIVEL]],
                DIAS[respuestas[CUANTOS]], PerfilEntreno.Objetivo.values()[respuestas[META]], PerfilEntreno.MINUTOS[respuestas[TIEMPO]]), () -> {
            guardando = false;
            if (vista != null) ir(GUIA);
        });
    }

    private static String texto(TextView campo) { return campo.getText().toString().trim(); }
}
