package com.apkgym.app;

import android.app.Application;
import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import com.apkgym.domain.Rango;
import com.apkgym.usecase.ResumenProgreso;

/** Guarda el rango elegido mientras la app sigue abierta. */
public class ProgresoViewModel extends AndroidViewModel {
    private final AppContainer container;
    private final MutableLiveData<ResumenProgreso> resumen = new MutableLiveData<>();
    private Rango rango = Rango.SEMANA;

    public ProgresoViewModel(@NonNull Application app) {
        super(app);
        container = ((GymApp) app).container;
    }

    LiveData<ResumenProgreso> resumen() { return resumen; }

    Rango rango() { return rango; }

    void cargar(Rango nuevo) {
        rango = nuevo;
        container.segundoPlano.execute(() -> resumen.postValue(container.verProgreso.ver(nuevo)));
    }
}
