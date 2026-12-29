package com.apkgym.app;

import android.app.Dialog;
import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.DialogFragment;
import androidx.lifecycle.ViewModelProvider;
import com.apkgym.app.databinding.DialogoPaisesBinding;
import com.apkgym.app.databinding.DialogoUsuarioBinding;
import com.apkgym.domain.PerfilNutricion;
import com.apkgym.usecase.DatosUsuario;
import com.apkgym.usecase.ErrorUsuario;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/** Nombre, apellido, sexo, edad, estatura, país y correo. */
public class UsuarioDialog extends DialogFragment {
    private DialogoUsuarioBinding vista;
    private UsuarioViewModel modelo;
    /** Código del país elegido; vacío si ninguno. */
    private String pais = "";

    @NonNull @Override public Dialog onCreateDialog(@Nullable Bundle estado) {
        modelo = new ViewModelProvider(requireActivity()).get(UsuarioViewModel.class);
        vista = DialogoUsuarioBinding.inflate(getLayoutInflater());
        DatosUsuario.Datos d = modelo.datos().getValue();
        if (estado == null && d != null) {
            d.usuario().ifPresent(u -> {
                vista.nombreUsuario.setText(u.nombre());
                vista.apellido.setText(u.apellido());
                vista.correo.setText(u.correo());
                pais = u.pais();
            });
            d.altura().ifPresent(a -> vista.estatura.setText(Formato.altura(a.metros())));
            d.nutricion().ifPresent(p -> {
                vista.sexo.check(p.sexo() == PerfilNutricion.Sexo.HOMBRE ? R.id.hombre : R.id.mujer);
                vista.edad.setText(String.valueOf(p.edad()));
            });
        }
        vista.sexo.addOnButtonCheckedListener((g, id, marcado) -> vista.sexoError.setVisibility(View.GONE));
        vista.edad.addTextChangedListener(Escucha.alCambiar(() -> vista.campoEdad.setError(null)));
        vista.nombreUsuario.addTextChangedListener(Escucha.alCambiar(() -> vista.campoNombre.setError(null)));
        if (estado != null) pais = estado.getString("pais", "");
        vista.pais.setText(Paises.nombre(pais));
        vista.pais.setOnClickListener(v -> elegirPais());
        vista.campoPais.setEndIconOnClickListener(v -> elegirPais());
        vista.correo.addTextChangedListener(Escucha.alCambiar(() -> vista.campoCorreo.setError(null)));
        vista.estatura.addTextChangedListener(Escucha.alCambiar(() -> vista.campoEstatura.setError(null)));
        return new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.tu_perfil)
                .setView(vista.getRoot())
                .setNegativeButton(R.string.cancelar, null)
                .setPositiveButton(R.string.guardar, null)
                .create();
    }

    @Override public void onStart() {
        super.onStart();
        ((AlertDialog) requireDialog()).getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> guardar());
    }

    @Override public void onSaveInstanceState(@NonNull Bundle estado) {
        super.onSaveInstanceState(estado);
        estado.putString("pais", pais);
    }

    /** La lista completa con buscador; sin buscar, la primera opción lo deja sin país. */
    private void elegirPais() {
        DialogoPaisesBinding v = DialogoPaisesBinding.inflate(getLayoutInflater());
        List<String> codigos = new ArrayList<>();
        ArrayAdapter<String> nombres = new ArrayAdapter<>(requireContext(), R.layout.fila_pais);
        v.listaPaises.setAdapter(nombres);
        Runnable llenar = () -> {
            String buscado = texto(v.buscarPais);
            codigos.clear();
            if (buscado.isEmpty()) codigos.add("");
            codigos.addAll(Paises.buscar(buscado));
            nombres.clear();
            for (String c : codigos) nombres.add(c.isEmpty() ? getString(R.string.sin_pais) : Paises.nombre(c));
            v.listaPaises.clearChoices();
            int elegido = codigos.indexOf(pais);
            if (elegido >= 0) v.listaPaises.setItemChecked(elegido, true);
            v.listaPaises.setSelection(buscado.isEmpty() ? Math.max(0, elegido) : 0);
            v.paisSinResultados.setVisibility(codigos.isEmpty() ? View.VISIBLE : View.GONE);
        };
        llenar.run();
        v.buscarPais.addTextChangedListener(Escucha.alCambiar(llenar));
        AlertDialog ventana = new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.elige_pais)
                .setView(v.getRoot())
                .setNegativeButton(R.string.cancelar, null)
                .create();
        v.listaPaises.setOnItemClickListener((l, fila, i, id) -> {
            pais = codigos.get(i);
            vista.pais.setText(Paises.nombre(pais));
            ventana.dismiss();
        });
        ventana.show();
    }

    private void guardar() {
        int sexo = vista.sexo.getCheckedButtonId();
        modelo.guardar(texto(vista.nombreUsuario), texto(vista.apellido), texto(vista.correo), pais,
                texto(vista.estatura).isEmpty() ? Optional.empty() : Optional.of(Formato.metros(vista.estatura.getText())),
                sexo == View.NO_ID ? Optional.empty() : Optional.of(sexo == R.id.hombre ? PerfilNutricion.Sexo.HOMBRE : PerfilNutricion.Sexo.MUJER),
                texto(vista.edad).isEmpty() ? Optional.empty() : Optional.of(Integer.parseInt(texto(vista.edad))), this::alGuardar);
    }

    private void alGuardar(Set<ErrorUsuario> errores) {
        if (!isAdded()) return;
        if (errores.isEmpty()) {
            dismissAllowingStateLoss();
            return;
        }
        vista.campoNombre.setError(errores.contains(ErrorUsuario.NOMBRE_INVALIDO) ? getString(R.string.error_nombre) : null);
        vista.sexoError.setVisibility(errores.contains(ErrorUsuario.SEXO_FALTA) ? View.VISIBLE : View.GONE);
        vista.campoEdad.setError(errores.contains(ErrorUsuario.EDAD_INVALIDA) ? getString(R.string.edad_error) : null);
        vista.campoCorreo.setError(errores.contains(ErrorUsuario.CORREO_INVALIDO) ? getString(R.string.error_correo) : null);
        vista.campoEstatura.setError(errores.contains(ErrorUsuario.ALTURA_INVALIDA) ? getString(R.string.error_altura)
                : errores.contains(ErrorUsuario.ALTURA_NO_ENCAJA) ? getString(R.string.error_estatura_no_encaja) : null);
    }

    private static String texto(TextView campo) { return campo.getText().toString().trim(); }
}
