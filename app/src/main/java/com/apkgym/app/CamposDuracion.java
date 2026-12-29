package com.apkgym.app;

import android.text.Editable;
import com.apkgym.app.databinding.CamposDuracionBinding;
import com.apkgym.domain.Sesion;
import java.util.OptionalInt;

/** Horas y minutos que se escriben por separado. Vale solo uno de los dos: 2 h 30 min o 150 min. */
final class CamposDuracion {
    private final CamposDuracionBinding vista;
    private final String nota;

    /** @param nota lo que se lee debajo mientras no hay nada escrito */
    CamposDuracion(CamposDuracionBinding vista, String nota) {
        this.vista = vista;
        this.nota = nota;
        vista.duracionHoras.addTextChangedListener(Escucha.alCambiar(this::actualizar));
        vista.duracionMinutos.addTextChangedListener(Escucha.alCambiar(this::actualizar));
        actualizar();
    }

    void poner(int minutos) {
        vista.duracionHoras.setText(minutos < 60 ? "" : String.valueOf(minutos / 60));
        vista.duracionMinutos.setText(minutos % 60 == 0 ? "" : String.valueOf(minutos % 60));
        vista.duracionMinutos.setSelection(vista.duracionMinutos.length());
    }

    /** Vacío si no escribió nada o si no vale. */
    OptionalInt minutos() {
        int total = total();
        return Sesion.minutosValidos(total) ? OptionalInt.of(total) : OptionalInt.empty();
    }

    /** Verdadero si está vacío o si lo escrito vale. */
    boolean admisible() { return vacio() || Sesion.minutosValidos(total()); }

    private boolean vacio() { return vista.duracionHoras.length() == 0 && vista.duracionMinutos.length() == 0; }

    private int total() { return entero(vista.duracionHoras.getText()) * 60 + entero(vista.duracionMinutos.getText()); }

    private static int entero(Editable t) { return t != null && t.toString().matches("\\d{1,3}") ? Integer.parseInt(t.toString()) : 0; }

    private void actualizar() {
        boolean mal = !admisible();
        vista.duracionNota.setText(mal ? vista.getRoot().getContext().getString(R.string.error_duracion, Formato.duracion(Sesion.MINUTOS_MAXIMO))
                : vacio() ? nota : vista.getRoot().getContext().getString(R.string.duracion_total, Formato.duracion(total())));
        vista.duracionNota.setTextColor(vista.getRoot().getContext().getColor(mal ? R.color.error : R.color.tinta_suave));
    }
}
