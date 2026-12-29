package com.apkgym.app;

import com.apkgym.usecase.BorrarRegistro;
import com.apkgym.usecase.ElegirMetaRitmo;
import com.apkgym.usecase.EntrenoRepository;
import com.apkgym.usecase.Entrenamiento;
import com.apkgym.usecase.GuardarPerfil;
import com.apkgym.usecase.Nutricion;
import com.apkgym.usecase.NutricionRepository;
import com.apkgym.usecase.PesoRepository;
import com.apkgym.usecase.RegistrarPeso;
import com.apkgym.usecase.VerPeso;
import com.apkgym.usecase.VerProgreso;
import java.time.Clock;
import java.util.concurrent.Executor;

/** Único lugar donde se conectan las piezas. */
final class AppContainer {
    final Clock reloj;
    final Executor segundoPlano;
    final GuardarPerfil guardarPerfil;
    final RegistrarPeso registrarPeso;
    final BorrarRegistro borrarRegistro;
    final ElegirMetaRitmo elegirMetaRitmo;
    final VerPeso verPeso;
    final Entrenamiento entrenamiento;
    final Nutricion nutricion;
    final VerProgreso verProgreso;

    AppContainer(PesoRepository repositorio, EntrenoRepository entreno, NutricionRepository comida, Clock reloj, Executor segundoPlano) {
        this.reloj = reloj;
        this.segundoPlano = segundoPlano;
        guardarPerfil = new GuardarPerfil(repositorio, reloj);
        registrarPeso = new RegistrarPeso(repositorio, reloj);
        borrarRegistro = new BorrarRegistro(repositorio);
        elegirMetaRitmo = new ElegirMetaRitmo(repositorio);
        verPeso = new VerPeso(repositorio, reloj);
        entrenamiento = new Entrenamiento(entreno, reloj);
        nutricion = new Nutricion(comida, repositorio, entreno, reloj);
        verProgreso = new VerProgreso(repositorio, entreno, comida, nutricion, reloj);
    }
}
