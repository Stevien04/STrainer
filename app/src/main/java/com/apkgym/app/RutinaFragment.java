package com.apkgym.app;

import android.os.Bundle;
import android.view.View;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import com.apkgym.app.databinding.FilaCatalogoBinding;
import com.apkgym.app.databinding.FilaZonaBinding;
import com.apkgym.app.databinding.FragmentRutinaBinding;
import com.apkgym.domain.Catalogo;
import com.apkgym.domain.Ejercicio;
import com.apkgym.domain.Rutina;
import com.apkgym.domain.Zona;
import com.apkgym.usecase.ErrorEntreno;
import com.apkgym.usecase.ResumenEntreno;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import java.time.DayOfWeek;
import java.util.EnumSet;
import java.util.Set;

/** Crea o edita una rutina: nombre, días y ejercicios. */
public class RutinaFragment extends Fragment implements ConResumen {
    private static final String ID = "id";
    private static final String EJERCICIO = "ejercicio", CATALOGO = "catalogo", TECNICA = "tecnica";
    private static final int[] DIAS = {R.id.dia_1, R.id.dia_2, R.id.dia_3, R.id.dia_4, R.id.dia_5, R.id.dia_6, R.id.dia_7};

    private FragmentRutinaBinding vista;
    private EntrenoViewModel entreno;
    private RutinaViewModel borrador;
    @Nullable private ResumenEntreno resumen;
    private long id;
    private CamposDuracion duracion;

    public RutinaFragment() { super(R.layout.fragment_rutina); }

    static RutinaFragment para(long id) {
        RutinaFragment f = new RutinaFragment();
        Bundle args = new Bundle();
        args.putLong(ID, id);
        f.setArguments(args);
        return f;
    }

    @Override public void onViewCreated(@NonNull View raiz, @Nullable Bundle estado) {
        vista = FragmentRutinaBinding.bind(raiz);
        entreno = new ViewModelProvider(requireActivity()).get(EntrenoViewModel.class);
        borrador = new ViewModelProvider(this).get(RutinaViewModel.class);
        id = requireArguments().getLong(ID);

        vista.titulo.setText(id == 0 ? R.string.nueva_rutina : R.string.editar_rutina);
        vista.borrarRutina.setVisibility(id == 0 ? View.GONE : View.VISIBLE);
        vista.volver.setOnClickListener(v -> requireActivity().getOnBackPressedDispatcher().onBackPressed());
        vista.nombre.addTextChangedListener(Escucha.alCambiar(() -> vista.campoNombre.setError(null)));
        vista.dias.addOnButtonCheckedListener((g, b, marcado) -> mostrarDias());
        duracion = new CamposDuracion(vista.duracion, getString(R.string.duracion_opcional));
        vista.agregarEjercicio.setOnClickListener(v -> abrirCatalogo());
        vista.guardarRutina.setOnClickListener(v -> guardar());
        vista.borrarRutina.setOnClickListener(v -> confirmarBorrado());
        getChildFragmentManager().setFragmentResultListener(EjercicioDialog.RESULTADO, getViewLifecycleOwner(), (k, b) -> mostrarEjercicios());

        entreno.resumen().observe(getViewLifecycleOwner(), r -> {
            resumen = r.orElse(null);
            if (!borrador.cargada && resumen != null) {
                borrador.cargada = true;
                EntrenoFragment.buscar(resumen, id).ifPresent(this::cargar);
            }
            mostrarDias();
            mostrarEjercicios();
        });
    }

    @Override public void onDestroyView() {
        super.onDestroyView();
        vista = null;
    }

    private void cargar(Rutina r) {
        vista.nombre.setText(r.nombre());
        for (DayOfWeek d : r.dias()) vista.dias.check(DIAS[d.getValue() - 1]);
        r.minutos().ifPresent(duracion::poner);
        borrador.ejercicios.clear();
        borrador.ejercicios.addAll(r.ejercicios());
    }

    private Set<DayOfWeek> dias() {
        Set<DayOfWeek> dias = EnumSet.noneOf(DayOfWeek.class);
        for (int b : vista.dias.getCheckedButtonIds()) {
            for (int i = 0; i < DIAS.length; i++) if (DIAS[i] == b) dias.add(DayOfWeek.of(i + 1));
        }
        return dias;
    }

    private Rutina rutina() {
        return new Rutina(id, String.valueOf(vista.nombre.getText()), dias(), borrador.ejercicios, duracion.minutos());
    }

    private void mostrarDias() {
        if (resumen == null) return;
        int elegidos = dias().size(), plan = resumen.perfil().diasPorSemana();
        vista.diasNota.setTextColor(getResources().getColor(R.color.tinta_suave, null));
        vista.diasNota.setText(elegidos == 0 ? getString(R.string.dias_libres)
                : elegidos == plan ? getString(R.string.dias_iguales, elegidos) : getString(R.string.dias_elegidos, elegidos, plan));
    }

    /** Separados por la parte del cuerpo que trabajan. */
    void mostrarEjercicios() {
        if (vista == null) return;
        vista.ejerciciosTitulo.setText(getString(R.string.ejercicios_n, borrador.ejercicios.size()));
        vista.listaEjercicios.removeAllViews();
        for (Zona zona : Zona.de(borrador.ejercicios)) mostrarZona(zona);
        if (!borrador.ejercicios.isEmpty()) vista.ejerciciosError.setVisibility(View.GONE);
    }

