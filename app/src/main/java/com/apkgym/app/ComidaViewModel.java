package com.apkgym.app;

import android.app.Application;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import com.apkgym.domain.Alimento;
import com.apkgym.domain.Comida;
import com.apkgym.domain.Consumo;
import com.apkgym.domain.Eleccion;
import com.apkgym.domain.PerfilNutricion;
import com.apkgym.usecase.DiaComida;
import com.apkgym.usecase.ResumenComida;
import java.time.LocalDate;

/** Compartido por Inicio y la pantalla Comida. Sin valor hasta la primera carga; el día también queda vacío al volver a hoy. */
public class ComidaViewModel extends AndroidViewModel {
    private final AppContainer container;
    private final MutableLiveData<ResumenComida> resumen = new MutableLiveData<>();
    private final MutableLiveData<DiaComida> dia = new MutableLiveData<>();
    /** El día que se mira en Comida; null es hoy, aunque pase la medianoche. */
    @Nullable private LocalDate elegido;

    public ComidaViewModel(@NonNull Application app) {
        super(app);
        container = ((GymApp) app).container;
    }

    /** Siempre hoy: es lo que muestra Inicio. */
    LiveData<ResumenComida> resumen() { return resumen; }

    /** El día elegido en Comida. */
    LiveData<DiaComida> dia() { return dia; }

    void elegir(@Nullable LocalDate nuevo) {
        elegido = nuevo == null || !nuevo.isBefore(container.nutricion.hoy()) ? null : nuevo;
        cargar();
    }

    /** Vuelve a hoy sin cargar todavía. Si se miraba otro día, lo quita para no enseñarlo un instante. */
    void empezarPorHoy() {
        if (elegido == null) return;
        elegido = null;
        dia.setValue(null);
    }

    void cargar() { hacer(() -> { }); }

    void guardarPerfil(PerfilNutricion perfil) { hacer(() -> container.nutricion.guardarPerfil(perfil)); }

    void agregar(Comida comida, Alimento alimento, Eleccion eleccion) {
        LocalDate fecha = elegido == null ? container.nutricion.hoy() : elegido;
        hacer(() -> container.nutricion.agregar(fecha, comida, alimento, eleccion));
    }

    void corregir(Consumo anotado, Alimento alimento, Eleccion eleccion) {
        hacer(() -> container.nutricion.corregir(anotado, alimento, eleccion));
    }

    void quitar(long id) { hacer(() -> container.nutricion.quitar(id)); }

    private void hacer(Runnable accion) {
        LocalDate fecha = elegido;
        container.segundoPlano.execute(() -> {
            accion.run();
            resumen.postValue(container.nutricion.resumen());
            dia.postValue(container.nutricion.dia(fecha == null ? container.nutricion.hoy() : fecha));
        });
    }
}
