package com.apkgym.app;

import android.os.Bundle;
import android.text.TextWatcher;
import android.view.View;
import android.widget.EditText;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import com.apkgym.app.databinding.FilaProgresoBinding;
import com.apkgym.app.databinding.FragmentPesoBinding;
import com.apkgym.domain.Altura;
import com.apkgym.domain.BalanceDiario;
import com.apkgym.domain.Imc;
import com.apkgym.domain.MetaRitmo;
import com.apkgym.domain.Perfil;
import com.apkgym.domain.Periodo;
import com.apkgym.domain.PuntoProgreso;
import com.apkgym.domain.RegistroPeso;
import com.apkgym.domain.RitmoReal;
import com.apkgym.domain.RitmoSemanal;
import com.apkgym.usecase.ErrorPeso;
import com.apkgym.usecase.ResumenBalance;
import com.apkgym.usecase.ResumenPeso;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

public class PesoFragment extends Fragment {
    private static final String REGISTRAR = "registrar";
    private static final String META = "meta";
    private static final String EDAD = "edad";

    private FragmentPesoBinding vista;
    private PesoViewModel modelo;
    private ResumenPeso resumen;
    /** Ya se avisó de que el peso editado es inusual; guardar otra vez lo confirma. */
    private boolean avisado;

    public PesoFragment() { super(R.layout.fragment_peso); }

    @Override public void onViewCreated(@NonNull View raiz, @Nullable Bundle estado) {
        vista = FragmentPesoBinding.bind(raiz);
        modelo = new ViewModelProvider(requireActivity()).get(PesoViewModel.class);
        if (estado == null) modelo.editando = false;

        vista.volver.setOnClickListener(v -> requireActivity().getOnBackPressedDispatcher().onBackPressed());
        prepararFormulario();
        vista.tarjetaRegistrar.setOnClickListener(v -> {
            if (getChildFragmentManager().findFragmentByTag(REGISTRAR) == null) {
                new RegistrarPesoDialog().showNow(getChildFragmentManager(), REGISTRAR);
            }
        });
        vista.tarjetaMeta.setOnClickListener(v -> {
            if (getChildFragmentManager().findFragmentByTag(META) == null) {
                new MetaRitmoDialog().showNow(getChildFragmentManager(), META);
            }
        });
        vista.balance.setOnClickListener(v -> {
            if (getChildFragmentManager().findFragmentByTag(EDAD) == null) new MetaComidaDialog().showNow(getChildFragmentManager(), EDAD);
        });
        vista.periodos.check(botonDe(modelo.periodo()));
        vista.periodos.addOnButtonCheckedListener((grupo, id, marcado) -> {
            if (marcado) modelo.ver(id == R.id.ver_dia ? Periodo.DIA : id == R.id.ver_semana ? Periodo.SEMANA : Periodo.MES);
        });

        modelo.resumen().observe(getViewLifecycleOwner(), r -> {
            resumen = r.orElse(null);
            mostrar();
        });
        // Los datos iniciales no vuelven a pedir la estatura del perfil.
        UsuarioViewModel usuario = new ViewModelProvider(requireActivity()).get(UsuarioViewModel.class);
        usuario.datos().observe(getViewLifecycleOwner(), d -> {
            if (resumen == null && String.valueOf(vista.altura.getText()).isEmpty())
                d.altura().ifPresent(a -> vista.altura.setText(Formato.altura(a.metros())));
        });
        modelo.progreso().observe(getViewLifecycleOwner(), this::mostrarProgreso);
        // Al guardar la edad o cambiar la comida, el balance se calcula otra vez.
        new ViewModelProvider(requireActivity()).get(ComidaViewModel.class).resumen().observe(getViewLifecycleOwner(), r -> modelo.cargar());
        modelo.cargar();
    }

    @Override public void onDestroyView() {
        super.onDestroyView();
        vista = null;
    }

    /* ---------- Datos iniciales y edición ---------- */

