package com.apkgym.usecase;

import com.apkgym.domain.Altura;
import com.apkgym.domain.CambioPeso;
import com.apkgym.domain.RegistroPeso;
import java.util.List;
import java.util.Set;

/** Reglas comunes al registrar y al editar un peso ya válido por sí solo. */
final class ValidarPeso {
    private ValidarPeso() { }

    static void conAltura(double kg, Altura altura, Set<ErrorPeso> errores) {
        if (kg < altura.pesoParaImc(12) || kg > altura.pesoParaImc(75)) errores.add(ErrorPeso.PESO_NO_ENCAJA);
    }

    /** @param confirmado la persona ya dijo que el cambio inusual es correcto */
    static void conHistorial(RegistroPeso nuevo, List<RegistroPeso> registros, boolean confirmado, Set<ErrorPeso> errores) {
        CambioPeso cambio = CambioPeso.revisar(nuevo, registros);
        if (cambio == CambioPeso.IMPOSIBLE) errores.add(ErrorPeso.CAMBIO_IMPOSIBLE);
        if (cambio == CambioPeso.INUSUAL && !confirmado) errores.add(ErrorPeso.CAMBIO_POR_CONFIRMAR);
    }
}
