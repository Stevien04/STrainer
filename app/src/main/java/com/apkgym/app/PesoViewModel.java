package com.apkgym.app;

import android.app.Application;
import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import com.apkgym.domain.MetaRitmo;
import com.apkgym.domain.Periodo;
import com.apkgym.domain.PuntoProgreso;
import com.apkgym.usecase.ErrorPeso;
import com.apkgym.usecase.ResumenBalance;
import com.apkgym.usecase.ResumenPeso;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Supplier;

/** Compartido por Inicio y Peso: ambos ven siempre los mismos datos. */
public class PesoViewModel extends AndroidViewModel {
    private final AppContainer container;
    private final MutableLiveData<Optional<ResumenPeso>> resumen = new MutableLiveData<>();
    /** Los puntos del periodo y, si se puede calcular, lo que dicen la comida y el entrenamiento. */
    record Progreso(Periodo periodo, List<PuntoProgreso> puntos, Optional<ResumenBalance> balance) { }

    private final MutableLiveData<Progreso> progreso = new MutableLiveData<>();
    private Periodo periodo = Periodo.DIA;
    boolean editando;

    public PesoViewModel(@NonNull Application app) {
        super(app);
        container = ((GymApp) app).container;
    }

    LiveData<Optional<ResumenPeso>> resumen() { return resumen; }
    LiveData<Progreso> progreso() { return progreso; }
    Periodo periodo() { return periodo; }
    LocalDate hoy() { return LocalDate.now(container.reloj); }

    void cargar() {
        Periodo pedido = periodo;
        container.segundoPlano.execute(() -> publicar(pedido));
    }

    void ver(Periodo nuevo) {
        periodo = nuevo;
        cargar();
    }

    /* Cada acción avisa en el hilo principal con sus errores; vacío si se hizo. */

    void guardarInicial(double kg, double metros, double meta, Consumer<Set<ErrorPeso>> aviso) {
        ejecutar(() -> container.guardarPerfil.inicial(kg, metros, meta), aviso);
    }

    void actualizarPerfil(double kg, double metros, double meta, boolean confirmado, Consumer<Set<ErrorPeso>> aviso) {
        ejecutar(() -> container.guardarPerfil.actualizar(kg, metros, meta, confirmado), aviso);
    }

    void registrar(double kg, LocalDate fecha, boolean confirmado, Consumer<Set<ErrorPeso>> aviso) {
        ejecutar(() -> container.registrarPeso.ejecutar(kg, fecha, confirmado), aviso);
    }

    void borrar(LocalDate fecha, Consumer<Set<ErrorPeso>> aviso) {
        ejecutar(() -> container.borrarRegistro.ejecutar(fecha), aviso);
    }

    void elegirMeta(double kg, MetaRitmo.Cada cada, Consumer<Set<ErrorPeso>> aviso) {
        ejecutar(() -> container.elegirMetaRitmo.ejecutar(kg, cada), aviso);
    }

    void quitarMeta(Consumer<Set<ErrorPeso>> aviso) {
        ejecutar(() -> container.elegirMetaRitmo.quitar(), aviso);
    }

    private void ejecutar(Supplier<Set<ErrorPeso>> accion, Consumer<Set<ErrorPeso>> aviso) {
        Periodo pedido = periodo;
        container.segundoPlano.execute(() -> {
            Set<ErrorPeso> errores = accion.get();
            ContextCompat.getMainExecutor(getApplication()).execute(() -> aviso.accept(errores));
            if (errores.isEmpty()) publicar(pedido);
        });
    }

    private void publicar(Periodo pedido) {
        resumen.postValue(container.verPeso.resumen());
        progreso.postValue(new Progreso(pedido, container.verPeso.progreso(pedido), container.verBalance.ver(pedido)));
    }
}