    private void prepararFormulario() {
        TextWatcher alEscribir = Escucha.alCambiar(() -> {
            avisado = false;
            vista.campoActual.setError(null);
            vista.campoAltura.setError(null);
            vista.campoMeta.setError(null);
            mostrarImcPrevio();
        });
        vista.actual.addTextChangedListener(alEscribir);
        vista.altura.addTextChangedListener(alEscribir);
        vista.meta.addTextChangedListener(alEscribir);

        vista.guardar.setOnClickListener(v -> {
            double metros = Formato.metros(vista.altura.getText());
            double meta = Formato.numero(vista.meta.getText());
            double kg = Formato.numero(vista.actual.getText());
            if (modelo.editando) modelo.actualizarPerfil(kg, metros, meta, avisado, this::alGuardarPerfil);
            else modelo.guardarInicial(kg, metros, meta, this::alGuardarPerfil);
        });
        vista.editar.setOnClickListener(v -> {
            modelo.editando = true;
            vista.actual.setText(Formato.exacto(resumen.actualKg()));
            vista.altura.setText(Formato.altura(resumen.perfil().altura().metros()));
            vista.meta.setText(Formato.exacto(resumen.perfil().metaKg()));
            mostrar();
            vista.getRoot().scrollTo(0, 0);
        });
        vista.cancelar.setOnClickListener(v -> terminarEdicion());
    }

    private void alGuardarPerfil(Set<ErrorPeso> errores) {
        if (vista == null) return;
        int mensaje = MensajePeso.de(errores);
        avisado = errores.contains(ErrorPeso.CAMBIO_POR_CONFIRMAR);
        vista.campoActual.setError(mensaje == 0 ? null : getString(mensaje));
        vista.campoAltura.setError(errores.contains(ErrorPeso.ALTURA_INVALIDA) ? getString(R.string.error_altura) : null);
        vista.campoMeta.setError(errores.contains(ErrorPeso.META_INVALIDA) ? getString(R.string.error_peso)
                : errores.contains(ErrorPeso.META_DEMASIADO_BAJA) ? getString(R.string.error_meta_baja, minimoIndicado())
                : errores.contains(ErrorPeso.META_DEMASIADO_ALTA) ? getString(R.string.error_meta_alta, maximoAlSubir()) : null);
        if (errores.isEmpty()) terminarEdicion();
    }

    private void terminarEdicion() {
        modelo.editando = false;
        ocultarTeclado();
        mostrar();
        vista.getRoot().scrollTo(0, 0);
    }

    private String maximoAlSubir() {
        double maximo = new Altura(Formato.metros(vista.altura.getText())).pesoParaImc(Perfil.IMC_MAXIMO_AL_SUBIR);
        return Formato.decimal(Math.floor(maximo * 10) / 10);
    }

    /** Redondeado hacia arriba para que el valor sugerido siempre se acepte. */
    private String minimoIndicado() {
        double minimo = new Altura(Formato.metros(vista.altura.getText())).rangoIndicado().minimo();
        return Formato.decimal(Math.ceil(minimo * 10) / 10);
    }

    private void mostrarImcPrevio() {
        double kg = Formato.numero(vista.actual.getText());
        double metros = Formato.metros(vista.altura.getText());
        boolean listo = RegistroPeso.esValido(kg) && Altura.esValida(metros);
        vista.imcPrevio.setVisibility(listo ? View.VISIBLE : View.GONE);
        if (listo) {
            Altura altura = new Altura(metros);
            vista.imcPrevio.mostrar(Imc.de(kg, altura), altura.rangoIndicado());
        }
    }

    /* ---------- Mostrar ---------- */

    private void mostrar() {
        boolean formulario = resumen == null || modelo.editando;
        vista.formulario.setVisibility(formulario ? View.VISIBLE : View.GONE);
        vista.detalle.setVisibility(formulario ? View.GONE : View.VISIBLE);
        vista.titulo.setText(resumen == null ? R.string.titulo_iniciales : modelo.editando ? R.string.titulo_editar : R.string.titulo_peso);
        if (formulario) {
            vista.cancelar.setVisibility(modelo.editando ? View.VISIBLE : View.GONE);
            mostrarImcPrevio();
            return;
        }
        vista.resumenActual.setText(getString(R.string.valor_kg, Formato.decimal(resumen.actualKg())));
        vista.resumenMeta.setText(getString(R.string.valor_kg, Formato.decimal(resumen.perfil().metaKg())));
        vista.resumenAltura.setText(getString(R.string.valor_m, Formato.altura(resumen.perfil().altura().metros())));
        vista.ultimoRegistro.setText(getString(R.string.peso_y_dia, Formato.decimal(resumen.actualKg()),
                resumen.ultimaFecha().equals(modelo.hoy()) ? getString(R.string.hoy) : Formato.fecha(resumen.ultimaFecha(), "d MMM")));
        vista.imc.mostrar(resumen.imc(), resumen.rangoIndicado());
        mostrarMeta(resumen.ritmo().orElse(null));
        mostrarRitmoReal(resumen.ritmoReal().orElse(null));
    }

