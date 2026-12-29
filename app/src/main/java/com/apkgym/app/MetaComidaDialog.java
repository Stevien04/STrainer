package com.apkgym.app;

import android.app.Dialog;
import android.os.Bundle;
import android.view.View;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.DialogFragment;
import androidx.lifecycle.ViewModelProvider;
import com.apkgym.app.databinding.DialogoMetaComidaBinding;
import com.apkgym.domain.PerfilNutricion;
import com.apkgym.usecase.ResumenComida;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import java.util.OptionalInt;

/** Sexo, edad y, si la persona quiere, sus propias calorías. Sirve para la primera vez y para ajustar. */
public class MetaComidaDialog extends DialogFragment {
    private DialogoMetaComidaBinding vista;
    private ComidaViewModel modelo;

    @NonNull @Override public Dialog onCreateDialog(@Nullable Bundle estado) {
        modelo = new ViewModelProvider(requireActivity()).get(ComidaViewModel.class);
        vista = DialogoMetaComidaBinding.inflate(getLayoutInflater());
        ResumenComida r = modelo.resumen().getValue();
        if (estado == null && r != null && r.perfil().isPresent()) {
            PerfilNutricion p = r.perfil().get();
            vista.sexo.check(p.sexo() == PerfilNutricion.Sexo.HOMBRE ? R.id.hombre : R.id.mujer);
            vista.edad.setText(String.valueOf(p.edad()));
            if (p.kcalPropias().isPresent()) vista.kcalPropias.setText(String.valueOf(p.kcalPropias().getAsInt()));
        }
        vista.sexo.addOnButtonCheckedListener((g, id, marcado) -> vista.sexoError.setVisibility(View.GONE));
        vista.edad.addTextChangedListener(Escucha.alCambiar(() -> vista.campoEdad.setError(null)));
        vista.kcalPropias.addTextChangedListener(Escucha.alCambiar(() -> vista.campoKcal.setError(null)));
        return new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.tu_meta_diaria)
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
        boolean bien = true;
        int sexo = vista.sexo.getCheckedButtonId();
        if (sexo == View.NO_ID) {
            vista.sexoError.setVisibility(View.VISIBLE);
            bien = false;
        }
        int edad = entero(vista.edad.getText());
        if (!PerfilNutricion.edadValida(edad)) {
            vista.campoEdad.setError(getString(R.string.edad_error));
            bien = false;
        }
        CharSequence textoKcal = vista.kcalPropias.getText();
        OptionalInt kcal = OptionalInt.empty();
        if (textoKcal != null && textoKcal.toString().trim().length() > 0) {
            int k = entero(textoKcal);
            if (PerfilNutricion.kcalValidas(k)) kcal = OptionalInt.of(k);
            else {
                vista.campoKcal.setError(getString(R.string.kcal_error));
                bien = false;
            }
        }
        if (!bien) return;
        modelo.guardarPerfil(new PerfilNutricion(sexo == R.id.hombre ? PerfilNutricion.Sexo.HOMBRE : PerfilNutricion.Sexo.MUJER, edad, kcal));
        dismiss();
    }

    private static int entero(@Nullable CharSequence texto) {
        try {
            return texto == null ? -1 : Integer.parseInt(texto.toString().trim());
        } catch (NumberFormatException e) {
            return -1;
        }
    }
}
