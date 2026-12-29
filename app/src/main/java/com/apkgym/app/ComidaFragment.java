package com.apkgym.app;

import android.os.Bundle;
import android.view.View;
import android.widget.LinearLayout;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import com.apkgym.app.databinding.FilaConsumoBinding;
import com.apkgym.app.databinding.FilaSnackBinding;
import com.apkgym.app.databinding.FragmentComidaBinding;
import com.apkgym.app.databinding.MacroBinding;
import com.apkgym.app.databinding.TarjetaComidaDiaBinding;
import com.apkgym.domain.Comida;
import com.apkgym.domain.Consumo;
import com.apkgym.domain.Eleccion;
import com.apkgym.domain.MetaNutricion;
import com.apkgym.domain.Nutrientes;
import com.apkgym.usecase.ResumenComida;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import java.util.List;

/** La comida de hoy contra la meta del día, y el agua que toca tomar. */
public class ComidaFragment extends Fragment {
    private FragmentComidaBinding vista;
    private ComidaViewModel modelo;

    public ComidaFragment() { super(R.layout.fragment_comida); }

    @Override public void onViewCreated(@NonNull View raiz, @Nullable Bundle estado) {
        vista = FragmentComidaBinding.bind(raiz);
        modelo = new ViewModelProvider(requireActivity()).get(ComidaViewModel.class);
        vista.macroProteina.macroNombre.setText(R.string.proteina);
        vista.macroCarbos.macroNombre.setText(R.string.carbos);
        vista.macroGrasa.macroNombre.setText(R.string.grasa);
        ((LinearLayout.LayoutParams) vista.macroGrasa.getRoot().getLayoutParams()).setMarginEnd(0);
        modelo.resumen().observe(getViewLifecycleOwner(), this::mostrar);
    }

    @Override public void onResume() {
        super.onResume();
        modelo.cargar();
    }

    @Override public void onDestroyView() {
        super.onDestroyView();
        vista = null;
    }

    private void mostrar(ResumenComida r) {
        vista.comidaFecha.setText(Formato.mayuscula(Formato.fecha(r.fecha(), "EEEE, d 'de' MMMM")));
        mostrarMeta(r);
        mostrarAgua(r);
        vista.comidas.removeAllViews();
        for (Comida c : Comida.values()) mostrarComida(r, c);
    }

    private void mostrarMeta(ResumenComida r) {
        boolean hayMeta = r.meta().isPresent();
        vista.metaDatos.setVisibility(hayMeta ? View.VISIBLE : View.GONE);
        vista.metaVacia.setVisibility(hayMeta ? View.GONE : View.VISIBLE);
        MainActivity actividad = (MainActivity) requireActivity();
        if (!hayMeta) {
            boolean faltaPeso = r.faltaPeso();
            vista.metaVaciaTitulo.setText(faltaPeso ? R.string.falta_peso_titulo : R.string.calcula_tu_meta);
            vista.metaVaciaDetalle.setText(faltaPeso ? R.string.falta_peso_detalle : R.string.calcula_detalle);
            vista.tarjetaMeta.setOnClickListener(v -> {
                if (faltaPeso) actividad.abrirPeso();
                else abrirMeta();
            });
            return;
        }
        vista.tarjetaMeta.setOnClickListener(v -> abrirMeta());
        MetaNutricion m = r.meta().get();
        Nutrientes t = r.total();
        vista.kcalComidas.setText(TextoComida.kcal(t.kcal()));
        vista.kcalMeta.setText(getString(R.string.kcal_de_meta, TextoComida.kcal(m.kcal())));
        vista.kcalBarra.setProgressCompat(proporcion(t.kcal(), m.kcal()), true);
        long resta = Math.round(m.kcal() - t.kcal());
        vista.kcalResta.setText(resta > 0 ? getString(R.string.te_quedan, TextoComida.kcal(resta))
                : resta < 0 ? getString(R.string.te_pasaste, TextoComida.kcal(-resta)) : getString(R.string.meta_justa));
        vista.kcalRango.setVisibility(r.margenKcal() < 10 ? View.GONE : View.VISIBLE);
        vista.kcalRango.setText(getString(R.string.total_rango, TextoComida.kcal(t.kcal() - r.margenKcal()), TextoComida.kcal(t.kcal() + r.margenKcal())));
        macro(vista.macroProteina, t.proteina(), m.proteina());
        macro(vista.macroCarbos, t.carbos(), m.carbos());
        macro(vista.macroGrasa, t.grasa(), m.grasa());
        vista.metaOrigen.setText(m.propia() ? R.string.meta_origen_propia : R.string.meta_origen_calculada);
        vista.tarjetaMeta.setContentDescription(getString(R.string.tu_meta_diaria) + ". " + vista.kcalComidas.getText() + " "
                + vista.kcalMeta.getText() + ". " + vista.kcalResta.getText());
    }