    private void mostrarMeta(@Nullable RitmoSemanal ritmo) {
        boolean enMeta = ritmo == null;
        MetaRitmo meta = resumen.metaRitmo().orElse(null);
        boolean conReto = !enMeta && meta != null;
        vista.tarjetaMeta.setClickable(!enMeta);
        vista.realDatos.setVisibility(enMeta ? View.GONE : View.VISIBLE);
        vista.metaEditar.setVisibility(conReto ? View.VISIBLE : View.GONE);
        vista.miMeta.setTextSize(conReto ? 40 : 28);
        vista.miMeta.setText(conReto ? getString(R.string.valor_kg, Formato.exacto(meta.kg()))
                : getString(enMeta ? R.string.reto_logrado : R.string.ponte_un_reto));
        vista.metaUnidad.setText(conReto ? getString(cadencia(!ritmo.bajar(), meta.cada())) : "");
    }

    private void mostrarRitmoReal(@Nullable RitmoReal real) {
        MetaRitmo meta = resumen.metaRitmo().orElse(null);
        boolean estable = real != null && real.estado() == RitmoReal.Estado.ESTANCADO;
        boolean conNumero = real != null && !estable;
        vista.ritmoRealDetalle.setVisibility(real == null ? View.VISIBLE : View.GONE);
        vista.retoBarra.setVisibility(real != null && meta != null ? View.VISIBLE : View.GONE);
        vista.ritmoReal.setTextSize(conNumero ? 32 : 24);
        if (conNumero) {
            MetaRitmo.Cada cada = meta == null ? MetaRitmo.Cada.SEMANA : meta.cada();
            double kg = real.kg(cada);
            vista.ritmoReal.setText(getString(R.string.valor_kg, Formato.decimal(Math.abs(kg))));
            vista.ritmoUnidad.setText(cadencia(kg > 0, cada));
        } else {
            vista.ritmoReal.setText(estable ? R.string.real_igual : R.string.real_sin_datos);
            vista.ritmoUnidad.setText("");
        }
        if (real != null && meta != null && resumen.ritmo().isPresent()) {
            int parte = (int) Math.round(real.cumplido(meta, resumen.ritmo().get().bajar()) * 100);
            vista.retoBarra.setProgressCompat(parte, false);
            vista.retoBarra.setContentDescription(getString(R.string.reto_cumplido, parte));
        }
    }

    private static int cadencia(boolean sube, MetaRitmo.Cada cada) {
        boolean mes = cada == MetaRitmo.Cada.MES;
        return sube ? (mes ? R.string.mas_mes : R.string.mas_semana) : mes ? R.string.menos_mes : R.string.menos_semana;
    }

    private void mostrarProgreso(PesoViewModel.Progreso progreso) {
        List<PuntoProgreso> puntos = progreso.puntos();
        Periodo periodo = progreso.periodo();
        ResumenBalance balance = progreso.balance().orElse(null);
        mostrarBalance(balance, periodo);
        vista.nota.setText(periodo == Periodo.DIA ? R.string.nota_dia : periodo == Periodo.SEMANA ? R.string.nota_semana : R.string.nota_mes);
        vista.historial.mostrar(
                puntos.stream().map(PuntoProgreso::kg).collect(Collectors.toList()),
                puntos.stream().map(p -> etiqueta(p.inicio(), periodo)).collect(Collectors.toList()));

        vista.lista.removeAllViews();
        for (int i = puntos.size() - 1; i >= 0; i--) {
            PuntoProgreso p = puntos.get(i);
            FilaProgresoBinding fila = FilaProgresoBinding.inflate(getLayoutInflater(), vista.lista, true);
            fila.nombre.setText(nombre(p.inicio(), periodo));
            fila.kg.setText(getString(R.string.valor_kg, Formato.decimal(p.kg())));
            fila.cambio.setText(p.cambio().isPresent() ? Formato.conSigno(p.cambio().getAsDouble()) : getString(R.string.inicio));
            ResumenBalance.Estimado aproximado = balance == null ? null : balance.porPunto().get(p.inicio());
            fila.aproximado.setVisibility(aproximado == null ? View.GONE : View.VISIBLE);
            if (aproximado != null) fila.aproximado.setText(aproximado.faltanDias()
                    ? getString(R.string.balance_fila_dias, Formato.conSigno(aproximado.kg()), aproximado.contados(), aproximado.pasados())
                    : getString(R.string.balance_fila, Formato.conSigno(aproximado.kg())));
            if (periodo == Periodo.DIA) fila.getRoot().setOnClickListener(v -> confirmarBorrado(p));
        }
    }

