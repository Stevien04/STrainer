package com.apkgym.app;

import android.app.Application;
import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import com.apkgym.domain.PerfilEntreno;
import com.apkgym.domain.Rutina;
import com.apkgym.usecase.ErrorEntreno;
import com.apkgym.usecase.ResumenEntreno;
import java.time.LocalDate;
import java.util.EnumSet;
import java.util.Optional;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Supplier;

/** Compartido por Inicio y las pantallas de entrenamiento. Sin valor hasta la primera carga. */
public class EntrenoViewModel extends AndroidViewModel {
    private final AppContainer container;
    private final MutableLiveData<Optional<ResumenEntreno>> resumen = new MutableLiveData<>();

    public EntrenoViewModel(@NonNull Application app) {
        super(app);
        container = ((GymApp) app).container;
    }

    LiveData<Optional<ResumenEntreno>> resumen() { return resumen; }
    LocalDate hoy() { return LocalDate.now(container.reloj); }

    void cargar() { container.segundoPlano.execute(() -> resumen.postValue(container.entrenamiento.resumen())); }

    void guardarPerfil(PerfilEntreno perfil, Runnable listo) {
        ejecutar(() -> {
            container.entrenamiento.guardarPerfil(perfil);
            return EnumSet.noneOf(ErrorEntreno.class);
        }, errores -> listo.run());
    }

    void guardarRutina(Rutina rutina, Consumer<Set<ErrorEntreno>> aviso) {
        ejecutar(() -> container.entrenamiento.guardarRutina(rutina), aviso);
    }

    /** Marca la rutina de hoy con los minutos que demoró. */
    void hecho(int minutos) { cambiarHoy(() -> container.entrenamiento.marcarHecho(minutos)); }

    void deshacerHecho() { cambiarHoy(container.entrenamiento::desmarcarHecho); }

    private void cambiarHoy(Runnable cambio) {
        container.segundoPlano.execute(() -> {
            cambio.run();
            resumen.postValue(container.entrenamiento.resumen());
        });
    }

    void borrarRutina(long id, Runnable listo) {
        ejecutar(() -> {
            container.entrenamiento.borrarRutina(id);
            return EnumSet.noneOf(ErrorEntreno.class);
        }, errores -> listo.run());
    }

    private void ejecutar(Supplier<Set<ErrorEntreno>> accion, Consumer<Set<ErrorEntreno>> aviso) {
        container.segundoPlano.execute(() -> {
            Set<ErrorEntreno> errores = accion.get();
            if (errores.isEmpty()) resumen.postValue(container.entrenamiento.resumen());
            ContextCompat.getMainExecutor(getApplication()).execute(() -> aviso.accept(errores));
        });
    }
}