    private void mostrarZona(Zona zona) {
        FilaZonaBinding titulo = FilaZonaBinding.inflate(getLayoutInflater(), vista.listaEjercicios, true);
        int n = zona.posiciones().size();
        titulo.zonaNombre.setText(TextoEntreno.zona(requireContext(), zona));
        titulo.zonaCuenta.setText(getResources().getQuantityString(R.plurals.ejercicios_zona, n, n));
        for (int indice : zona.posiciones()) {
            Ejercicio e = borrador.ejercicios.get(indice);
            FilaCatalogoBinding fila = FilaCatalogoBinding.inflate(getLayoutInflater(), vista.listaEjercicios, true);
            fila.ejercicioNombre.setText(e.nombre());
            fila.ejercicioDetalle.setText(TextoEntreno.detalle(requireContext(), e));
            Catalogo.conNombre(e.nombre()).ifPresent(base -> {
                fila.verTecnica.setVisibility(View.VISIBLE);
                fila.verTecnica.setContentDescription(getString(R.string.ver_tecnica, base.nombre()));
                fila.verTecnica.setOnClickListener(v -> verTecnica(base, false));
            });
            fila.getRoot().setOnClickListener(v -> editarEjercicio(indice));
        }
    }

    private void editarEjercicio(int indice) {
        if (getChildFragmentManager().findFragmentByTag(EJERCICIO) == null) {
            EjercicioDialog.para(indice).showNow(getChildFragmentManager(), EJERCICIO);
        }
    }

    private void abrirCatalogo() {
        if (getChildFragmentManager().findFragmentByTag(CATALOGO) == null) {
            new CatalogoDialog().showNow(getChildFragmentManager(), CATALOGO);
        }
    }

    void verTecnica(Catalogo.Base base, boolean desdeCatalogo) {
        if (vista == null || getChildFragmentManager().isStateSaved() || getChildFragmentManager().findFragmentByTag(TECNICA) != null) return;
        TecnicaDialog.de(base, desdeCatalogo).show(getChildFragmentManager(), TECNICA);
    }

    /** Desde la técnica: cierra el catálogo y sigue con series y cantidad. */
    void usarDelCatalogo(Catalogo.Base base) {
        androidx.fragment.app.Fragment catalogo = getChildFragmentManager().findFragmentByTag(CATALOGO);
        if (catalogo instanceof CatalogoDialog) ((CatalogoDialog) catalogo).dismissAllowingStateLoss();
        nuevoEjercicio(base);
    }

    /** Desde el catálogo: completa series y cantidad. Sin base, se escribe el nombre a mano. */
    void nuevoEjercicio(@Nullable Catalogo.Base base) {
        if (vista == null || getChildFragmentManager().isStateSaved()) return;
        (base == null ? EjercicioDialog.para(-1) : EjercicioDialog.desde(base)).show(getChildFragmentManager(), EJERCICIO);
    }

    private void guardar() {
        if (!duracion.admisible()) {
            vista.duracion.duracionMinutos.requestFocus();
            return;
        }
        Rutina r = rutina();
        entreno.guardarRutina(r, errores -> {
            if (vista == null) return;
            if (errores.isEmpty()) {
                ((MainActivity) requireActivity()).avisar(getString(R.string.rutina_guardada));
                getParentFragmentManager().popBackStack();
                return;
            }
            vista.campoNombre.setError(errores.contains(ErrorEntreno.NOMBRE_INVALIDO) ? getString(R.string.error_nombre_rutina) : null);
            vista.ejerciciosError.setVisibility(errores.contains(ErrorEntreno.SIN_EJERCICIOS) ? View.VISIBLE : View.GONE);
            if (errores.contains(ErrorEntreno.DIA_OCUPADO)) mostrarChoque(r);
        });
    }

    /** Nombra el primer día que choca y la rutina que ya lo tiene. */
    private void mostrarChoque(Rutina r) {
        if (resumen == null) return;
        for (DayOfWeek d : r.dias()) {
            for (Rutina otra : resumen.rutinas()) {
                if (otra.id() != r.id() && otra.dias().contains(d)) {
                    vista.diasNota.setText(getString(R.string.error_dia_ocupado,
                            getString(TextoEntreno.nombreDia(d)).toLowerCase(Formato.ES), otra.nombre()));
                    vista.diasNota.setTextColor(getResources().getColor(R.color.error, null));
                    return;
                }
            }
        }
    }

    private void confirmarBorrado() {
        String nombre = EntrenoFragment.buscar(resumen, id).map(Rutina::nombre).orElse("");
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.borrar_rutina)
                .setMessage(getString(R.string.borrar_rutina_mensaje, nombre))
                .setNegativeButton(R.string.cancelar, null)
                .setPositiveButton(R.string.borrar, (d, w) -> entreno.borrarRutina(id, () -> {
                    if (vista == null) return;
                    ((MainActivity) requireActivity()).avisar(getString(R.string.rutina_borrada));
                    getParentFragmentManager().popBackStack();
                }))
                .show();
    }

    RutinaViewModel borrador() { return borrador; }

    @Nullable @Override public ResumenEntreno resumen() { return resumen; }
}
