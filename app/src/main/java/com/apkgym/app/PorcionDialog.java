package com.apkgym.app;

import android.app.Dialog;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.DialogFragment;
import androidx.lifecycle.ViewModelProvider;
import com.apkgym.app.databinding.DialogoPorcionBinding;
import com.apkgym.domain.Alimento;
import com.apkgym.domain.CatalogoAlimentos;
import com.apkgym.domain.Comida;
import com.apkgym.domain.Consumo;
import com.apkgym.domain.Eleccion;
import com.apkgym.domain.Medida;
import com.apkgym.domain.Nutrientes;
import com.apkgym.usecase.ResumenComida;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import java.util.List;
import java.util.function.IntConsumer;

/**
 * Mide un alimento por lo que se ve: parte, cocción, tamaño y cuántos. Nunca exige el peso; la balanza es opcional.
 * Sirve para agregar y para corregir algo ya anotado.
 */
public class PorcionDialog extends DialogFragment {
    private static final String COMIDA = "comida", ALIMENTO = "alimento", CONSUMO = "consumo", ELECCION = "eleccion", PESANDO = "pesando";

    private DialogoPorcionBinding vista;
    private Alimento alimento;
    private Eleccion eleccion;
    /** Con la balanza abierta pero sin un peso válido todavía no se puede guardar. */
    private boolean pesando, crudo;

    static PorcionDialog para(Comida comida, String alimento) {
        PorcionDialog d = new PorcionDialog();
        Bundle a = new Bundle();
        a.putString(COMIDA, comida.name());
        a.putString(ALIMENTO, alimento);
        d.setArguments(a);
        return d;
    }

    static PorcionDialog corregir(Consumo c) {
        PorcionDialog d = para(c.comida(), c.alimento());
        d.requireArguments().putLong(CONSUMO, c.id());
        return d;
    }

    /** Lo anotado con versiones anteriores, o con opciones que el catálogo ya no tiene, no se puede volver a abrir. */
    static boolean corregible(Consumo c) {
        return c.eleccion().isPresent() && CatalogoAlimentos.conNombre(c.alimento()).filter(a -> a.admite(c.eleccion().get())).isPresent();
    }

    @NonNull @Override public Dialog onCreateDialog(@Nullable Bundle estado) {
        ComidaViewModel modelo = new ViewModelProvider(requireActivity()).get(ComidaViewModel.class);
        Comida comida = Comida.valueOf(requireArguments().getString(COMIDA));
        alimento = CatalogoAlimentos.conNombre(requireArguments().getString(ALIMENTO)).orElseThrow();
        Consumo anotado = buscar(modelo.dia().getValue() == null ? null : modelo.dia().getValue().resumen(), requireArguments().getLong(CONSUMO));
        eleccion = estado != null ? (Eleccion) estado.getSerializable(ELECCION)
                : anotado != null ? anotado.eleccion().orElse(alimento.inicial()) : alimento.inicial();
        pesando = estado != null ? estado.getBoolean(PESANDO) : eleccion.conBalanza();
        crudo = eleccion.crudo();

        vista = DialogoPorcionBinding.inflate(getLayoutInflater());
        Miniaturas.cargarAlimento(requireContext(), alimento.nombre(), vista.porcionFoto);
        String credito = FotosAlimento.credito(requireContext(), alimento.nombre());
        vista.fotoCredito.setText(credito == null ? "" : getString(R.string.foto_credito, credito));
        opciones(vista.preguntaForma, vista.grupoForma, alimento.preguntaForma(), alimento.formas().stream().map(Alimento.Forma::nombre).toList(),
                eleccion.forma(), i -> eleccion = eleccion.conForma(i));
        opciones(vista.preguntaModo, vista.grupoModo, alimento.preguntaModo(), alimento.modos(), eleccion.modo(), i -> eleccion = eleccion.conModo(i));
        opciones(vista.preguntaTamano, vista.grupoTamano, alimento.preguntaTamano(), alimento.tamanos().stream().map(Alimento.Tamano::nombre).toList(),
                eleccion.tamano(), i -> eleccion = eleccion.conTamano(i));
        chips(vista.grupoCrudo, List.of(getString(R.string.pesado_cocido), getString(R.string.pesado_crudo)), crudo ? 1 : 0, i -> {
            crudo = i == 1;
            leerGramos();
        });
        vista.grupoCrudo.setVisibility(alimento.rendimiento() > 0 ? View.VISIBLE : View.GONE);
        vista.menos.setOnClickListener(v -> cambiar(eleccion.cantidad() > 1 ? eleccion.cantidad() - 0.5 : eleccion.cantidad() - 0.25));
        vista.mas.setOnClickListener(v -> cambiar(eleccion.cantidad() < 1 ? eleccion.cantidad() + 0.25 : eleccion.cantidad() + 0.5));
        if (eleccion.conBalanza()) vista.gramos.setText(String.valueOf(Math.round(eleccion.gramos())));
        vista.gramos.addTextChangedListener(Escucha.alCambiar(this::leerGramos));
        vista.usarBalanza.setOnClickListener(v -> {
            pesando = !pesando;
            leerGramos();
            if (pesando) vista.gramos.requestFocus();
        });

        MaterialAlertDialogBuilder b = new MaterialAlertDialogBuilder(requireContext())
                .setTitle(alimento.nombre())
                .setView(vista.getRoot())
                .setNegativeButton(R.string.cancelar, null);
        if (anotado == null) {
            b.setPositiveButton(R.string.agregar, (d, w) -> modelo.agregar(comida, alimento, eleccion));
        } else {
            b.setPositiveButton(R.string.guardar, (d, w) -> modelo.corregir(anotado, alimento, eleccion));
            b.setNeutralButton(R.string.quitar, (d, w) -> modelo.quitar(anotado.id()));
        }
        AlertDialog dialogo = b.create();
        dialogo.setOnShowListener(d -> mostrar());
        mostrar();
        return dialogo;
    }

