package com.apkgym.app;

import android.app.Application;
import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import com.apkgym.domain.Alimento;
import com.apkgym.domain.Comida;
import com.apkgym.domain.Consumo;
import com.apkgym.domain.Eleccion;
import com.apkgym.domain.PerfilNutricion;
import com.apkgym.usecase.ResumenComida;

/** Compartido por Inicio y la pantalla Comida. Sin valor hasta la primera carga. */
public class ComidaViewModel extends AndroidViewModel {
    private final AppContainer container;
    private final MutableLiveData<ResumenComida> resumen = new MutableLiveData<>();

    public ComidaViewModel(@NonNull Application app) {
        super(app);
        container = ((GymApp) app).container;
    }

    LiveData<ResumenComida> resumen() { return resumen; }

    void cargar() { hacer(() -> { }); }

    void guardarPerfil(PerfilNutricion perfil) { hacer(() -> container.nutricion.guardarPerfil(perfil)); }

    void agregar(Comida comida, Alimento alimento, Eleccion eleccion) {
        hacer(() -> container.nutricion.agregar(comida, alimento, eleccion));
    }

    void corregir(Consumo anotado, Alimento alimento, Eleccion eleccion) {
        hacer(() -> container.nutricion.corregir(anotado, alimento, eleccion));
    }

    void quitar(long id) { hacer(() -> container.nutricion.quitar(id)); }

    private void hacer(Runnable accion) {
        container.segundoPlano.execute(() -> {
            accion.run();
            resumen.postValue(container.nutricion.resumen());
        });
    }
}
