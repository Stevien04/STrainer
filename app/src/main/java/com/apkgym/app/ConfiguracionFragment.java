package com.apkgym.app;

import android.os.Bundle;
import android.view.View;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import com.apkgym.app.databinding.FragmentConfiguracionBinding;

public class ConfiguracionFragment extends Fragment {
    public ConfiguracionFragment() { super(R.layout.fragment_configuracion); }

    @Override public void onViewCreated(@NonNull View raiz, @Nullable Bundle estado) {
        FragmentConfiguracionBinding vista = FragmentConfiguracionBinding.bind(raiz);
        vista.volver.setOnClickListener(v -> requireActivity().getOnBackPressedDispatcher().onBackPressed());
        marcar(vista, Apariencia.elegida(requireContext()));
        vista.temaCeleste.setOnClickListener(v -> elegir(vista, Apariencia.Tema.CELESTE));
        vista.temaNocturno.setOnClickListener(v -> elegir(vista, Apariencia.Tema.NOCTURNO));
    }

    private void elegir(FragmentConfiguracionBinding vista, Apariencia.Tema tema) {
        if (tema == Apariencia.elegida(requireContext())) return;
        marcar(vista, tema);
        Apariencia.elegir(requireContext(), tema);
    }

    private static void marcar(FragmentConfiguracionBinding vista, Apariencia.Tema tema) {
        boolean nocturno = tema == Apariencia.Tema.NOCTURNO;
        vista.temaCeleste.setSelected(!nocturno);
        vista.temaNocturno.setSelected(nocturno);
        vista.celesteEnUso.setVisibility(nocturno ? View.GONE : View.VISIBLE);
        vista.nocturnoEnUso.setVisibility(nocturno ? View.VISIBLE : View.GONE);
    }
}
