package com.apkgym.app;

import android.os.Bundle;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import com.apkgym.app.databinding.FragmentProgresoBinding;
import com.apkgym.domain.Rango;
import com.apkgym.domain.RegistroPeso;
import com.apkgym.usecase.ResumenProgreso;
import com.apkgym.usecase.ResumenProgreso.Barra;
import com.apkgym.usecase.ResumenEntreno;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/** Peso, constancia y comida de los últimos 7 días, 30 días o 3 meses. */
public class ProgresoFragment extends Fragment {
    private FragmentProgresoBinding vista;
    private ProgresoViewModel modelo;
    /** Días de la semana con rutina, para los círculos de la semana. */
    private Set<DayOfWeek> diasConRutina = EnumSet.noneOf(DayOfWeek.class);
    @Nullable private ResumenProgreso ultimo;
    private double metaKg = Double.NaN;

    public ProgresoFragment() { super(R.layout.fragment_progreso); }

    @Override public void onViewCreated(@NonNull View raiz, @Nullable Bundle estado) {
        vista = FragmentProgresoBinding.bind(raiz);
        modelo = new ViewModelProvider(requireActivity()).get(ProgresoViewModel.class);
        vista.rangos.check(modelo.rango() == Rango.SEMANA ? R.id.rango_semana : modelo.rango() == Rango.MES ? R.id.rango_mes : R.id.rango_trimestre);
        vista.rangos.addOnButtonCheckedListener((g, id, marcado) -> {
            if (!marcado) return;
            modelo.cargar(id == R.id.rango_semana ? Rango.SEMANA : id == R.id.rango_mes ? Rango.MES : Rango.TRIMESTRE);
        });
        vista.tarjetaReporte.setOnClickListener(v -> {
            if (getChildFragmentManager().findFragmentByTag("reporte") == null)
                ReporteDialog.con(modelo.rango()).show(getChildFragmentManager(), "reporte");
        });
        vista.tarjetaPesoProgreso.setOnClickListener(v -> ((MainActivity) requireActivity()).abrirPeso());

        EntrenoViewModel entreno = new ViewModelProvider(requireActivity()).get(EntrenoViewModel.class);
        entreno.resumen().observe(getViewLifecycleOwner(), r -> {
            diasConRutina = EnumSet.noneOf(DayOfWeek.class);
            r.map(ResumenEntreno::rutinas).ifPresent(l -> l.forEach(x -> diasConRutina.addAll(x.dias())));
            if (ultimo != null) mostrarEntreno(ultimo);
        });
        entreno.cargar();
        PesoViewModel peso = new ViewModelProvider(requireActivity()).get(PesoViewModel.class);
        peso.resumen().observe(getViewLifecycleOwner(), r -> {
            metaKg = r.map(x -> x.perfil().metaKg()).orElse(Double.NaN);
            if (ultimo != null) mostrarPeso(ultimo);
        });
        peso.cargar();
        modelo.resumen().observe(getViewLifecycleOwner(), this::mostrar);
    }

    @Override public void onResume() {
        super.onResume();
        modelo.cargar(modelo.rango());
    }

    @Override public void onDestroyView() {
        super.onDestroyView();
        vista = null;
    }

    private void mostrar(ResumenProgreso r) {
        ultimo = r;
        vista.progresoRango.setText(getString(R.string.rango_fechas, Formato.fecha(r.desde(), "d 'de' MMMM"), Formato.fecha(r.hoy(), "d 'de' MMMM")));
        mostrarPeso(r);
        mostrarEntreno(r);
        mostrarComida(r);
    }

    private void mostrarPeso(ResumenProgreso r) {
        List<RegistroPeso> registros = r.peso().registros();
        boolean hay = r.peso().cambioKg().isPresent();
        vista.pesoCambio.setText(hay ? Formato.conSigno(r.peso().cambioKg().getAsDouble()) + " kg" : getString(R.string.sin_cambio_peso));
        vista.pesoCambioNota.setText(hay ? getString(R.string.en_dias, r.rango().dias) : "");
        vista.pesoGrafica.setVisibility(hay ? View.VISIBLE : View.GONE);
        if (hay) {
            List<Double> kg = new ArrayList<>();
            List<String> etiquetas = new ArrayList<>();
            int cada = Math.max(1, (int) Math.ceil(registros.size() / 7.0));
            for (int i = 0; i < registros.size(); i++) {
                kg.add(registros.get(i).kg());
                boolean mostrarla = (registros.size() - 1 - i) % cada == 0;
                etiquetas.add(!mostrarla ? "" : r.rango() == Rango.SEMANA ? Formato.letraDia(registros.get(i).fecha())
                        : Formato.fecha(registros.get(i).fecha(), "d/M"));
            }
            vista.pesoGrafica.mostrar(kg, etiquetas);
        }
        if (!hay) vista.pesoDetalle.setText(R.string.peso_pocos_registros);
        else if (!Double.isNaN(metaKg))
            vista.pesoDetalle.setText(getString(R.string.peso_actual_meta, Formato.decimal(registros.get(registros.size() - 1).kg()), Formato.corto(metaKg)));
        else vista.pesoDetalle.setText("");
    }

