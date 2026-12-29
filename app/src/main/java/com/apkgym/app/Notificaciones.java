package com.apkgym.app;

import android.app.AlarmManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.widget.RemoteViews;
import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import com.apkgym.domain.Aviso;
import java.time.Clock;
import java.time.Duration;
import java.time.LocalDate;
import java.time.ZonedDateTime;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/**
 * Los avisos en el teléfono: qué activó la persona, cuándo toca revisar y cómo se ven.
 * Qué recordar lo decide el caso de uso Avisos. Vienen apagados: cada quien activa los que quiere.
 */
final class Notificaciones {
    static final String REVISAR = "com.apkgym.app.REVISAR", TERMINE = "com.apkgym.app.TERMINE", FECHA = "fecha";
    private static final String MOMENTO = "momento", REVISADO = "revisado", PREGUNTADO = "preguntado";

    private Notificaciones() { }

    /* ---- Lo que eligió la persona ---- */

    static boolean activa(Context c, Aviso.Tipo tipo) { return ajustes(c).getBoolean(tipo.name(), false); }

    static Set<Aviso.Tipo> activas(Context c) {
        Set<Aviso.Tipo> activas = EnumSet.noneOf(Aviso.Tipo.class);
        for (Aviso.Tipo t : Aviso.Tipo.values()) if (activa(c, t)) activas.add(t);
        return activas;
    }

    static Aviso.Momento momento(Context c) {
        return Aviso.Momento.valueOf(ajustes(c).getString(MOMENTO, Aviso.Momento.NOCHE.name()));
    }

    static void activar(Context c, Aviso.Tipo tipo, boolean si, Clock reloj) {
        boolean primera = activas(c).isEmpty();
        ajustes(c).edit().putBoolean(tipo.name(), si).apply();
        if (si && primera) empezarDesdeAhora(c, reloj);
        if (!si) NotificationManagerCompat.from(c).cancel(tipo.ordinal());
        programar(c, reloj);
    }

    static void elegir(Context c, Aviso.Momento momento, Clock reloj) {
        ajustes(c).edit().putString(MOMENTO, momento.name()).apply();
        empezarDesdeAhora(c, reloj);
        programar(c, reloj);
    }

    /** Si la hora de hoy ya pasó, el primer aviso es mañana: activar no debe disparar uno al instante. */
    private static void empezarDesdeAhora(Context c, Clock reloj) {
        ZonedDateTime ahora = ZonedDateTime.now(reloj);
        LocalDate hoy = ahora.toLocalDate();
        marcarRevisado(c, ahora.toLocalTime().isBefore(momento(c).hora()) ? hoy.minusDays(1) : hoy);
    }

    static boolean permitidas(Context c) { return NotificationManagerCompat.from(c).areNotificationsEnabled(); }

    static boolean yaPregunto(Context c) { return ajustes(c).getBoolean(PREGUNTADO, false); }

    static void recordarPregunta(Context c) { ajustes(c).edit().putBoolean(PREGUNTADO, true).apply(); }

    private static SharedPreferences ajustes(Context c) { return c.getSharedPreferences("notificaciones", Context.MODE_PRIVATE); }

    /* ---- Cuándo ---- */

    static void marcarRevisado(Context c, LocalDate dia) { ajustes(c).edit().putString(REVISADO, dia.toString()).apply(); }

    /** Deja puesta la próxima revisión. Si la de hoy se perdió (teléfono apagado), sale enseguida. */
    static void programar(Context c, Clock reloj) {
        AlarmManager alarmas = c.getSystemService(AlarmManager.class);
        PendingIntent revision = PendingIntent.getBroadcast(c, 0, new Intent(c, AvisosReceiver.class).setAction(REVISAR),
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        if (activas(c).isEmpty()) {
            alarmas.cancel(revision);
            return;
        }
        LocalDate hoy = LocalDate.now(reloj);
        LocalDate dia = hoy.toString().equals(ajustes(c).getString(REVISADO, null)) ? hoy.plusDays(1) : hoy;
        alarmas.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,
                dia.atTime(momento(c).hora()).atZone(reloj.getZone()).toInstant().toEpochMilli(), revision);
    }

    /* ---- Cómo se ven ---- */

    static void mostrar(Context c, List<Aviso> avisos, Clock reloj) { for (Aviso a : avisos) mostrar(c, a, reloj, false); }

    /** Los que están activos, tal como llegarán. Sin el botón: un ejemplo no debe marcar nada. */
    static void ejemplo(Context c, Clock reloj) {
        for (Aviso.Tipo t : activas(c)) {
            Aviso.Motivo motivo = t == Aviso.Tipo.ENTRENAMIENTO ? Aviso.Motivo.ENTRENO_HOY
                    : t == Aviso.Tipo.COMIDA ? Aviso.Motivo.COMIDA_HOY : Aviso.Motivo.PESAJE_MANANA;
            mostrar(c, new Aviso(motivo, t == Aviso.Tipo.ENTRENAMIENTO ? c.getString(R.string.aviso_tu_rutina) : ""), reloj, true);
        }
    }

