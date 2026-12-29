package com.apkgym.app;

import android.app.Application;
import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import com.apkgym.domain.PerfilNutricion;
import com.apkgym.usecase.DatosUsuario;
import com.apkgym.usecase.ErrorUsuario;
import java.util.Optional;
import java.util.Set;
import java.util.function.Consumer;

/** Compartido por Inicio, Configuración y Mi peso. */
public class UsuarioViewModel extends AndroidViewModel {
    private final AppContainer container;
    private final MutableLiveData<DatosUsuario.Datos> datos = new MutableLiveData<>();

    public UsuarioViewModel(@NonNull Application app) {
        super(app);
        container = ((GymApp) app).container;
    }

    LiveData<DatosUsuario.Datos> datos() { return datos; }

    void cargar() { container.segundoPlano.execute(() -> datos.postValue(container.datosUsuario.ver())); }

    /** Avisa en el hilo principal con los errores; vacío si se guardó. */
    void guardar(String nombre, String apellido, String correo, String pais, Optional<Double> metros,
                 Optional<PerfilNutricion.Sexo> sexo, Optional<Integer> edad, Consumer<Set<ErrorUsuario>> aviso) {
        container.segundoPlano.execute(() -> {
            Set<ErrorUsuario> errores = container.datosUsuario.guardar(nombre, apellido, correo, pais, metros, sexo, edad);
            if (errores.isEmpty()) datos.postValue(container.datosUsuario.ver());
            ContextCompat.getMainExecutor(getApplication()).execute(() -> aviso.accept(errores));
        });
    }
}
