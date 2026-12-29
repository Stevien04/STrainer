package com.apkgym.usecase;

import com.apkgym.domain.BalanceDiario;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.ToDoubleFunction;

/**
 * El peso según la comida anotada y los entrenamientos hechos. Un día sin su comida anotada no cuenta.
 *
 * @param hoy        lo que va del día; puede no tener comida todavía
 * @param dias       los días del periodo actual que cuentan, sin hoy
 * @param periodo    el cambio aproximado del periodo actual
 * @param pesoHoy    lo que marcaría hoy la balanza desde el último registro; vacío si ningún día cuenta
 * @param porPunto   el cambio aproximado de cada punto del progreso, por su inicio; sin los que no tienen días que cuenten
 */
public record ResumenBalance(BalanceDiario hoy, List<BalanceDiario> dias, Estimado periodo, Optional<Estimado> pesoHoy,
                             Map<LocalDate, Estimado> porPunto) {
    /** Kilos, y cuántos de los días pasados se pudieron contar. */
    public record Estimado(double kg, int contados, int pasados) {
        public boolean faltanDias() { return contados < pasados; }
    }

    public double promedio(ToDoubleFunction<BalanceDiario> dato) {
        return dias.stream().mapToDouble(dato).average().orElse(0);
    }
}
