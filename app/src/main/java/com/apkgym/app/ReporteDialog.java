package com.apkgym.app;

import android.app.Dialog;
import android.content.ClipData;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.DialogFragment;
import androidx.lifecycle.ViewModelProvider;
import com.apkgym.app.databinding.DialogoReporteBinding;
import com.apkgym.domain.Rango;
import com.apkgym.usecase.DatosReporte.Parte;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import java.util.EnumSet;
import java.util.Set;

/** Qué lleva el reporte, de qué fechas y en qué formato. Luego se guarda en el teléfono o se comparte. */
public class ReporteDialog extends DialogFragment {
    private DialogoReporteBinding vista;
    private ReporteViewModel modelo;
    private final ActivityResultLauncher<String> guardarPdf = guardarComo(ReporteViewModel.Formato.PDF);
    private final ActivityResultLauncher<String> guardarReadme = guardarComo(ReporteViewModel.Formato.README);

    private ActivityResultLauncher<String> guardarComo(ReporteViewModel.Formato f) {
        return registerForActivityResult(new ActivityResultContracts.CreateDocument(f.tipo), destino -> {
            if (destino != null) modelo.guardar(new ReporteViewModel.Pedido(rango(), partes(), f), destino);
        });
    }

    static ReporteDialog con(Rango rango) {
        ReporteDialog d = new ReporteDialog();
        Bundle args = new Bundle();
        args.putString("rango", rango.name());
        d.setArguments(args);
        return d;
    }

    @NonNull @Override public Dialog onCreateDialog(@Nullable Bundle estado) {
        modelo = new ViewModelProvider(this).get(ReporteViewModel.class);
        vista = DialogoReporteBinding.inflate(getLayoutInflater());
        if (estado == null) {
            Rango rango = Rango.valueOf(requireArguments().getString("rango"));
            vista.reporteRangos.check(rango == Rango.SEMANA ? R.id.reporte_semana : rango == Rango.MES ? R.id.reporte_mes : R.id.reporte_trimestre);
        }
        vista.reportePartes.setOnCheckedStateChangeListener((g, ids) -> actualizar());
        vista.reporteFormatos.addOnButtonCheckedListener((g, id, marcado) -> actualizar());
        modelo.creando().observe(this, c -> actualizar());
        modelo.resultado().observe(this, this::recibir);
        return new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.crear_reporte)
                .setView(vista.getRoot())
                .setNeutralButton(R.string.cancelar, null)
                .setNegativeButton(R.string.guardar, null)
                .setPositiveButton(R.string.compartir, null)
                .create();
    }

    @Override public void onStart() {
        super.onStart();
        AlertDialog d = (AlertDialog) requireDialog();
        d.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> modelo.compartir(new ReporteViewModel.Pedido(rango(), partes(), formato())));
        d.getButton(AlertDialog.BUTTON_NEGATIVE).setOnClickListener(v ->
                (formato() == ReporteViewModel.Formato.PDF ? guardarPdf : guardarReadme).launch(modelo.nombre(formato())));
        actualizar();
    }

    private Rango rango() {
        int id = vista.reporteRangos.getCheckedButtonId();
        return id == R.id.reporte_semana ? Rango.SEMANA : id == R.id.reporte_mes ? Rango.MES : Rango.TRIMESTRE;
    }

    private Set<Parte> partes() {
        Set<Parte> partes = EnumSet.noneOf(Parte.class);
        if (vista.parteComida.isChecked()) partes.add(Parte.COMIDA);
        if (vista.parteEntreno.isChecked()) partes.add(Parte.ENTRENAMIENTO);
        if (vista.parteProgreso.isChecked()) partes.add(Parte.PROGRESO);
        return partes;
    }

    private ReporteViewModel.Formato formato() {
        return vista.reporteFormatos.getCheckedButtonId() == R.id.formato_readme ? ReporteViewModel.Formato.README : ReporteViewModel.Formato.PDF;
    }

    private void actualizar() {
        boolean creando = Boolean.TRUE.equals(modelo.creando().getValue()), falta = partes().isEmpty();
        vista.reporteCarga.setVisibility(creando ? View.VISIBLE : View.INVISIBLE);
        vista.formatoNota.setText(formato() == ReporteViewModel.Formato.PDF ? R.string.formato_pdf_nota : R.string.formato_readme_nota);
        vista.reporteFalta.setVisibility(falta ? View.VISIBLE : View.GONE);
        AlertDialog d = (AlertDialog) getDialog();
        if (d == null || d.getButton(AlertDialog.BUTTON_POSITIVE) == null) return;
        d.getButton(AlertDialog.BUTTON_POSITIVE).setEnabled(!creando && !falta);
        d.getButton(AlertDialog.BUTTON_NEGATIVE).setEnabled(!creando && !falta);
    }

    private void recibir(@Nullable ReporteViewModel.Resultado r) {
        if (r == null) return;
        modelo.recibido();
        if (r.compartir() != null) enviar(r.compartir(), r.formato());
        else ((MainActivity) requireActivity()).avisar(getString(r.bien() ? R.string.reporte_guardado : R.string.reporte_error));
        if (r.bien()) dismissAllowingStateLoss();
    }

    private void enviar(Uri archivo, ReporteViewModel.Formato formato) {
        Intent envio = new Intent(Intent.ACTION_SEND)
                // Casi ninguna app se ofrece para «text/markdown»; como texto lo aceptan todas.
                .setType(formato == ReporteViewModel.Formato.PDF ? formato.tipo : "text/plain")
                .putExtra(Intent.EXTRA_STREAM, archivo)
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        envio.setClipData(ClipData.newRawUri(null, archivo));
        startActivity(Intent.createChooser(envio, getString(R.string.compartir_reporte)));
    }
}
