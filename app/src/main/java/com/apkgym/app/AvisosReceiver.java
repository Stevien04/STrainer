package com.apkgym.app;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import com.apkgym.domain.Aviso;
import java.time.LocalDate;

/** Despierta para la revisión del día, para "Ya terminé" y cuando el teléfono se enciende o cambia de hora. */
public class AvisosReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context contexto, Intent intento) {
        Context c = contexto.getApplicationContext();
        AppContainer container = ((GymApp) c).container;
        String accion = intento.getAction();
        if (!Notificaciones.REVISAR.equals(accion) && !Notificaciones.TERMINE.equals(accion)) {
            Notificaciones.programar(c, container.reloj);
            return;
        }
        PendingResult pendiente = goAsync();
        container.segundoPlano.execute(() -> {
            try {
                if (Notificaciones.REVISAR.equals(accion)) revisar(c, container);
                else terminar(c, container, intento.getStringExtra(Notificaciones.FECHA));
            } finally {
                if (pendiente != null) pendiente.finish();
            }
        });
    }

    static void revisar(Context c, AppContainer container) {
        Notificaciones.marcarRevisado(c, LocalDate.now(container.reloj));
        Notificaciones.programar(c, container.reloj);
        Notificaciones.mostrar(c, container.avisos.deHoy(Notificaciones.activas(c), Notificaciones.momento(c)), container.reloj);
    }

    /** Un aviso de otro día no marca el de hoy. */
    static void terminar(Context c, AppContainer container, String fecha) {
        if (LocalDate.now(container.reloj).toString().equals(fecha) && container.entrenamiento.marcarHecho()) Notificaciones.entrenamientoGuardado(c);
        else Notificaciones.quitar(c, Aviso.Tipo.ENTRENAMIENTO);
    }
}
