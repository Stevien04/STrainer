package com.apkgym.app;

import android.os.Bundle;
import android.view.View;
import android.widget.LinearLayout;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import com.apkgym.app.databinding.DiaComidaBinding;
import com.apkgym.app.databinding.FilaConsumoBinding;
import com.apkgym.app.databinding.FilaSnackBinding;
import com.apkgym.app.databinding.FragmentComidaBinding;
import com.apkgym.app.databinding.MacroBinding;
import com.apkgym.app.databinding.TarjetaComidaDiaBinding;
import com.apkgym.domain.Comida;
import com.apkgym.domain.Consumo;
import com.apkgym.domain.MetaNutricion;
import com.apkgym.domain.Nutrientes;
import com.apkgym.usecase.DiaComida;
import com.apkgym.usecase.ResumenComida;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import java.time.LocalDate;
import java.util.ArrayDeque;
import java.util.List;

/** La comida del día elegido contra la meta, su semana y el agua que toca tomar hoy. */
public class ComidaFragment extends Fragment {
    private FragmentComidaBinding vista;
    private ComidaViewModel modelo;
    /** Lo que está en pantalla; null mientras carga. */
    @Nullable private DiaComida dia;
    /** Pasos de la primera carga que faltan. */
    private final ArrayDeque<Runnable> pasos = new ArrayDeque<>();
    private int totalPasos;

    public ComidaFragment() { super(R.layout.fragment_comida); }

    @Override public void onViewCreated(@NonNull View raiz, @Nullable Bundle estado) {
        vista = FragmentComidaBinding.bind(raiz);
        modelo = new ViewModelProvider(requireActivity()).get(ComidaViewModel.class);
        vista.macroProteina.macroNombre.setText(R.string.proteina);
        vista.macroCarbos.macroNombre.setText(R.string.carbos);
        vista.macroGrasa.macroNombre.setText(R.string.grasa);
        ((LinearLayout.LayoutParams) vista.macroGrasa.getRoot().getLayoutParams()).setMarginEnd(0);
        vista.semanaAnterior.setOnClickListener(v -> moverSemana(-7));
        vista.semanaSiguiente.setOnClickListener(v -> moverSemana(7));
        dia = null;
        modelo.dia().observe(getViewLifecycleOwner(), this::recibir);
    }

    /** Al entrar en la pestaña se empieza por hoy. */
    @Override public void onCreate(@Nullable Bundle estado) {
        super.onCreate(estado);
        if (estado == null) new ViewModelProvider(requireActivity()).get(ComidaViewModel.class).empezarPorHoy();
    }

    @Override public void onResume() {
        super.onResume();
        modelo.cargar();
    }

    @Override public void onDestroyView() {
        super.onDestroyView();
        pasos.clear();
        vista = null;
    }

    private void moverSemana(int dias) {
        DiaComida d = modelo.dia().getValue();
        if (d != null) modelo.elegir(d.resumen().fecha().plusDays(dias));
    }

    /** La primera vez se arma por partes, con la barra de carga; después solo se redibuja si algo cambió. */
    private void recibir(@Nullable DiaComida d) {
        if (d == null || d.equals(dia)) return;
        boolean primera = dia == null || !pasos.isEmpty();
        dia = d;
        if (primera) cargarPorPartes(d);
        else mostrar(d);
    }

    /** Una parte por vuelta: así la pantalla sigue moviéndose mientras se arma. */
    private void cargarPorPartes(DiaComida d) {
        boolean enMarcha = !pasos.isEmpty();
        pasos.clear();
        vista.comidas.removeAllViews();
        pasos.add(() -> mostrarSemana(d));
        pasos.add(() -> mostrarDia(d));
        for (Comida c : Comida.values()) pasos.add(() -> mostrarComida(d.resumen(), c));
        totalPasos = pasos.size();
        if (!enMarcha) vista.getRoot().post(this::siguientePaso);
    }

    private void siguientePaso() {
        if (vista == null || pasos.isEmpty()) return;
        pasos.remove().run();
        vista.comidaCarga.setProgressCompat(100 * (totalPasos - pasos.size()) / totalPasos, false);
        if (!pasos.isEmpty()) {
            vista.getRoot().post(this::siguientePaso);
            return;
        }
        vista.comidaCarga.setVisibility(View.INVISIBLE);
        vista.comidaContenido.setAlpha(0);
        vista.comidaContenido.setVisibility(View.VISIBLE);
        vista.comidaContenido.animate().alpha(1).setDuration(160);
    }

    private void mostrar(DiaComida d) {
        mostrarSemana(d);
        mostrarDia(d);
        vista.comidas.removeAllViews();
        for (Comida c : Comida.values()) mostrarComida(d.resumen(), c);
    }

    private void mostrarDia(DiaComida d) {
        ResumenComida r = d.resumen();
        vista.tarjetaAgua.setVisibility(d.esHoy() ? View.VISIBLE : View.GONE);
        vista.comidaFecha.setText(Formato.mayuscula(Formato.fecha(r.fecha(), "EEEE, d 'de' MMMM")));
        mostrarMeta(r);
        mostrarAgua(r);
    }