    /** Lo que deberían subir o bajar por lo que comen y entrenan. En Día es hoy; en Semana y Mes, los días ya terminados. */
    private void mostrarBalance(@Nullable ResumenBalance b, Periodo periodo) {
        vista.balance.setVisibility(View.VISIBLE);
        vista.balance.setClickable(b == null);
        boolean dia = periodo == Periodo.DIA;
        boolean hay = b != null && (dia ? b.hoy().comido() > 0 : !b.dias().isEmpty());
        vista.balanceDatos.setVisibility(hay ? View.VISIBLE : View.GONE);
        vista.balancePeriodo.setVisibility(hay ? View.VISIBLE : View.GONE);
        vista.balanceKg.setTextSize(hay ? 28 : 20);
        boolean conPeso = b != null && b.pesoHoy().isPresent();
        vista.balancePesoHoy.setVisibility(conPeso ? View.VISIBLE : View.GONE);
        if (conPeso) {
            ResumenBalance.Estimado p = b.pesoHoy().get();
            vista.balancePesoHoy.setText(p.faltanDias() ? getString(R.string.balance_peso_hoy_dias, Formato.decimal(p.kg()), p.contados(), p.pasados())
                    : getString(R.string.balance_peso_hoy, Formato.decimal(p.kg())));
        }
        if (!hay) {
            vista.balanceKg.setText(b == null ? R.string.balance_falta : dia ? R.string.balance_sin_hoy
                    : b.periodo().pasados() == 0 ? R.string.balance_empieza : R.string.balance_sin_dias);
            vista.balanceNota.setText(b == null ? R.string.balance_falta_nota : dia ? R.string.balance_nota_sin_hoy : R.string.balance_nota_sin_dias);
            return;
        }
        BalanceDiario hoy = b.hoy();
        vista.balanceKg.setText(getString(R.string.valor_kg, Formato.conSigno(dia ? hoy.kg() : b.periodo().kg())));
        vista.balancePeriodo.setText(dia ? R.string.balance_hoy : periodo == Periodo.SEMANA ? R.string.balance_semana : R.string.balance_mes);
        vista.balanceComido.setText(kcal(dia ? hoy.comido() : b.promedio(BalanceDiario::comido)));
        vista.balanceGastado.setText(kcal(dia ? hoy.gastado() : b.promedio(BalanceDiario::gastado)));
        vista.balanceEntreno.setText(kcal(dia ? hoy.entreno() : b.promedio(BalanceDiario::entreno)));
        vista.balanceNota.setText(dia ? getString(R.string.balance_nota_hoy) : getString(R.string.balance_nota_dias, b.periodo().contados(), b.periodo().pasados()));
    }

    private String kcal(double kcal) { return getString(R.string.balance_kcal, TextoComida.kcal(kcal)); }

    private void confirmarBorrado(PuntoProgreso p) {
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.borrar_titulo)
                .setMessage(getString(R.string.borrar_mensaje, Formato.fecha(p.inicio(), "d 'de' MMMM"), Formato.decimal(p.kg())))
                .setNegativeButton(R.string.cancelar, null)
                .setPositiveButton(R.string.borrar, (d, w) -> modelo.borrar(p.inicio(), errores -> {
                    if (vista != null && !errores.isEmpty()) avisar(getString(R.string.error_unico));
                }))
                .show();
    }

    private static String etiqueta(LocalDate inicio, Periodo periodo) {
        switch (periodo) {
            case DIA: return Formato.letraDia(inicio) + " " + inicio.getDayOfMonth();
            case SEMANA: return Formato.fecha(inicio, "d MMM");
            default: return Formato.fecha(inicio, "MMM");
        }
    }

    private String nombre(LocalDate inicio, Periodo periodo) {
        switch (periodo) {
            case DIA: return Formato.mayuscula(Formato.fecha(inicio, "EEEE, d MMM"));
            case SEMANA: return getString(R.string.semana_del, Formato.fecha(inicio, "d MMM"));
            default: return Formato.mayuscula(Formato.fecha(inicio, "MMMM 'de' yyyy"));
        }
    }

    private static int botonDe(Periodo periodo) {
        return periodo == Periodo.DIA ? R.id.ver_dia : periodo == Periodo.SEMANA ? R.id.ver_semana : R.id.ver_mes;
    }

    /* ---------- Utilidades ---------- */

    private void avisar(String texto) { ((MainActivity) requireActivity()).avisar(texto); }

    private void ocultarTeclado() {
        View foco = requireActivity().getCurrentFocus();
        if (foco instanceof EditText) foco.clearFocus();
        new WindowInsetsControllerCompat(requireActivity().getWindow(), vista.getRoot()).hide(WindowInsetsCompat.Type.ime());
    }
}