    private void mostrarEntreno(ResumenProgreso r) {
        ResumenProgreso.Entreno e = r.entreno();
        int hechos = e.hechos().size();
        vista.entrenoCumplido.setText(e.planificados() > 0 ? getString(R.string.sesiones_de, hechos, e.planificados())
                : getString(R.string.sesiones_hechas, hechos));
        vista.entrenoRacha.setText(e.hayPerfil() ? getString(R.string.racha_minutos, e.racha(), Formato.duracion(e.minutos())) : getString(R.string.sin_perfil_progreso));
        boolean semana = r.rango() == Rango.SEMANA;
        vista.entrenoDias.setVisibility(semana ? View.VISIBLE : View.GONE);
        vista.entrenoBarras.setVisibility(semana ? View.GONE : View.VISIBLE);
        if (semana) mostrarDias(r);
        else {
            List<Double> valores = new ArrayList<>();
            List<String> etiquetas = new ArrayList<>();
            for (int i = 0; i < e.porSemana().size(); i++) {
                Barra b = e.porSemana().get(i);
                valores.add(b.valor());
                etiquetas.add(i % (e.porSemana().size() > 6 ? 3 : 1) == 0 ? Formato.fecha(b.desde(), "d/M") : "");
            }
            vista.entrenoBarras.mostrar(valores, etiquetas, e.metaSemanal() > 0 ? e.metaSemanal() : Double.NaN,
                    getString(R.string.sesiones_semana_descripcion, e.metaSemanal()));
        }
    }

    /** Un círculo por día: lleno si entrenaste, con borde si tocaba, gris si era descanso. */
    private void mostrarDias(ResumenProgreso r) {
        vista.entrenoDias.removeAllViews();
        float dp = getResources().getDisplayMetrics().density;
        for (LocalDate d = r.desde(); !d.isAfter(r.hoy()); d = d.plusDays(1)) {
            boolean hecho = r.entreno().hechos().contains(d);
            boolean plan = diasConRutina.contains(d.getDayOfWeek());
            TextView dia = new TextView(requireContext());
            dia.setText(Formato.letraDia(d));
            dia.setGravity(Gravity.CENTER);
            dia.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
            dia.setTextColor(ContextCompat.getColor(requireContext(), hecho ? R.color.sobre_principal : plan ? R.color.cian_profundo : R.color.tinta_suave));
            dia.setBackgroundResource(hecho ? R.drawable.circulo_hecho : plan ? R.drawable.circulo_plan : R.drawable.circulo_descanso);
            String nombre = Formato.mayuscula(Formato.fecha(d, "EEEE d"));
            dia.setContentDescription(getString(hecho ? R.string.dia_hecho : plan ? R.string.dia_plan : R.string.dia_descanso, nombre));
            LinearLayout fila = new LinearLayout(requireContext());
            fila.setGravity(Gravity.CENTER);
            fila.addView(dia, new LinearLayout.LayoutParams(Math.round(36 * dp), Math.round(36 * dp)));
            vista.entrenoDias.addView(fila, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));
        }
    }

    private void mostrarComida(ResumenProgreso r) {
        ResumenProgreso.ComidaDias c = r.comida();
        boolean hay = c.diasAnotados() > 0;
        vista.comidaPromedio.setText(hay ? TextoComida.kcal(c.promedioKcal()) : "—");
        vista.comidaPromedioNota.setText(R.string.kcal_promedio_nota);
        if (!hay) vista.comidaDetalle.setText(R.string.comida_sin_datos);
        else if (c.metaKcal().isPresent())
            vista.comidaDetalle.setText(getString(R.string.comida_detalle_progreso, c.diasEnMeta(), c.diasAnotados(),
                    Math.round(c.promedioProteina()), c.metaProteina().getAsInt()));
        else vista.comidaDetalle.setText(getString(R.string.comida_detalle_sin_meta, c.diasAnotados(), Math.round(c.promedioProteina())));
        vista.comidaBarras.setVisibility(hay ? View.VISIBLE : View.GONE);
        vista.comidaBarras.mostrar(valores(c.kcal()), etiquetas(r, c.kcal()),
                c.metaKcal().isPresent() ? c.metaKcal().getAsInt() : Double.NaN, getString(R.string.comida_barras_descripcion));
    }

    private static List<Double> valores(List<Barra> barras) {
        List<Double> v = new ArrayList<>();
        for (Barra b : barras) v.add(b.valor());
        return v;
    }

    /** Semana: letra del día. 30 días: el número cada 5 días. 3 meses: fecha cada 3 semanas. Siempre la última. */
    private static List<String> etiquetas(ResumenProgreso r, List<Barra> barras) {
        List<String> e = new ArrayList<>();
        int n = barras.size();
        for (int i = 0; i < n; i++) {
            LocalDate d = barras.get(i).desde();
            int desdeElFinal = n - 1 - i;
            switch (r.rango()) {
                case SEMANA: e.add(Formato.letraDia(d)); break;
                case MES: e.add(desdeElFinal % 5 == 0 ? String.valueOf(d.getDayOfMonth()) : ""); break;
                default: e.add(desdeElFinal % 3 == 0 ? Formato.fecha(d, "d/M") : "");
            }
        }
        return e;
    }
}
