package com.apkgym.app;

import android.os.Bundle;
import android.view.View;
import android.view.animation.AnimationUtils;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import com.apkgym.app.databinding.FragmentInicioBinding;
import com.apkgym.domain.RegistroPeso;
import com.apkgym.domain.Rutina;
import com.apkgym.usecase.DatosUsuario;
import com.apkgym.usecase.ResumenEntreno;
import com.apkgym.usecase.ResumenPeso;
import com.apkgym.usecase.ResumenComida;
import com.apkgym.domain.Comida;
import android.widget.TextView;
import java.time.LocalTime;
import java.util.stream.Collectors;

public class InicioFragment extends Fragment {
    /** La entrada se ve una vez al abrir la app, no cada vez que se vuelve a Inicio. */
    private boolean entradaVista;
    private FragmentInicioBinding vista;
    private PesoViewModel modelo;
    private ComidaViewModel comida;
    private UsuarioViewModel usuario;

    public InicioFragment() { super(R.layout.fragment_inicio); }

    @Override public void onViewCreated(@NonNull View raiz, @Nullable Bundle estado) {
        vista = FragmentInicioBinding.bind(raiz);
        modelo = new ViewModelProvider(requireActivity()).get(PesoViewModel.class);
        entradaVista |= estado != null;

        MainActivity actividad = (MainActivity) requireActivity();
        vista.abrirConfiguracion.setOnClickListener(v -> actividad.abrirConfiguracion());
        vista.tarjetaPeso.setOnClickListener(v -> actividad.abrirPeso());
        vista.tarjetaEntrenamiento.setOnClickListener(v -> actividad.abrirRutinas());
        vista.tarjetaComida.setOnClickListener(v -> actividad.abrirComida());
        comida = new ViewModelProvider(requireActivity()).get(ComidaViewModel.class);
        usuario = new ViewModelProvider(requireActivity()).get(UsuarioViewModel.class);
        usuario.datos().observe(getViewLifecycleOwner(), this::saludar);
        comida.resumen().observe(getViewLifecycleOwner(), this::mostrarComida);

        if (!entradaVista) {
            entrar(vista.tarjetaEntrenamiento, 12, 60);
            entrar(vista.tarjetaComida, 8, 110);
        }
        EntrenoViewModel entreno = new ViewModelProvider(requireActivity()).get(EntrenoViewModel.class);
        entreno.resumen().observe(getViewLifecycleOwner(), r -> mostrarEntreno(r.orElse(null)));
        entreno.cargar();
        modelo.resumen().observe(getViewLifecycleOwner(), r -> {
            vista.pesoVacio.setVisibility(r.isPresent() ? View.GONE : View.VISIBLE);
            vista.pesoDatos.setVisibility(r.isPresent() ? View.VISIBLE : View.GONE);
            r.ifPresent(this::mostrar);
            entradaVista = true;
        });
    }

    @Override public void onResume() {
        super.onResume();
        saludar(usuario.datos().getValue());
        vista.fecha.setText(Formato.mayuscula(Formato.fecha(modelo.hoy(), "EEEE, d 'de' MMMM")));
        modelo.cargar();
        comida.cargar();
        usuario.cargar();
    }

    private void saludar(@Nullable DatosUsuario.Datos d) {
        int hora = LocalTime.now().getHour();
        String saludo = getString(hora >= 5 && hora < 12 ? R.string.buenos_dias
                : hora >= 12 && hora < 20 ? R.string.buenas_tardes : R.string.buenas_noches);
        vista.saludo.setText(d == null || d.usuario().isEmpty() ? saludo : getString(R.string.saludo_nombre, saludo, d.usuario().get().nombre()));
    }

    @Override public void onDestroyView() {
        super.onDestroyView();
        vista = null;
    }

    private void mostrarComida(ResumenComida r) {
        vista.inicioKcal.setText(r.meta().isPresent()
                ? getString(R.string.comida_kcal_inicio, TextoComida.kcal(r.total().kcal()), TextoComida.kcal(r.meta().get().kcal()))
                : r.total().kcal() > 0 ? getString(R.string.kcal_valor, TextoComida.kcal(r.total().kcal())) : "");
        momento(vista.inicioDesayuno, vista.inicioDesayunoEstado, r, Comida.DESAYUNO);
        momento(vista.inicioAlmuerzo, vista.inicioAlmuerzoEstado, r, Comida.ALMUERZO);
        momento(vista.inicioCena, vista.inicioCenaEstado, r, Comida.CENA);
        vista.inicioAguaTotal.setText(TextoComida.agua(requireContext(), r.metaVasos()));
    }

