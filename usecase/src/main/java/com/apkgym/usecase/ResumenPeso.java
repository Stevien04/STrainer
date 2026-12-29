package com.apkgym.usecase;

import com.apkgym.domain.Imc;
import com.apkgym.domain.MetaRitmo;
import com.apkgym.domain.Perfil;
import com.apkgym.domain.RangoPeso;
import com.apkgym.domain.RegistroPeso;
import com.apkgym.domain.RitmoReal;
import com.apkgym.domain.RitmoSemanal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.OptionalDouble;

/** Todo lo que las pantallas muestran sobre el peso. */
public record ResumenPeso(
        Perfil perfil,
        double inicialKg,
        double actualKg,
        LocalDate ultimaFecha,
        OptionalDouble cambioSemana,
        double avance,
        Imc imc,
        RangoPeso rangoIndicado,
        Optional<RitmoSemanal> ritmo,
        Optional<MetaRitmo> metaRitmo,
        Optional<LocalDate> llegadaConMeta,
        Optional<RitmoReal> ritmoReal,
        List<RegistroPeso> recientes) { }