    @Override public void onSaveInstanceState(@NonNull Bundle estado) {
        super.onSaveInstanceState(estado);
        estado.putSerializable(ELECCION, eleccion);
        estado.putBoolean(PESANDO, pesando);
    }

    @Nullable private static Consumo buscar(@Nullable ResumenComida r, long id) {
        if (r == null || id == 0) return null;
        for (List<Consumo> lista : r.porComida().values()) for (Consumo c : lista) if (c.id() == id) return c;
        return null;
    }

    private void opciones(TextView titulo, ChipGroup grupo, String pregunta, List<String> nombres, int marcada, IntConsumer alElegir) {
        titulo.setText(pregunta);
        if (nombres.size() > 1) chips(grupo, nombres, marcada, alElegir);
    }

    private void chips(ChipGroup grupo, List<String> nombres, int marcada, IntConsumer alElegir) {
        for (int i = 0; i < nombres.size(); i++) {
            Chip chip = (Chip) getLayoutInflater().inflate(R.layout.chip_grupo, grupo, false);
            chip.setId(View.generateViewId());
            chip.setText(nombres.get(i));
            chip.setTag(i);
            // Los elige onCreateDialog según la elección guardada, no el id, que cambia al girar.
            chip.setSaveEnabled(false);
            grupo.addView(chip);
            if (i == marcada) chip.setChecked(true);
        }
        grupo.setOnCheckedStateChangeListener((g, ids) -> {
            if (ids.isEmpty()) return;
            alElegir.accept((int) g.findViewById(ids.get(0)).getTag());
            mostrar();
        });
    }

    private void cambiar(double cantidad) {
        if (!Consumo.porcionesValidas(cantidad)) return;
        eleccion = eleccion.conCantidad(cantidad);
        mostrar();
    }

    private void leerGramos() {
        double g = 0;
        try {
            g = Double.parseDouble(String.valueOf(vista.gramos.getText()));
        } catch (NumberFormatException vacio) { /* aún no escribe nada */ }
        eleccion = pesando && Eleccion.gramosValidos(g) ? eleccion.pesado(g, crudo) : eleccion.sinBalanza();
        mostrar();
    }

    private void mostrar() {
        boolean falta = pesando && !eleccion.conBalanza();
        ver(vista.preguntaForma, vista.grupoForma, alimento.formas().size() > 1 && (!pesando || alimento.formaCambiaComposicion()));
        ver(vista.preguntaModo, vista.grupoModo, alimento.modos().size() > 1);
        ver(vista.preguntaTamano, vista.grupoTamano, !alimento.tamanos().isEmpty() && !pesando);
        vista.cajaCantidad.setVisibility(pesando ? View.GONE : View.VISIBLE);
        vista.cajaBalanza.setVisibility(pesando ? View.VISIBLE : View.GONE);
        vista.usarBalanza.setText(pesando ? R.string.no_tengo_balanza : R.string.tengo_balanza);

        double cantidad = eleccion.cantidad();
        vista.porciones.setText(TextoComida.porciones(cantidad));
        vista.porcionesTexto.setText(cantidad > 1 ? alimento.unidad().varias() : alimento.unidad().una());
        vista.menos.setEnabled(Consumo.porcionesValidas(cantidad - 0.25));
        vista.mas.setEnabled(Consumo.porcionesValidas(cantidad + 0.5));

        AlertDialog dialogo = (AlertDialog) getDialog();
        if (dialogo != null && dialogo.getButton(AlertDialog.BUTTON_POSITIVE) != null) dialogo.getButton(AlertDialog.BUTTON_POSITIVE).setEnabled(!falta);
        vista.porcionKcal.setText(falta ? getString(R.string.escribe_el_peso) : "");
        for (View v : new View[]{vista.porcionRango, vista.porcionProteina, vista.porcionMacros, vista.porcionAviso}) v.setVisibility(falta ? View.GONE : View.VISIBLE);
        if (falta) return;

        Medida m = alimento.medir(eleccion);
        Nutrientes n = m.nutrientes();
        vista.porcionKcal.setText(getString(R.string.unas_kcal, TextoComida.kcal(n.kcal())));
        vista.porcionRango.setText(getString(R.string.entre_kcal, TextoComida.kcal(n.kcal() * (1 - m.margen())), TextoComida.kcal(n.kcal() * (1 + m.margen()))));
        vista.porcionRango.setVisibility(n.kcal() < 10 ? View.GONE : View.VISIBLE);
        long desde = Math.round(n.proteina() * (1 - m.margen())), hasta = Math.round(n.proteina() * (1 + m.margen()));
        vista.porcionProteina.setText(desde == hasta ? getString(R.string.proteina_simple, TextoComida.gramos(n.proteina()))
                : getString(R.string.proteina_rango, TextoComida.gramos(n.proteina()), desde, hasta));
        vista.porcionMacros.setText(getString(R.string.carbos_y_grasa, TextoComida.gramos(n.carbos()), TextoComida.gramos(n.grasa())));
        boolean dudosa = alimento.formas().get(eleccion.forma()).margenExtra() > 0;
        vista.porcionAviso.setVisibility(dudosa || alimento.estimado() ? View.VISIBLE : View.GONE);
        vista.porcionAviso.setText(dudosa ? R.string.aviso_elige_parte : R.string.aviso_estimado);
    }

    private static void ver(View titulo, View grupo, boolean si) {
        titulo.setVisibility(si ? View.VISIBLE : View.GONE);
        grupo.setVisibility(si ? View.VISIBLE : View.GONE);
    }
}
