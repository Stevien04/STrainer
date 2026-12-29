package com.apkgym.app;

import android.app.Dialog;
import android.os.Bundle;
import android.view.WindowManager;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.DialogFragment;
import androidx.lifecycle.ViewModelProvider;
import com.apkgym.app.databinding.DialogoRegistrarBinding;
import com.apkgym.usecase.ErrorPeso;
import com.google.android.material.datepicker.CalendarConstraints;
import com.google.android.material.datepicker.DateValidatorPointBackward;
import com.google.android.material.datepicker.MaterialDatePicker;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Set;

/** Ventana centrada para anotar el peso de un día. */
public class RegistrarPesoDialog extends DialogFragment {
    private static final String FECHA = "fecha";

    private DialogoRegistrarBinding vista;
    private PesoViewModel modelo;
    private LocalDate fecha;
    /** Ya se avisó de que este peso es inusual; guardar otra vez lo confirma. */
    private boolean avisado;

    @NonNull @Override public Dialog onCreateDialog(@Nullable Bundle estado) {
        modelo = new ViewModelProvider(requireActivity()).get(PesoViewModel.class);
        vista = DialogoRegistrarBinding.inflate(getLayoutInflater());
        elegir(estado == null ? modelo.hoy() : LocalDate.parse(estado.getString(FECHA)));
        vista.nuevoPeso.addTextChangedListener(Escucha.alCambiar(this::olvidarAviso));
        vista.nuevoPeso.setOnEditorActionListener((v, accion, tecla) -> { guardar(); return true; });
        vista.fecha.setOnClickListener(v -> abrirCalendario());

        Dialog dialogo = new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.registrar_peso)
                .setView(vista.getRoot())
                .setNegativeButton(R.string.cancelar, null)
                .setPositiveButton(R.string.guardar, null)
                .create();
        dialogo.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_VISIBLE);
        vista.nuevoPeso.requestFocus();
        return dialogo;
    }

    @Override public void onStart() {
        super.onStart();
        // Aquí, y no en el constructor, para que un error no cierre la ventana.
        ((AlertDialog) requireDialog()).getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> guardar());
    }

    @Override public void onSaveInstanceState(@NonNull Bundle estado) {
        super.onSaveInstanceState(estado);
        estado.putString(FECHA, fecha.toString());
    }

    private void guardar() {
        double kg = Formato.numero(vista.nuevoPeso.getText());
        LocalDate dia = fecha;
        modelo.registrar(kg, dia, avisado, errores -> alGuardar(errores, kg, dia));
    }

    private void alGuardar(Set<ErrorPeso> errores, double kg, LocalDate dia) {
        if (!isAdded()) return;
        if (!errores.isEmpty()) {
            avisado = errores.contains(ErrorPeso.CAMBIO_POR_CONFIRMAR);
            vista.campoPeso.setError(getString(errores.contains(ErrorPeso.FECHA_FUTURA) ? R.string.error_futuro : MensajePeso.de(errores)));
            return;
        }
        ((MainActivity) requireActivity()).avisar(getString(R.string.guardado, Formato.decimal(kg),
                dia.equals(modelo.hoy()) ? getString(R.string.hoy) : Formato.fecha(dia, "d 'de' MMMM")));
        dismissAllowingStateLoss();
    }

    private void abrirCalendario() {
        long hoy = milis(modelo.hoy());
        MaterialDatePicker<Long> calendario = MaterialDatePicker.Builder.datePicker()
                .setTitleText(R.string.dia)
                .setSelection(milis(fecha))
                .setCalendarConstraints(new CalendarConstraints.Builder()
                        .setEnd(hoy)
                        .setValidator(DateValidatorPointBackward.before(hoy)).build())
                .build();
        calendario.addOnPositiveButtonClickListener(m -> elegir(Instant.ofEpochMilli(m).atZone(ZoneOffset.UTC).toLocalDate()));
        calendario.show(getChildFragmentManager(), "calendario");
    }

    /** El calendario de Material trabaja en UTC. */
    private static long milis(LocalDate dia) { return dia.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(); }

    private void olvidarAviso() {
        avisado = false;
        vista.campoPeso.setError(null);
    }

    private void elegir(LocalDate dia) {
        fecha = dia;
        olvidarAviso();
        String texto = dia.equals(modelo.hoy()) ? Formato.mayuscula(getString(R.string.hoy)) : Formato.fecha(dia, "d MMM yyyy");
        vista.fecha.setText(getString(R.string.dia_elegido, texto));
    }
}
