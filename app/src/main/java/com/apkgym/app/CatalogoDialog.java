package com.apkgym.app;

import android.app.Dialog;
import android.os.Bundle;
import android.view.View;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.fragment.app.DialogFragment;
import com.apkgym.app.databinding.DialogoCatalogoBinding;
import com.apkgym.app.databinding.FilaCatalogoBinding;
import com.apkgym.domain.Catalogo;
import com.apkgym.domain.Ejercicio;
import com.apkgym.domain.PerfilEntreno;
import com.apkgym.usecase.ResumenEntreno;
import com.google.android.material.chip.Chip;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Elige un ejercicio del catálogo por grupo muscular, o busca por nombre. */
public class CatalogoDialog extends DialogFragment {
    private static final String GRUPO = "grupo";

    private DialogoCatalogoBinding vista;
    private Catalogo.Grupo grupo;
    private PerfilEntreno.Disciplina disciplina = PerfilEntreno.Disciplina.GYM;

    private RutinaFragment rutina() { return (RutinaFragment) requireParentFragment(); }

    @NonNull @Override public Dialog onCreateDialog(@Nullable Bundle estado) {
        vista = DialogoCatalogoBinding.inflate(getLayoutInflater());
        ResumenEntreno r = rutina().resumen();
        if (r != null) disciplina = r.perfil().disciplina();
        grupo = estado == null ? Catalogo.grupoInicial(disciplina) : Catalogo.Grupo.valueOf(estado.getString(GRUPO));

        for (Catalogo.Grupo g : Catalogo.Grupo.values()) {
            Chip chip = (Chip) getLayoutInflater().inflate(R.layout.chip_grupo, vista.grupos, false);
            chip.setId(View.generateViewId());
            chip.setText(nombreGrupo(g));
            chip.setTag(g);
            vista.grupos.addView(chip);
            if (g == grupo) chip.setChecked(true);
        }
        vista.grupos.setOnCheckedStateChangeListener((grupoChips, ids) -> {
            if (ids.isEmpty()) return;
            grupo = (Catalogo.Grupo) grupoChips.findViewById(ids.get(0)).getTag();
            vista.buscar.setText(null);
            mostrar();
            vista.catalogoScroll.scrollTo(0, 0);
        });
        vista.buscar.addTextChangedListener(Escucha.alCambiar(this::mostrar));
        mostrar();
        // Que el grupo elegido quede a la vista en la fila de grupos.
        vista.gruposBarra.post(() -> {
            for (int i = 0; i < vista.grupos.getChildCount(); i++) {
                View c = vista.grupos.getChildAt(i);
                if (c.getTag() == grupo) vista.gruposBarra.scrollTo(Math.max(0, c.getLeft() - c.getWidth()), 0);
            }
        });

        return new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.elige_ejercicio)
                .setView(vista.getRoot())
                .setNegativeButton(R.string.cancelar, null)
                .setNeutralButton(R.string.escribir_otro, (d, w) -> rutina().nuevoEjercicio(null))
                .create();
    }

    @Override public void onSaveInstanceState(@NonNull Bundle estado) {
        super.onSaveInstanceState(estado);
        estado.putString(GRUPO, grupo.name());
    }

    private void mostrar() {
        CharSequence texto = vista.buscar.getText();
        boolean buscando = texto != null && texto.toString().trim().length() > 0;
        List<Catalogo.Base> lista = buscando ? Catalogo.buscar(texto.toString()) : Catalogo.de(grupo, disciplina);

        Set<String> enRutina = new HashSet<>();
        for (Ejercicio e : rutina().borrador().ejercicios) enRutina.add(e.nombre());

        vista.listaCatalogo.removeAllViews();
        for (Catalogo.Base b : lista) {
            FilaCatalogoBinding fila = FilaCatalogoBinding.inflate(getLayoutInflater(), vista.listaCatalogo, true);
            fila.verTecnica.setVisibility(View.VISIBLE);
            fila.verTecnica.setContentDescription(getString(R.string.ver_tecnica, b.nombre()));
            fila.verTecnica.setOnClickListener(v -> rutina().verTecnica(b, true));
            fila.ejercicioNombre.setText(b.nombre());
            String equipo = getString(nombreEquipo(b.equipo()));
            if (buscando) equipo = getString(nombreGrupo(b.grupo())) + " · " + equipo;
            if (enRutina.contains(b.nombre())) {
                fila.ejercicioDetalle.setText(getString(R.string.ya_en_rutina, equipo));
                fila.ejercicioDetalle.setTextColor(getResources().getColor(R.color.cian_profundo, null));
            } else {
                fila.ejercicioDetalle.setText(equipo);
            }
            fila.getRoot().setOnClickListener(v -> {
                dismiss();
                rutina().nuevoEjercicio(b);
            });
        }
        vista.sinResultados.setVisibility(lista.isEmpty() ? View.VISIBLE : View.GONE);
        vista.catalogoScroll.setVisibility(lista.isEmpty() ? View.GONE : View.VISIBLE);
    }

    @StringRes static int nombreGrupo(Catalogo.Grupo g) {
        switch (g) {
            case PECHO: return R.string.grupo_pecho;
            case ESPALDA: return R.string.grupo_espalda;
            case PIERNAS: return R.string.grupo_piernas;
            case HOMBROS: return R.string.grupo_hombros;
            case BRAZOS: return R.string.grupo_brazos;
            case ABDOMEN: return R.string.grupo_abdomen;
            case CARDIO: return R.string.grupo_cardio;
            default: return R.string.natacion;
        }
    }

    @StringRes static int nombreEquipo(Catalogo.Equipo e) {
        switch (e) {
            case BARRA: return R.string.equipo_barra;
            case MANCUERNAS: return R.string.equipo_mancuernas;
            case MAQUINA: return R.string.equipo_maquina;
            case POLEA: return R.string.equipo_polea;
            case PESO_CORPORAL: return R.string.equipo_cuerpo;
            default: return R.string.equipo_piscina;
        }
    }
}