    private void macro(MacroBinding b, double llevas, int meta) {
        b.macroValor.setText(getString(R.string.macro_valor, Math.round(llevas), meta));
        b.macroBarra.setProgressCompat(proporcion(llevas, meta), true);
    }

    private static int proporcion(double valor, double meta) {
        return meta <= 0 ? 0 : (int) Math.min(1000, Math.round(valor / meta * 1000));
    }

    private void mostrarAgua(ResumenComida r) {
        vista.aguaTotal.setText(TextoComida.agua(requireContext(), r.metaVasos()));
        vista.aguaVasos.setText(r.faltaPeso() ? getString(R.string.agua_sin_peso) : getString(R.string.agua_segun_peso, r.metaVasos()));
    }

    private void mostrarComida(ResumenComida r, Comida c) {
        if (c.opcional() && !r.anotada(c)) {
            FilaSnackBinding snack = FilaSnackBinding.inflate(getLayoutInflater(), vista.comidas, true);
            snack.snackNombre.setText(TextoComida.nombre(c));
            snack.getRoot().setOnClickListener(v -> abrirAlimentos(c));
            return;
        }
        TarjetaComidaDiaBinding tarjeta = TarjetaComidaDiaBinding.inflate(getLayoutInflater(), vista.comidas, true);
        if (c.opcional()) {
            tarjeta.getRoot().setBackgroundResource(R.drawable.fondo_snack);
            ((LinearLayout.LayoutParams) tarjeta.getRoot().getLayoutParams()).topMargin = 0;
        } else if (c.ordinal() + 1 < Comida.values().length && Comida.values()[c.ordinal() + 1].opcional()) {
            tarjeta.getRoot().setBackgroundResource(R.drawable.fondo_tarjeta_arriba);
        }
        String nombre = getString(TextoComida.nombre(c));
        tarjeta.comidaNombre.setText(nombre);
        List<Consumo> lista = r.porComida().get(c);
        tarjeta.comidaKcal.setText(lista.isEmpty() ? getString(R.string.pendiente) : getString(R.string.kcal_valor, TextoComida.kcal(r.de(c).kcal())));
        for (Consumo consumo : lista) {
            FilaConsumoBinding fila = FilaConsumoBinding.inflate(getLayoutInflater(), tarjeta.comidaLista, true);
            Miniaturas.cargarAlimento(requireContext(), consumo.alimento(), fila.consumoFoto);
            fila.consumoNombre.setText(consumo.alimento());
            boolean pesado = consumo.eleccion().filter(Eleccion::conBalanza).isPresent();
            String cuanto = pesado || consumo.porciones() == 1 ? consumo.porcion()
                    : getString(R.string.consumo_cuanto, TextoComida.porciones(consumo.porciones()), consumo.porcion());
            fila.consumoDetalle.setText(getString(R.string.consumo_detalle, cuanto, Math.round(consumo.nutrientes().proteina())));
            fila.consumoKcal.setText(TextoComida.kcal(consumo.nutrientes().kcal()));
            fila.getRoot().setOnClickListener(v -> abrirAnotado(consumo, nombre));
        }
        tarjeta.comidaAgregar.setContentDescription(getString(R.string.agregar_a, nombre.toLowerCase(Formato.ES)));
        tarjeta.comidaAgregar.setOnClickListener(v -> abrirAlimentos(c));
    }

    private void abrirAlimentos(Comida c) {
        if (getChildFragmentManager().findFragmentByTag("alimentos") == null)
            AlimentosDialog.para(c).show(getChildFragmentManager(), "alimentos");
    }

    /** Se vuelve a medir; lo anotado con versiones anteriores solo se puede quitar. */
    private void abrirAnotado(Consumo consumo, String nombreComida) {
        if (PorcionDialog.corregible(consumo)) {
            if (getChildFragmentManager().findFragmentByTag("porcion") == null)
                PorcionDialog.corregir(consumo).show(getChildFragmentManager(), "porcion");
            return;
        }
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(getString(R.string.quitar_consumo_titulo, consumo.alimento()))
                .setMessage(getString(R.string.quitar_consumo_texto, nombreComida.toLowerCase(Formato.ES)))
                .setNegativeButton(R.string.cancelar, null)
                .setPositiveButton(R.string.quitar, (d, w) -> modelo.quitar(consumo.id()))
                .show();
    }

    private void abrirMeta() {
        if (getChildFragmentManager().findFragmentByTag("meta") == null) new MetaComidaDialog().show(getChildFragmentManager(), "meta");
    }
}
