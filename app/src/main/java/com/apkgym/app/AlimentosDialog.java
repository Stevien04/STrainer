package com.apkgym.app;

import android.app.Dialog;
import android.os.Bundle;
import android.view.View;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.DialogFragment;
import androidx.lifecycle.ViewModelProvider;
import com.apkgym.app.databinding.DialogoCatalogoBinding;
import com.apkgym.app.databinding.FilaCatalogoFotoBinding;
import com.apkgym.domain.Alimento;
import com.apkgym.domain.CatalogoAlimentos;
import com.apkgym.domain.Comida;
import com.apkgym.usecase.ResumenComida;
import com.google.android.material.chip.Chip;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import java.util.ArrayList;
import java.util.List;

/** El catálogo de alimentos: buscar o elegir por categoría; los recientes primero si hay. */
public class AlimentosDialog extends DialogFragment {
    private static final String COMIDA = "comida", FILTRO = "filtro", RECIENTES = "RECIENTES", SNACKS = "SNACKS";

    private DialogoCatalogoBinding vista;
    private Comida comida;
    /** Nombre de la categoría, {@link #RECIENTES} o {@link #SNACKS}. */
    private String filtro;
    private List<String> recientes = List.of();
    private ListaRapida<Alimento, FilaCatalogoFotoBinding> lista;

    static AlimentosDialog para(Comida comida) {
        AlimentosDialog d = new AlimentosDialog();
        Bundle a = new Bundle();
        a.putString(COMIDA, comida.name());
        d.setArguments(a);
        return d;
    }

    @NonNull @Override public Dialog onCreateDialog(@Nullable Bundle estado) {
        comida = Comida.valueOf(requireArguments().getString(COMIDA));
        vista = DialogoCatalogoBinding.inflate(getLayoutInflater());
        lista = ListaRapida.en(vista.listaCatalogo, FilaCatalogoFotoBinding::inflate, this::llenar);
        vista.sinResultados.setText(R.string.sin_alimentos);
        vista.campoBuscar.setHint(R.string.buscar_alimento);
        ResumenComida r = new ViewModelProvider(requireActivity()).get(ComidaViewModel.class).resumen().getValue();
        if (r != null) recientes = r.recientes();
        filtro = estado != null ? estado.getString(FILTRO)
                : comida.opcional() ? SNACKS : !recientes.isEmpty() ? RECIENTES
                : comida == Comida.DESAYUNO ? CatalogoAlimentos.Categoria.DESAYUNOS.name() : CatalogoAlimentos.Categoria.PROTEINAS.name();

        if (comida.opcional()) agregarChip(getString(R.string.para_picar), SNACKS);
        if (!recientes.isEmpty()) agregarChip(getString(R.string.recientes), RECIENTES);
        for (CatalogoAlimentos.Categoria c : CatalogoAlimentos.Categoria.values()) agregarChip(getString(TextoComida.categoria(c)), c.name());
        vista.grupos.setOnCheckedStateChangeListener((g, ids) -> {
            if (ids.isEmpty()) return;
            filtro = (String) g.findViewById(ids.get(0)).getTag();
            vista.buscar.setText(null);
            mostrar();
        });
        vista.buscar.addTextChangedListener(Escucha.alCambiar(this::mostrar));
        mostrar();

        return new MaterialAlertDialogBuilder(requireContext())
                .setTitle(getString(R.string.agregar_a, getString(TextoComida.nombre(comida)).toLowerCase(Formato.ES)))
                .setView(vista.getRoot())
                .setNegativeButton(R.string.cancelar, null)
                .create();
    }

    @Override public void onSaveInstanceState(@NonNull Bundle estado) {
        super.onSaveInstanceState(estado);
        estado.putString(FILTRO, filtro);
    }

    private void agregarChip(String texto, String etiqueta) {
        Chip chip = (Chip) getLayoutInflater().inflate(R.layout.chip_grupo, vista.grupos, false);
        chip.setId(View.generateViewId());
        chip.setText(texto);
        chip.setTag(etiqueta);
        vista.grupos.addView(chip);
        if (etiqueta.equals(filtro)) chip.setChecked(true);
    }

    private void mostrar() {
        CharSequence texto = vista.buscar.getText();
        boolean buscando = texto != null && texto.toString().trim().length() > 0;
        List<Alimento> encontrados;
        if (buscando) encontrados = CatalogoAlimentos.buscar(texto.toString());
        else if (SNACKS.equals(filtro)) encontrados = CatalogoAlimentos.snacks();
        else if (RECIENTES.equals(filtro)) {
            encontrados = new ArrayList<>();
            for (String n : recientes) CatalogoAlimentos.conNombre(n).ifPresent(encontrados::add);
        } else encontrados = CatalogoAlimentos.de(CatalogoAlimentos.Categoria.valueOf(filtro));

        lista.mostrar(encontrados);
        vista.listaCatalogo.scrollToPosition(0);
        vista.sinResultados.setVisibility(encontrados.isEmpty() ? View.VISIBLE : View.GONE);
    }

    private void llenar(FilaCatalogoFotoBinding fila, Alimento a) {
        Miniaturas.cargarAlimento(requireContext(), a.nombre(), fila.miniatura);
        fila.nombre.setText(a.nombre());
        fila.detalle.setText(getString(R.string.alimento_detalle, a.porcion(), TextoComida.kcal(a.nutrientes().kcal())));
        fila.getRoot().setOnClickListener(v -> {
            dismiss();
            PorcionDialog.para(comida, a.nombre()).show(getParentFragmentManager(), "porcion");
        });
    }
}
