package com.apkgym.app;

import android.content.Context;
import androidx.annotation.StringRes;
import com.apkgym.domain.Ejercicio;
import com.apkgym.domain.PerfilEntreno;
import com.apkgym.domain.Rutina;
import com.apkgym.domain.Zona;
import java.time.DayOfWeek;
import java.util.ArrayList;
import java.util.List;

/** Cómo se dicen en pantalla las respuestas y los ejercicios. */
final class TextoEntreno {
    private TextoEntreno() { }

    @StringRes static int disciplina(PerfilEntreno.Disciplina d) {
        switch (d) {
            case GYM: return R.string.gym;
            case CALISTENIA: return R.string.calistenia;
            case NATACION: return R.string.natacion;
            default: return R.string.hibrido;
        }
    }

    @StringRes static int nivel(PerfilEntreno.Nivel n) {
        switch (n) {
            case PRINCIPIANTE: return R.string.principiante;
            case INTERMEDIO: return R.string.intermedio;
            default: return R.string.avanzado;
        }
    }

    @StringRes static int objetivo(PerfilEntreno.Objetivo o) {
        switch (o) {
            case BAJAR_GRASA: return R.string.bajar_grasa;
            case GANAR_MUSCULO: return R.string.ganar_musculo;
            case FUERZA: return R.string.fuerza;
            default: return R.string.resistencia;
        }
    }

    static String perfil(Context c, PerfilEntreno p) {
        return c.getString(R.string.perfil_detalle, c.getString(nivel(p.nivel())), p.diasPorSemana(), Formato.duracion(p.minutos()),
                c.getString(objetivo(p.objetivo())));
    }

    static String zona(Context c, Zona z) { return c.getString(z.grupo().map(CatalogoDialog::nombreGrupo).orElse(R.string.zona_otros)); }

    /** «Pecho · Brazos · 1 h 30 min». */
    static String zonasYDuracion(Context c, Rutina r) {
        List<String> partes = new ArrayList<>();
        for (Zona z : Zona.de(r.ejercicios())) partes.add(zona(c, z));
        if (r.minutos().isPresent()) partes.add(Formato.duracion(r.minutos().getAsInt()));
        return String.join(" · ", partes);
    }

    /** «L · X · V», o «Sin día fijo». */
    static String dias(Context c, Rutina r) {
        if (r.dias().isEmpty()) return c.getString(R.string.sin_dia);
        List<String> letras = new ArrayList<>();
        for (DayOfWeek d : DayOfWeek.values()) if (r.dias().contains(d)) letras.add(c.getString(nombreDia(d)));
        return String.join(" · ", letras);
    }

    @StringRes static int nombreDia(DayOfWeek d) {
        switch (d) {
            case MONDAY: return R.string.lunes;
            case TUESDAY: return R.string.martes;
            case WEDNESDAY: return R.string.miercoles;
            case THURSDAY: return R.string.jueves;
            case FRIDAY: return R.string.viernes;
            case SATURDAY: return R.string.sabado;
            default: return R.string.domingo;
        }
    }

    /** «4 × 10 rep · 40 kg». */
    static String detalle(Context c, Ejercicio e) {
        @StringRes int base;
        switch (e.medida()) {
            case SEGUNDOS: base = R.string.detalle_seg; break;
            case MINUTOS: base = R.string.detalle_min; break;
            case METROS: base = R.string.detalle_metros; break;
            default: base = R.string.detalle_reps;
        }
        String texto = c.getString(base, e.series(), e.cantidad());
        return e.kg().isPresent() ? c.getString(R.string.detalle_con_kg, texto, Formato.exacto(e.kg().getAsDouble())) : texto;
    }
}