    private static void mostrar(Context c, Aviso a, Clock reloj, boolean ejemplo) {
        NotificationCompat.Builder n;
        switch (a.motivo()) {
            case ENTRENO_HOY: n = nueva(c, a.motivo().tipo(), c.getString(R.string.aviso_hoy_toca, a.rutina()), c.getString(R.string.aviso_hoy_toca_nota)); break;
            case ENTRENO_SIN_MARCAR: n = nueva(c, a.motivo().tipo(), c.getString(R.string.aviso_terminaste, a.rutina()), c.getString(R.string.aviso_terminaste_nota)); break;
            case ENTRENO_MANANA: n = nueva(c, a.motivo().tipo(), c.getString(R.string.aviso_manana_toca, a.rutina()), c.getString(R.string.aviso_manana_toca_nota)); break;
            case COMIDA_HOY: n = nueva(c, a.motivo().tipo(), c.getString(R.string.aviso_comida_hoy), c.getString(R.string.aviso_comida_hoy_nota)); break;
            case COMIDA_AYER: n = nueva(c, a.motivo().tipo(), c.getString(R.string.aviso_comida_ayer), c.getString(R.string.aviso_comida_ayer_nota)); break;
            default: n = nueva(c, a.motivo().tipo(), c.getString(R.string.aviso_pesaje), c.getString(R.string.aviso_pesaje_nota));
        }
        ZonedDateTime ahora = ZonedDateTime.now(reloj);
        LocalDate hoy = ahora.toLocalDate();
        if (!ejemplo && (a.motivo() == Aviso.Motivo.ENTRENO_SIN_MARCAR || a.motivo() == Aviso.Motivo.ENTRENO_HOY)) {
            // Solo se puede marcar el entrenamiento de hoy: a medianoche el aviso ya no sirve.
            n.setTimeoutAfter(Duration.between(ahora, hoy.plusDays(1).atStartOfDay(reloj.getZone())).toMillis());
            n.addAction(0, c.getString(R.string.aviso_ya_termine), PendingIntent.getBroadcast(c, 1,
                    new Intent(c, AvisosReceiver.class).setAction(TERMINE).putExtra(FECHA, hoy.toString()),
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE));
        }
        publicar(c, a.motivo().tipo(), n);
    }

    /** Reemplaza al aviso que se acaba de responder y se va solo. */
    static void entrenamientoGuardado(Context c) {
        publicar(c, Aviso.Tipo.ENTRENAMIENTO, nueva(c, Aviso.Tipo.ENTRENAMIENTO, c.getString(R.string.aviso_guardado), c.getString(R.string.aviso_guardado_nota))
                .setSilent(true).setTimeoutAfter(8000));
    }

    static void quitar(Context c, Aviso.Tipo tipo) { NotificationManagerCompat.from(c).cancel(tipo.ordinal()); }

    private static NotificationCompat.Builder nueva(Context c, Aviso.Tipo tipo, String titulo, String nota) {
        Intent abrir = new Intent(c, MainActivity.class).putExtra(MainActivity.DESTINO, tipo.name())
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        return new NotificationCompat.Builder(c, tipo.name())
                .setSmallIcon(tipo == Aviso.Tipo.ENTRENAMIENTO ? R.drawable.ic_rutinas : tipo == Aviso.Tipo.COMIDA ? R.drawable.ic_comida : R.drawable.ic_balanza)
                .setColor(c.getColor(R.color.cian_profundo))
                .setContentTitle(titulo).setContentText(nota)
                .setStyle(new NotificationCompat.DecoratedCustomViewStyle())
                .setCustomContentView(dibujo(c, R.layout.aviso, tipo, titulo, nota))
                .setCustomBigContentView(dibujo(c, R.layout.aviso_grande, tipo, titulo, nota))
                .setGroup(tipo.name()) // sueltos: si Android los junta en uno, no se ve la animación
                .setCategory(Notification.CATEGORY_REMINDER)
                .setAutoCancel(true)
                .setContentIntent(PendingIntent.getActivity(c, tipo.ordinal(), abrir, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE));
    }

    /** La animación va en una barra de progreso, la única vista que Android anima sola dentro de un aviso. */
    private static RemoteViews dibujo(Context c, int diseno, Aviso.Tipo tipo, String titulo, String nota) {
        RemoteViews v = new RemoteViews(c.getPackageName(), diseno);
        v.setTextViewText(R.id.aviso_titulo, titulo);
        v.setTextViewText(R.id.aviso_nota, nota);
        v.setViewVisibility(R.id.anima_entreno, tipo == Aviso.Tipo.ENTRENAMIENTO ? android.view.View.VISIBLE : android.view.View.GONE);
        v.setViewVisibility(R.id.anima_comida, tipo == Aviso.Tipo.COMIDA ? android.view.View.VISIBLE : android.view.View.GONE);
        v.setViewVisibility(R.id.anima_pesaje, tipo == Aviso.Tipo.PESAJE ? android.view.View.VISIBLE : android.view.View.GONE);
        return v;
    }

    private static void publicar(Context c, Aviso.Tipo tipo, NotificationCompat.Builder n) {
        if (!permitidas(c)) return;
        int nombre = tipo == Aviso.Tipo.ENTRENAMIENTO ? R.string.aviso_entrenamiento : tipo == Aviso.Tipo.COMIDA ? R.string.aviso_comida : R.string.aviso_peso;
        NotificationManager sistema = c.getSystemService(NotificationManager.class);
        sistema.createNotificationChannel(new NotificationChannel(tipo.name(), c.getString(nombre), NotificationManager.IMPORTANCE_DEFAULT));
        sistema.notify(tipo.ordinal(), n.build());
    }
}
