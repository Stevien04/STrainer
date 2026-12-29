package com.apkgym.usecase;

import com.apkgym.domain.Altura;
import com.apkgym.domain.Perfil;
import com.apkgym.domain.RegistroPeso;
import java.time.Clock;
import java.time.LocalDate;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/** Guarda los datos iniciales o cambia la altura y la meta. */
public final class GuardarPerfil {
    private final PesoRepository repositorio;
    private final Clock reloj;

    public GuardarPerfil(PesoRepository repositorio, Clock reloj) {
        this.repositorio = repositorio;
        this.reloj = reloj;
    }

    /** Primera vez: el peso queda como registro de hoy. Devuelve los errores; vacío si se guardó. */
    public Set<ErrorPeso> inicial(double kg, double metros, double metaKg) {
        Set<ErrorPeso> errores = validar(kg, metros, metaKg);
        if (errores.isEmpty()) {
            repositorio.guardar(new Perfil(new Altura(metros), metaKg), new RegistroPeso(LocalDate.now(reloj), kg));
        }
        return errores;
    }

    /** Edición: el peso corrige el último registro, en su misma fecha; los demás se conservan. */
    public Set<ErrorPeso> actualizar(double kg, double metros, double metaKg, boolean confirmado) {
        List<RegistroPeso> registros = repositorio.registros();
        Set<ErrorPeso> errores = validar(kg, metros, metaKg);
        if (!errores.isEmpty()) return errores;

        RegistroPeso ultimo = registros.get(registros.size() - 1);
        RegistroPeso corregido = new RegistroPeso(ultimo.fecha(), kg);
        if (Math.abs(kg - ultimo.kg()) > 0.001) ValidarPeso.conHistorial(corregido, registros, confirmado, errores);
        if (errores.isEmpty()) repositorio.guardar(new Perfil(new Altura(metros), metaKg), corregido);
        return errores;
    }

    private static Set<ErrorPeso> validar(double kg, double metros, double metaKg) {
        Set<ErrorPeso> errores = EnumSet.noneOf(ErrorPeso.class);
        if (!RegistroPeso.esValido(kg)) errores.add(ErrorPeso.PESO_INVALIDO);
        if (!Altura.esValida(metros)) errores.add(ErrorPeso.ALTURA_INVALIDA);
        if (!RegistroPeso.esValido(metaKg)) errores.add(ErrorPeso.META_INVALIDA);
        if (!errores.isEmpty()) return errores;

        Perfil perfil = new Perfil(new Altura(metros), metaKg);
        ValidarPeso.conAltura(kg, perfil.altura(), errores);
        if (perfil.metaDemasiadoBaja(kg)) errores.add(ErrorPeso.META_DEMASIADO_BAJA);
        if (perfil.metaDemasiadoAlta(kg)) errores.add(ErrorPeso.META_DEMASIADO_ALTA);
        return errores;
    }
}
