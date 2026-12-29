package com.apkgym.app;

import androidx.annotation.StringRes;
import com.apkgym.usecase.ErrorPeso;
import java.util.Set;

/** Qué decir bajo el campo del peso; 0 si el peso está bien. */
final class MensajePeso {
    private MensajePeso() { }

    @StringRes static int de(Set<ErrorPeso> errores) {
        if (errores.contains(ErrorPeso.PESO_INVALIDO)) return R.string.error_peso;
        if (errores.contains(ErrorPeso.PESO_NO_ENCAJA)) return R.string.error_no_encaja;
        if (errores.contains(ErrorPeso.CAMBIO_IMPOSIBLE)) return R.string.error_cambio_imposible;
        if (errores.contains(ErrorPeso.CAMBIO_POR_CONFIRMAR)) return R.string.error_cambio_inusual;
        return 0;
    }
}
