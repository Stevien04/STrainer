package com.apkgym.app;

import android.app.Dialog;
import android.os.Bundle;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.DialogFragment;
import androidx.lifecycle.ViewModelProvider;
import com.apkgym.app.databinding.DialogoHechoBinding;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

/** Al terminar la rutina de hoy: cuánto demoró. Viene puesto lo de siempre, para solo aceptar. */
public class HechoDialog extends DialogFragment {
    private CamposDuracion duracion;

    static HechoDialog con(int minutos) {
        HechoDialog d = new HechoDialog();
        Bundle args = new Bundle();
        args.putInt("minutos", minutos);
        d.setArguments(args);
        return d;
    }

    @NonNull @Override public Dialog onCreateDialog(@Nullable Bundle estado) {
        DialogoHechoBinding vista = DialogoHechoBinding.inflate(getLayoutInflater());
        duracion = new CamposDuracion(vista.duracion, getString(R.string.duracion_escribe));
        if (estado == null) duracion.poner(requireArguments().getInt("minutos"));
        vista.duracion.duracionMinutos.setOnEditorActionListener((v, accion, tecla) -> { guardar(); return true; });
        return new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.cuanto_demoraste)
                .setView(vista.getRoot())
                .setNegativeButton(R.string.cancelar, null)
                .setPositiveButton(R.string.guardar, null)
                .create();
    }

    @Override public void onStart() {
        super.onStart();
        ((AlertDialog) requireDialog()).getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> guardar());
    }

    private void guardar() {
        duracion.minutos().ifPresent(m -> {
            new ViewModelProvider(requireActivity()).get(EntrenoViewModel.class).hecho(m);
            dismissAllowingStateLoss();
        });
    }
}
