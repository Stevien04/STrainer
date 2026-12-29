package com.apkgym.app;

import android.app.Dialog;
import android.os.Bundle;
import android.view.View;
import android.view.WindowManager;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.DialogFragment;
import androidx.lifecycle.ViewModelProvider;
import com.apkgym.app.databinding.DialogoMetaBinding;
import com.apkgym.domain.MetaRitmo;
import com.apkgym.domain.RitmoSemanal;
import com.apkgym.usecase.ErrorPeso;
import com.apkgym.usecase.ResumenPeso;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import java.util.Optional;
import java.util.Set;

/** La persona escribe su meta por semana o por mes. La recomendación solo aparece si la pide. */
public class MetaRitmoDialog extends DialogFragment {
    private static final String RECOMENDANDO = "recomendando";

    private DialogoMetaBinding vista;
    private PesoViewModel modelo;
    @Nullable private RitmoSemanal recomendado;
    private boolean recomendando;

    @NonNull @Override public Dialog onCreateDialog(@Nullable Bundle estado) {
        modelo = new ViewModelProvider(requireActivity()).get(PesoViewModel.class);
        vista = DialogoMetaBinding.inflate(getLayoutInflater());
        Optional<ResumenPeso> resumen = modelo.resumen().getValue();
        recomendado = resumen == null ? null : resumen.flatMap(ResumenPeso::ritmo).orElse(null);
        MetaRitmo elegida = resumen == null ? null : resumen.flatMap(ResumenPeso::metaRitmo).orElse(null);
        recomendando = estado != null && estado.getBoolean(RECOMENDANDO);

        if (elegida != null && estado == null) {
            vista.cada.check(elegida.cada() == MetaRitmo.Cada.MES ? R.id.cada_mes : R.id.cada_semana);
            vista.kgMeta.setText(Formato.exacto(elegida.kg()));
            vista.kgMeta.setSelection(vista.kgMeta.length());
        }
        boolean bajar = recomendado == null || recomendado.bajar();
        vista.campoRitmo.setHint(getString(bajar ? R.string.quiero_bajar : R.string.quiero_subir));
        vista.kgMeta.addTextChangedListener(Escucha.alCambiar(this::actualizar));
        vista.kgMeta.setOnEditorActionListener((v, accion, tecla) -> { guardar(); return true; });
        vista.cada.addOnButtonCheckedListener((grupo, id, marcado) -> { if (marcado) actualizar(); });
        vista.recomendar.setOnClickListener(v -> {
            if (recomendando) {
                vista.kgMeta.setText(Formato.exacto(sugerencia()));
                vista.kgMeta.setSelection(vista.kgMeta.length());
            } else {
                recomendando = true;
                actualizar();
            }
        });
        actualizar();

        MaterialAlertDialogBuilder ventana = new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.tu_reto)
                .setView(vista.getRoot())
                .setNegativeButton(R.string.cancelar, null)
                .setPositiveButton(R.string.guardar, null);
        if (elegida != null) ventana.setNeutralButton(R.string.quitar, (d, w) -> modelo.quitarMeta(errores -> { }));
        Dialog dialogo = ventana.create();
        dialogo.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_VISIBLE);
        vista.kgMeta.requestFocus();
        return dialogo;
    }

    @Override public void onStart() {
        super.onStart();
        if (recomendado == null) { // El sistema recreó la ventana sin los datos cargados
            dismissAllowingStateLoss();
            return;
        }
        ((AlertDialog) requireDialog()).getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> guardar());
    }

    @Override public void onSaveInstanceState(@NonNull Bundle estado) {
        super.onSaveInstanceState(estado);
        estado.putBoolean(RECOMENDANDO, recomendando);
    }

    private MetaRitmo.Cada cada() {
        return vista.cada.getCheckedButtonId() == R.id.cada_mes ? MetaRitmo.Cada.MES : MetaRitmo.Cada.SEMANA;
    }

    /** El punto medio de lo recomendado. */
    private double sugerencia() {
        return cada() == MetaRitmo.Cada.MES
                ? (recomendado.minimoAlMes() + recomendado.maximoAlMes()) / 2
                : (recomendado.minimoKg() + recomendado.maximoKg()) / 2;
    }

    private void actualizar() {
        vista.campoRitmo.setError(null);
        if (recomendado == null) return;
        boolean mes = cada() == MetaRitmo.Cada.MES;
        double kg = Formato.numero(vista.kgMeta.getText());
        boolean rapida = MetaRitmo.esValida(kg, cada()) && new MetaRitmo(kg, cada()).masRapidaQue(recomendado);

        String consejo = "";
        if (recomendando) {
            consejo = getString(mes ? R.string.te_recomendamos_mes : R.string.te_recomendamos_semana,
                    mes ? Formato.rango(recomendado.minimoAlMes(), recomendado.maximoAlMes())
                            : Formato.rango(recomendado.minimoKg(), recomendado.maximoKg()));
        }
        if (rapida) consejo = (consejo + " " + getString(R.string.meta_rapida)).trim();
        vista.consejo.setText(consejo);
        vista.consejo.setVisibility(consejo.isEmpty() ? View.GONE : View.VISIBLE);
        vista.recomendar.setText(recomendando ? getString(R.string.usar_kg, Formato.exacto(sugerencia())) : getString(R.string.ver_recomendacion));
    }

    private void guardar() { modelo.elegirMeta(Formato.numero(vista.kgMeta.getText()), cada(), this::alGuardar); }

    private void alGuardar(Set<ErrorPeso> errores) {
        if (!isAdded()) return;
        if (errores.isEmpty()) dismissAllowingStateLoss();
        else if (errores.contains(ErrorPeso.RITMO_SUPERA_LO_QUE_FALTA)) {
            vista.campoRitmo.setError(getString(R.string.error_reto_falta, Formato.decimal(recomendado.faltaKg())));
        } else vista.campoRitmo.setError(getString(cada() == MetaRitmo.Cada.MES ? R.string.error_meta_mes : R.string.error_meta_semana));
    }
}
