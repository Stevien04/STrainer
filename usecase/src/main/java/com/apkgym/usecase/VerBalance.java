package com.apkgym.usecase;

import com.apkgym.domain.BalanceDiario;
import com.apkgym.domain.Nutrientes;
import com.apkgym.domain.Perfil;
import com.apkgym.domain.PerfilEntreno;
import com.apkgym.domain.PerfilNutricion;
import com.apkgym.domain.Periodo;
import com.apkgym.domain.PuntoProgreso;
import com.apkgym.domain.RegistroPeso;
import com.apkgym.domain.Sesion;
import com.apkgym.usecase.ResumenBalance.Estimado;
import java.time.Clock;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import java.util.stream.Collectors;

/** Cruza el peso con la comida anotada y los entrenamientos hechos. */
public final class VerBalance {
    private final PesoRepository peso;
    private final EntrenoRepository entreno;
    private final NutricionRepository comida;
    private final Clock reloj;

    public VerBalance(PesoRepository peso, EntrenoRepository entreno, NutricionRepository comida, Clock reloj) {
        this.peso = peso;
        this.entreno = entreno;
        this.comida = comida;
        this.reloj = reloj;
    }

    /** Vacío si falta la edad y el sexo, o el peso y la estatura: sin eso no se sabe cuánto gasta. */
    public Optional<ResumenBalance> ver(Periodo periodo) {
        List<RegistroPeso> registros = peso.registros();
        Optional<PerfilNutricion> perfil = comida.perfil();
        Optional<Perfil> medidas = peso.perfil();
        if (registros.isEmpty() || perfil.isEmpty() || medidas.isEmpty()) return Optional.empty();

        LocalDate hoy = LocalDate.now(reloj), inicio = periodo.inicio(hoy);
        LocalDate primero = periodo.inicio(registros.get(0).fecha());
        LocalDate desde = primero.isBefore(inicio) ? primero : inicio;
        Map<LocalDate, Nutrientes> comido = comida.totalesPorDia(desde, hoy);
        Map<LocalDate, Sesion> sesiones = entreno.sesiones(desde, hoy).stream().collect(Collectors.toMap(Sesion::fecha, s -> s, (a, b) -> b));
        Optional<PerfilEntreno> perfilEntreno = entreno.perfil();

        TreeMap<LocalDate, BalanceDiario> completos = new TreeMap<>();
        for (Map.Entry<LocalDate, Nutrientes> e : comido.entrySet()) {
            LocalDate f = e.getKey();
            BalanceDiario b = BalanceDiario.de(f, e.getValue().kcal(), perfil.get(), pesoEn(f, registros), medidas.get().altura(),
                    Optional.ofNullable(sesiones.get(f)), perfilEntreno);
            if (f.isBefore(hoy) && b.completo()) completos.put(f, b);
        }
        BalanceDiario deHoy = BalanceDiario.de(hoy, comido.getOrDefault(hoy, Nutrientes.CERO).kcal(), perfil.get(), pesoEn(hoy, registros),
                medidas.get().altura(), Optional.ofNullable(sesiones.get(hoy)), perfilEntreno);

        Map<LocalDate, Estimado> porPunto = new HashMap<>();
        List<PuntoProgreso> puntos = PuntoProgreso.agrupar(registros, periodo);
        for (int i = 0; i < puntos.size(); i++) {
            LocalDate de = puntos.get(i).inicio(), fin = periodo.siguiente(de);
            if (periodo == Periodo.DIA && i == 0) continue;
            Estimado e = periodo == Periodo.DIA ? sumar(completos, puntos.get(i - 1).inicio(), de) : sumar(completos, de, fin.isAfter(hoy) ? hoy : fin);
            if (e.contados() > 0) porPunto.put(de, e);
        }

        RegistroPeso ultimo = registros.get(registros.size() - 1);
        Estimado desdeUltimo = sumar(completos, ultimo.fecha(), hoy);
        return Optional.of(new ResumenBalance(deHoy, List.copyOf(completos.tailMap(inicio, true).values()), sumar(completos, inicio, hoy),
                desdeUltimo.contados() == 0 ? Optional.empty()
                        : Optional.of(new Estimado(ultimo.kg() + desdeUltimo.kg(), desdeUltimo.contados(), desdeUltimo.pasados())), Map.copyOf(porPunto)));
    }

    /** El cambio entre dos fechas, sin incluir la última, solo con los días que cuentan. */
    private static Estimado sumar(TreeMap<LocalDate, BalanceDiario> completos, LocalDate desde, LocalDate hasta) {
        int dias = (int) ChronoUnit.DAYS.between(desde, hasta);
        if (dias <= 0) return new Estimado(0, 0, 0);
        var cuentan = completos.subMap(desde, hasta).values();
        return new Estimado(cuentan.stream().mapToDouble(BalanceDiario::kg).sum(), cuentan.size(), dias);
    }

    /** El último peso conocido ese día. */
    private static double pesoEn(LocalDate fecha, List<RegistroPeso> registros) {
        double kg = registros.get(0).kg();
        for (RegistroPeso r : registros) if (!r.fecha().isAfter(fecha)) kg = r.kg();
        return kg;
    }
}