    private void momento(TextView nombre, TextView estado, ResumenComida r, Comida c) {
        boolean anotada = r.anotada(c);
        nombre.setCompoundDrawablesRelativeWithIntrinsicBounds(anotada ? R.drawable.punto_lleno : R.drawable.punto_vacio, 0, 0, 0);
        estado.setText(anotada ? getString(R.string.kcal_valor, TextoComida.kcal(r.de(c).kcal())) : getString(R.string.pendiente));
    }

    private void mostrar(ResumenPeso r) {
        vista.peso.setText(Formato.decimal(r.actualKg()));
        mostrarTendencia(r);
        vista.grafica.mostrar(
                r.recientes().stream().map(RegistroPeso::kg).collect(Collectors.toList()),
                r.recientes().stream().map(x -> Formato.letraDia(x.fecha())).collect(Collectors.toList()));

        double bajado = r.inicialKg() - r.actualKg();
        String meta = Formato.corto(r.perfil().metaKg());
        vista.actualDeMeta.setText(getString(R.string.actual_de_meta, Formato.decimal(r.actualKg()), meta));
        vista.logrado.setText(Math.abs(bajado) < 0.05 ? getString(R.string.sin_cambios)
                : getString(bajado > 0 ? R.string.menos_desde_inicio : R.string.mas_desde_inicio, Formato.decimal(Math.abs(bajado))));
        vista.barraMeta.mostrar(r.avance());
        vista.inicioKg.setText(getString(R.string.inicio_kg, Formato.corto(r.inicialKg())));
        vista.metaKg.setText(getString(R.string.meta_kg, meta));

        if (!entradaVista) {
            vista.grafica.dibujarse();
            vista.barraMeta.dibujarse();
        }
    }

    private void mostrarTendencia(ResumenPeso r) {
        boolean hayCambio = r.cambioSemana().isPresent();
        vista.tendencia.setVisibility(hayCambio ? View.VISIBLE : View.GONE);
        if (hayCambio) {
            double cambio = r.cambioSemana().getAsDouble();
            String texto = Formato.conSigno(cambio);
            vista.tendenciaValor.setText(getString(R.string.valor_kg, texto));
            vista.flecha.setVisibility(texto.equals("0.0") ? View.GONE : View.VISIBLE);
            vista.flecha.setRotation(cambio > 0 ? 180 : 0);
            vista.tendenciaNota.setText(R.string.esta_semana);
        } else if (r.ultimaFecha().equals(modelo.hoy())) {
            vista.tendenciaNota.setText(R.string.registrado_hoy);
        } else {
            vista.tendenciaNota.setText(getString(R.string.registrado_el, Formato.fecha(r.ultimaFecha(), "d MMM")));
        }
    }

    private void mostrarEntreno(@Nullable ResumenEntreno r) {
        vista.entrenoDisciplina.setText(r == null ? "" : getString(TextoEntreno.disciplina(r.perfil().disciplina())));
        if (r == null) {
            vista.entrenoTitulo.setText(R.string.empieza_aqui);
            vista.entrenoDetalle.setText(R.string.empieza_detalle);
        } else if (r.rutinas().isEmpty()) {
            vista.entrenoTitulo.setText(R.string.crea_rutina);
            vista.entrenoDetalle.setText(R.string.crea_rutina_detalle);
        } else if (r.hoy().isPresent()) {
            Rutina hoy = r.hoy().get();
            int n = hoy.ejercicios().size();
            vista.entrenoTitulo.setText(hoy.nombre());
            String detalle = getResources().getQuantityString(R.plurals.ejercicios_hoy, n, n, Formato.duracion(r.minutosHoy()));
            vista.entrenoDetalle.setText(r.hechaHoy().isPresent() ? getString(R.string.hecho_inicio, detalle) : detalle);
        } else {
            vista.entrenoTitulo.setText(R.string.descanso);
            vista.entrenoDetalle.setText(r.siguiente().map(s -> getString(R.string.siguiente_rutina, s.rutina().nombre(),
                    Formato.fecha(s.fecha(), "EEEE"))).orElse(getString(R.string.sin_proxima)));
        }
    }

    private void entrar(View tarjeta, int subidaDp, long espera) {
        tarjeta.setAlpha(0);
        tarjeta.setTranslationY(subidaDp * getResources().getDisplayMetrics().density);
        tarjeta.animate().alpha(1).translationY(0).setStartDelay(espera).setDuration(280)
                .setInterpolator(AnimationUtils.loadInterpolator(requireContext(), R.anim.salida_suave));
    }
}