    /** Como los entrenamientos: círculo lleno si anotaste comida, con borde si es hoy y falta, gris si no hay nada. */
    private void mostrarSemana(DiaComida d) {
        boolean actual = !d.lunes().plusDays(6).isBefore(d.hoy());
        vista.semanaTitulo.setText(actual ? getString(R.string.semana_actual)
                : getString(R.string.semana_entre, Formato.fecha(d.lunes(), "d MMM"), Formato.fecha(d.lunes().plusDays(6), "d MMM")));
        vista.semanaSiguiente.setVisibility(actual ? View.INVISIBLE : View.VISIBLE);
        vista.semanaDias.removeAllViews();
        for (int i = 0; i < 7; i++) {
            LocalDate fecha = d.lunes().plusDays(i);
            boolean anotado = d.semana().containsKey(fecha), futuro = fecha.isAfter(d.hoy()), elegido = fecha.equals(d.resumen().fecha());
            boolean falta = !anotado && fecha.equals(d.hoy());
            DiaComidaBinding b = DiaComidaBinding.inflate(getLayoutInflater(), vista.semanaDias, true);
            b.diaLetra.setText(Formato.letraDia(fecha));
            b.diaLetra.setBackgroundResource(anotado ? R.drawable.circulo_hecho : falta ? R.drawable.circulo_plan : R.drawable.circulo_descanso);
            b.diaLetra.setTextColor(requireContext().getColor(anotado ? R.color.sobre_principal : falta ? R.color.cian_profundo : R.color.tinta_suave));
            b.diaMarca.setVisibility(elegido ? View.VISIBLE : View.INVISIBLE);
            b.getRoot().setSelected(elegido);
            b.getRoot().setAlpha(futuro ? 0.45f : 1);
            b.getRoot().setEnabled(!futuro);
            String nombre = Formato.mayuscula(Formato.fecha(fecha, "EEEE d"));
            b.getRoot().setContentDescription(anotado ? nombre + ", " + totales(d.semana().get(fecha)) : getString(R.string.dia_sin_comida, nombre));
            if (!futuro) b.getRoot().setOnClickListener(v -> modelo.elegir(fecha));
        }
    }

    private String totales(Nutrientes n) { return getString(R.string.kcal_y_proteina, TextoComida.kcal(n.kcal()), Math.round(n.proteina())); }

    private String llevas(ResumenComida r) {
        return dia.esHoy() ? getString(R.string.hoy_llevas) : getString(R.string.ese_dia_comiste, Formato.fecha(r.fecha(), "EEEE"));
    }

    private void mostrarMeta(ResumenComida r) {
        boolean hayMeta = r.meta().isPresent();
        vista.metaDatos.setVisibility(hayMeta ? View.VISIBLE : View.GONE);
        vista.metaVacia.setVisibility(hayMeta ? View.GONE : View.VISIBLE);
        MainActivity actividad = (MainActivity) requireActivity();
        if (!hayMeta) {
            boolean faltaPeso = r.faltaPeso(), hay = r.total().kcal() > 0;
            vista.totalSinMeta.setVisibility(hay ? View.VISIBLE : View.GONE);
            vista.metaVaciaEtiqueta.setVisibility(hay ? View.GONE : View.VISIBLE);
            vista.metaVaciaTitulo.setTextSize(hay ? 16 : 22);
            vista.totalEtiqueta.setText(llevas(r));
            vista.totalKcal.setText(TextoComida.kcal(r.total().kcal()));
            vista.totalProteina.setText(String.valueOf(Math.round(r.total().proteina())));
            vista.tarjetaMeta.setContentDescription(hay ? llevas(r) + " " + totales(r.total()) + ". " + getString(faltaPeso ? R.string.falta_peso_titulo : R.string.calcula_tu_meta) : null);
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
        vista.metaEtiqueta.setText(llevas(r));
        vista.kcalComidas.setText(TextoComida.kcal(t.kcal()));
        vista.kcalMeta.setText(getString(R.string.kcal_de_meta, TextoComida.kcal(m.kcal())));
        vista.kcalBarra.setProgressCompat(proporcion(t.kcal(), m.kcal()), true);
        long resta = Math.round(m.kcal() - t.kcal());
        vista.kcalResta.setText(resta > 0 ? getString(dia.esHoy() ? R.string.te_quedan : R.string.te_faltaron, TextoComida.kcal(resta))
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
        tarjeta.comidaKcal.setText(lista.isEmpty() ? getString(dia.esHoy() ? R.string.pendiente : R.string.sin_anotar) : totales(r.de(c)));
        for (Consumo consumo : lista) {
            FilaConsumoBinding fila = FilaConsumoBinding.inflate(getLayoutInflater(), tarjeta.comidaLista, true);
            Miniaturas.cargarAlimento(requireContext(), consumo.alimento(), fila.consumoFoto);
            fila.consumoNombre.setText(consumo.alimento());
            fila.consumoDetalle.setText(getString(R.string.consumo_detalle, TextoComida.cuanto(requireContext(), consumo), Math.round(consumo.nutrientes().proteina())));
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
