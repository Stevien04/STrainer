package com.apkgym.app;

import android.app.Dialog;
import android.os.Bundle;
import android.view.WindowManager;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.DialogFragment;
import com.apkgym.app.databinding.DialogoEjercicioBinding;
import com.apkgym.domain.Catalogo;
import com.apkgym.domain.Ejercicio;
import com.apkgym.domain.PerfilEntreno;
import com.apkgym.usecase.ResumenEntreno;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import java.util.List;
import java.util.OptionalDouble;

/** Agrega o cambia un ejercicio del borrador de la rutina. */
public class EjercicioDialog extends DialogFragment {
    static final String RESULTADO = "ejercicio";
    private static final String INDICE = "indice", NOMBRE = "nombre", MEDIDA = "medida";

    private DialogoEjercicioBinding vista;
    private int indice;

    static EjercicioDialog para(int indice) {
        EjercicioDialog d = new EjercicioDialog();
        Bundle args = new Bundle();
        args.putInt(INDICE, indice);
        d.setArguments(args);
        return d;
    }

    /** Uno nuevo con el nombre y la medida del catálogo. */
    static EjercicioDialog desde(Catalogo.Base base) {
        EjercicioDialog d = para(-1);
        d.requireArguments().putString(NOMBRE, base.nombre());
        d.requireArguments().putString(MEDIDA, base.medida().name());
        return d;
    }

    private RutinaFragment rutina() { return (RutinaFragment) requireParentFragment(); }

    private List<Ejercicio> ejercicios() { return rutina().borrador().ejercicios; }

    @NonNull @Override public Dialog onCreateDialog(@Nullable Bundle estado) {
        indice = requireArguments().getInt(INDICE);
        vista = DialogoEjercicioBinding.inflate(getLayoutInflater());
        boolean nuevo = indice < 0 || indice >= ejercicios().size();
        if (estado == null) {
            String delCatalogo = requireArguments().getString(NOMBRE);
            if (nuevo && delCatalogo != null) {
                vista.ejercicioNombre.setText(delCatalogo);
                vista.medida.check(boton(Ejercicio.Medida.valueOf(requireArguments().getString(MEDIDA))));
            } else if (nuevo) {
                ResumenEntreno r = rutina().resumen();
                boolean nado = r != null && r.perfil().disciplina() == PerfilEntreno.Disciplina.NATACION;
                vista.medida.check(nado ? R.id.medida_metros : R.id.medida_reps);
            } else {
                Ejercicio e = ejercicios().get(indice);
                vista.ejercicioNombre.setText(e.nombre());
                vista.series.setText(String.valueOf(e.series()));
                vista.cantidad.setText(String.valueOf(e.cantidad()));
                vista.medida.check(boton(e.medida()));
                if (e.kg().isPresent()) vista.ejercicioKg.setText(Formato.exacto(e.kg().getAsDouble()));
            }
        }
        mostrarMedida();
        vista.medida.addOnButtonCheckedListener((g, b, marcado) -> { if (marcado) mostrarMedida(); });
        vista.ejercicioNombre.addTextChangedListener(Escucha.alCambiar(() -> vista.campoEjercicio.setError(null)));
        vista.series.addTextChangedListener(Escucha.alCambiar(() -> vista.campoSeries.setError(null)));
        vista.cantidad.addTextChangedListener(Escucha.alCambiar(() -> vista.campoCantidad.setError(null)));
        vista.ejercicioKg.addTextChangedListener(Escucha.alCambiar(() -> vista.campoKg.setError(null)));
        vista.ejercicioKg.setOnEditorActionListener((v, a, t) -> { guardar(); return true; });

        MaterialAlertDialogBuilder ventana = new MaterialAlertDialogBuilder(requireContext())
                .setTitle(nuevo ? R.string.nuevo_ejercicio : R.string.ejercicio)
                .setView(vista.getRoot())
                .setNegativeButton(R.string.cancelar, null)
                .setPositiveButton(R.string.guardar, null);
        if (!nuevo) ventana.setNeutralButton(R.string.quitar, (d, w) -> {
            ejercicios().remove(indice);
            avisar();
        });
        Dialog dialogo = ventana.create();
        dialogo.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_VISIBLE);
        // Con el nombre ya puesto, lo siguiente es contar las series.
        (requireArguments().getString(NOMBRE) != null ? vista.series : vista.ejercicioNombre).requestFocus();
        return dialogo;
    }

    @Override public void onStart() {
        super.onStart();
        ((AlertDialog) requireDialog()).getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> guardar());
    }

    private Ejercicio.Medida medida() {
        int b = vista.medida.getCheckedButtonId();
        return b == R.id.medida_seg ? Ejercicio.Medida.SEGUNDOS : b == R.id.medida_min ? Ejercicio.Medida.MINUTOS
                : b == R.id.medida_metros ? Ejercicio.Medida.METROS : Ejercicio.Medida.REPETICIONES;
    }

    private static int boton(Ejercicio.Medida m) {
        switch (m) {
            case SEGUNDOS: return R.id.medida_seg;
            case MINUTOS: return R.id.medida_min;
            case METROS: return R.id.medida_metros;
            default: return R.id.medida_reps;
        }
    }

    private void mostrarMedida() {
        Ejercicio.Medida m = medida();
        vista.campoCantidad.setHint(m == Ejercicio.Medida.SEGUNDOS ? R.string.segundos : m == Ejercicio.Medida.MINUTOS
                ? R.string.minutos : m == Ejercicio.Medida.METROS ? R.string.metros_largo : R.string.repeticiones);
    }

    private static int entero(CharSequence texto) {
        String t = texto == null ? "" : texto.toString().trim();
        return t.matches("\\d{1,6}") ? Integer.parseInt(t) : -1;
    }

    private void guardar() {
        String nombre = String.valueOf(vista.ejercicioNombre.getText());
        int series = entero(vista.series.getText()), cantidad = entero(vista.cantidad.getText());
        CharSequence textoKg = vista.ejercicioKg.getText();
        OptionalDouble kg = textoKg == null || textoKg.toString().trim().isEmpty() ? OptionalDouble.empty()
                : OptionalDouble.of(Formato.numero(textoKg));
        boolean kgBien = kg.isEmpty() || (!Double.isNaN(kg.getAsDouble()) && Ejercicio.kgValido(kg));

        vista.campoEjercicio.setError(Ejercicio.nombreValido(nombre) ? null : getString(R.string.error_nombre_ejercicio));
        vista.campoSeries.setError(Ejercicio.seriesValidas(series) ? null : getString(R.string.error_series));
        vista.campoCantidad.setError(Ejercicio.cantidadValida(cantidad) ? null : getString(R.string.error_cantidad));
        vista.campoKg.setError(kgBien ? null : getString(R.string.error_kg_ejercicio));
        if (!Ejercicio.nombreValido(nombre) || !Ejercicio.seriesValidas(series) || !Ejercicio.cantidadValida(cantidad) || !kgBien) return;

        Ejercicio e = new Ejercicio(nombre, series, cantidad, medida(), kg);
        if (indice >= 0 && indice < ejercicios().size()) ejercicios().set(indice, e);
        else ejercicios().add(e);
        avisar();
        dismissAllowingStateLoss();
    }

    private void avisar() { getParentFragmentManager().setFragmentResult(RESULTADO, Bundle.EMPTY); }
}
