package com.apkgym.usecase;

import com.apkgym.domain.PerfilEntreno;
import com.apkgym.domain.Rutina;
import com.apkgym.domain.Semana;
import com.apkgym.domain.Sesion;
import java.util.List;
import java.util.Optional;

/** Todo lo que las pantallas muestran sobre el entrenamiento. */
/** {@code hechaHoy}: la sesión de hoy si ya se marcó. */
public record ResumenEntreno(PerfilEntreno perfil, List<Rutina> rutinas, Optional<Rutina> hoy, Optional<Semana.Siguiente> siguiente,
                             Optional<Sesion> hechaHoy) { }
