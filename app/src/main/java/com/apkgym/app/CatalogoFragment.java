package com.apkgym.app;

import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.view.inputmethod.InputMethodManager;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.DividerItemDecoration;
import com.apkgym.app.databinding.FilaCatalogoFotoBinding;
import com.apkgym.app.databinding.FragmentCatalogoBinding;
import com.apkgym.domain.Catalogo;
import com.apkgym.domain.PerfilEntreno;
import com.apkgym.usecase.ResumenEntreno;
import com.google.android.material.chip.Chip;
import java.util.List;

/** Todo el catálogo para explorar: buscar, filtrar por grupo y ver cómo se hace cada ejercicio. */
public class CatalogoFragment extends Fragment implements ConResumen {
    private static final String BUSCAR = "buscar", GRUPO = "grupo";

    private FragmentCatalogoBinding vista;
    @Nullable private ResumenEntreno resumen;
    private Catalogo.Grupo grupo;
    private ListaRapida<Catalogo.Base, FilaCatalogoFotoBinding> lista;
    private boolean buscando;
    private PerfilEntreno.Disciplina disciplina = PerfilEntreno.Disciplina.GYM;

    public CatalogoFragment() { super(R.layout.fragment_catalogo); }

    /** Con {@code buscar} abre con el teclado listo para escribir. */
    static CatalogoFragment para(boolean buscar) {
        CatalogoFragment f = new CatalogoFragment();
        Bundle a = new Bundle();
        a.putBoolean(BUSCAR, buscar);
        f.setArguments(a);
        return f;
    }

    @Override public void onViewCreated(@NonNull View raiz, @Nullable Bundle estado) {
        vista = FragmentCatalogoBinding.bind(raiz);
        lista = ListaRapida.en(vista.lista, FilaCatalogoFotoBinding::inflate, this::llenar);
        DividerItemDecoration separador = new DividerItemDecoration(requireContext(), DividerItemDecoration.VERTICAL);
        separador.setDrawable(requireContext().getDrawable(R.drawable.separador));
        vista.lista.addItemDecoration(separador);
        vista.volver.setOnClickListener(v -> requireActivity().getOnBackPressedDispatcher().onBackPressed());
        EntrenoViewModel entreno = new ViewModelProvider(requireActivity()).get(EntrenoViewModel.class);
        resumen = entreno.resumen().getValue() == null ? null : entreno.resumen().getValue().orElse(null);
        if (resumen != null) disciplina = resumen.perfil().disciplina();
        grupo = estado == null ? Catalogo.grupoInicial(disciplina) : Catalogo.Grupo.valueOf(estado.getString(GRUPO));

        for (Catalogo.Grupo g : Catalogo.Grupo.values()) {
            Chip chip = (Chip) getLayoutInflater().inflate(R.layout.chip_grupo, vista.grupos, false);
            chip.setId(View.generateViewId());
            chip.setText(CatalogoDialog.nombreGrupo(g));
            chip.setTag(g);
            vista.grupos.addView(chip);
            if (g == grupo) chip.setChecked(true);
        }
        vista.grupos.setOnCheckedStateChangeListener((grupoChips, ids) -> {
            if (ids.isEmpty()) return;
            grupo = (Catalogo.Grupo) grupoChips.findViewById(ids.get(0)).getTag();
            vista.buscar.setText(null);
            mostrar();
        });
        vista.buscar.addTextChangedListener(Escucha.alCambiar(this::mostrar));
        mostrar();
        vista.gruposBarra.post(() -> {
            if (vista == null) return;
            for (int i = 0; i < vista.grupos.getChildCount(); i++) {
                View c = vista.grupos.getChildAt(i);
                if (c.getTag() == grupo) vista.gruposBarra.scrollTo(Math.max(0, c.getLeft() - c.getWidth()), 0);
            }
        });

        if (estado == null && requireArguments().getBoolean(BUSCAR)) {
            vista.buscar.requestFocus();
            vista.buscar.post(() -> {
                if (vista == null) return;
                InputMethodManager teclado = requireContext().getSystemService(InputMethodManager.class);
                if (teclado != null) teclado.showSoftInput(vista.buscar, InputMethodManager.SHOW_IMPLICIT);
            });
        }
    }

    @Override public void onSaveInstanceState(@NonNull Bundle estado) {
        super.onSaveInstanceState(estado);
        if (grupo != null) estado.putString(GRUPO, grupo.name());
    }

    @Override public void onDestroyView() {
        super.onDestroyView();
        vista = null;
    }

    @Nullable @Override public ResumenEntreno resumen() { return resumen; }

    private void mostrar() {
        CharSequence texto = vista.buscar.getText();
        boolean antes = buscando;
        buscando = texto != null && texto.toString().trim().length() > 0;
        List<Catalogo.Base> encontrados = buscando ? Catalogo.buscar(texto.toString()) : Catalogo.de(grupo, disciplina);

        vista.cuenta.setText(getResources().getQuantityString(R.plurals.ejercicios_cuenta, encontrados.size(), encontrados.size()));
        vista.lista.setVisibility(encontrados.isEmpty() ? View.GONE : View.VISIBLE);
        vista.sinResultados.setVisibility(encontrados.isEmpty() ? View.VISIBLE : View.GONE);
        if (antes != buscando) lista.mostrar(List.of()); // el detalle cambia aunque salgan los mismos
        lista.mostrar(encontrados);
        vista.lista.scrollToPosition(0);
    }

    private void llenar(FilaCatalogoFotoBinding fila, Catalogo.Base b) {
        fila.nombre.setText(b.nombre());
        String equipo = getString(CatalogoDialog.nombreEquipo(b.equipo()));
        fila.detalle.setText(buscando ? getString(CatalogoDialog.nombreGrupo(b.grupo())) + " · " + equipo : equipo);
        boolean conFoto = Miniaturas.tiene(b.nombre());
        fila.miniatura.setScaleType(conFoto ? ImageView.ScaleType.CENTER_CROP : ImageView.ScaleType.CENTER);
        if (conFoto) Miniaturas.cargar(requireContext(), b.nombre(), fila.miniatura);
        else {
            fila.miniatura.setTag(R.id.miniatura, null); // que no llegue la foto de la fila anterior
            fila.miniatura.setImageResource(R.drawable.ic_ver_tecnica);
        }
        fila.getRoot().setContentDescription(getString(R.string.ver_tecnica, b.nombre()));
        fila.getRoot().setOnClickListener(v -> {
            if (getChildFragmentManager().findFragmentByTag("tecnica") == null)
                TecnicaDialog.de(b, false).show(getChildFragmentManager(), "tecnica");
        });
    }
}
