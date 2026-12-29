package com.apkgym.app;

import androidx.lifecycle.ViewModel;
import com.apkgym.domain.Ejercicio;
import java.util.ArrayList;
import java.util.List;

/** Los ejercicios de la rutina que se está editando, hasta guardarla. Sobrevive a girar la pantalla. */
public class RutinaViewModel extends ViewModel {
    final List<Ejercicio> ejercicios = new ArrayList<>();
    boolean cargada;
}
