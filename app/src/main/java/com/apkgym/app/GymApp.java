package com.apkgym.app;

import android.app.Application;
import com.apkgym.data.BaseLocal;
import java.time.Clock;
import java.util.concurrent.Executors;

public class GymApp extends Application {
    AppContainer container;

    @Override public void onCreate() {
        super.onCreate();
        Apariencia.aplicar(this);
        container = crearContainer();
        Notificaciones.programar(this, container.reloj);
    }

    AppContainer crearContainer() {
        BaseLocal base = BaseLocal.abrir(this);
        return new AppContainer(base.peso, base.entreno, base.nutricion, base.usuario, Clock.systemDefaultZone(), Executors.newSingleThreadExecutor());
    }
}
