package com.apkgym.domain;

import java.time.LocalTime;
import java.util.Objects;

/**
 * Algo que conviene recordarle a la persona.
 *
 * @param rutina el nombre de la rutina en los avisos de entrenamiento; vacío en los demás
 */
public record Aviso(Motivo motivo, String rutina) {
    public enum Tipo { ENTRENAMIENTO, COMIDA, PESAJE }

    /** En qué parte del día quiere la persona que le avisen. */
    public enum Momento {
        MANANA(8), TARDE(14), NOCHE(20);

        private final int hora;

        Momento(int hora) { this.hora = hora; }

        public LocalTime hora() { return LocalTime.of(hora, 0); }
    }

    public enum Motivo {
        ENTRENO_HOY(Tipo.ENTRENAMIENTO), ENTRENO_SIN_MARCAR(Tipo.ENTRENAMIENTO), ENTRENO_MANANA(Tipo.ENTRENAMIENTO),
        COMIDA_HOY(Tipo.COMIDA), COMIDA_AYER(Tipo.COMIDA), PESAJE_MANANA(Tipo.PESAJE);

        private final Tipo tipo;

        Motivo(Tipo tipo) { this.tipo = tipo; }

        public Tipo tipo() { return tipo; }
    }

    public Aviso {
        Objects.requireNonNull(motivo);
        Objects.requireNonNull(rutina);
    }

    public Aviso(Motivo motivo) { this(motivo, ""); }
}
