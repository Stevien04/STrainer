package com.apkgym.app;

import androidx.annotation.Nullable;
import com.apkgym.usecase.ResumenEntreno;

/** Una pantalla que puede abrir la ventana de técnica: le da el perfil para la guía de distancia y ritmo. */
interface ConResumen {
    @Nullable ResumenEntreno resumen();
}
