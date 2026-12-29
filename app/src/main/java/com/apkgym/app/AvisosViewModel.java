package com.apkgym.app;

import android.app.Application;
import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import com.apkgym.usecase.Avisos;
import java.time.Clock;

/** Lo que Configuración cuenta de cada aviso. */
public class AvisosViewModel extends AndroidViewModel {
    private final AppContainer container;
    private final MutableLiveData<Avisos.Estado> estado = new MutableLiveData<>();

    public AvisosViewModel(@NonNull Application app) {
        super(app);
        container = ((GymApp) app).container;
    }

    LiveData<Avisos.Estado> estado() { return estado; }

    Clock reloj() { return container.reloj; }

    void cargar() { container.segundoPlano.execute(() -> estado.postValue(container.avisos.estado())); }
}
