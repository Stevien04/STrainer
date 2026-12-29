package com.apkgym.app;

import android.content.Context;
import android.content.res.ColorStateList;
import android.util.AttributeSet;
import android.view.LayoutInflater;
import android.widget.LinearLayout;
import androidx.annotation.Nullable;
import androidx.core.widget.TextViewCompat;
import com.apkgym.app.databinding.TarjetaImcBinding;
import com.apkgym.domain.Imc;
import com.apkgym.domain.RangoPeso;

/** IMC, estado y peso indicado. Se usa en el formulario y en el detalle. */
public class TarjetaImcView extends LinearLayout {
    private final TarjetaImcBinding vista;

    public TarjetaImcView(Context contexto, @Nullable AttributeSet atributos) {
        super(contexto, atributos);
        setOrientation(VERTICAL);
        vista = TarjetaImcBinding.inflate(LayoutInflater.from(contexto), this);
    }

    void mostrar(Imc imc, RangoPeso rango) {
        int nombre, color;
        switch (imc.estado()) {
            case BAJO_PESO: nombre = R.string.imc_bajo; color = R.color.imc_bajo; break;
            case SALUDABLE: nombre = R.string.imc_saludable; color = R.color.imc_saludable; break;
            case SOBREPESO: nombre = R.string.imc_sobrepeso; color = R.color.imc_sobrepeso; break;
            default: nombre = R.string.imc_obesidad; color = R.color.imc_obesidad;
        }
        vista.estado.setText(nombre);
        TextViewCompat.setCompoundDrawableTintList(vista.estado, ColorStateList.valueOf(getContext().getColor(color)));
        vista.valor.setText(Formato.decimal(imc.valor()));
        vista.escala.mostrar(imc.valor());
        vista.indicado.setText(Formato.rango(rango.minimo(), rango.maximo()));
        vista.ideal.setText(getResources().getString(R.string.valor_kg, Formato.decimal(rango.ideal())));
    }
}
