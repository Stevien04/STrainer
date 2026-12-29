package com.apkgym.domain;

import java.util.Optional;

/**
 * Cuánto correr o nadar y a qué ritmo, según el nivel, el objetivo y el tiempo de la sesión.
 * Son rangos orientativos para entrenar, no marcas de competición.
 *
 * @param metrosMin distancia recomendada, redondeada (500 m al correr, 50 m al nadar)
 * @param ritmoMin  el ritmo más rápido que conviene, en segundos por km al correr o por 100 m al nadar
 * @param ritmoMax  el más lento
 */
public record GuiaCardio(Tipo tipo, int metrosMin, int metrosMax, int ritmoMin, int ritmoMax) {
    public enum Tipo { CORRER, NADAR }

    /** Parte de la sesión que queda para el trabajo, quitando calentamiento y vuelta a la calma. */
    private static final double TIEMPO_UTIL = 0.8;

    public static Optional<GuiaCardio> para(String ejercicio, PerfilEntreno perfil) {
        switch (ejercicio) {
            case "Cinta de correr":
            case "Correr al aire libre":
                return Optional.of(correr(perfil));
            case "Crol": return Optional.of(nadar(perfil, 1.0, 1.0));
            case "Nado de espalda": return Optional.of(nadar(perfil, 1.1, 1.0));
            case "Braza": return Optional.of(nadar(perfil, 1.25, 0.8));
            case "Mariposa": return Optional.of(nadar(perfil, 1.1, 0.25));
            case "Estilos combinados": return Optional.of(nadar(perfil, 1.12, 0.6));
            case "Patada con tabla": return Optional.of(nadar(perfil, 1.5, 0.3));
            case "Brazada con pull buoy": return Optional.of(nadar(perfil, 1.05, 0.4));
            default: return Optional.empty();
        }
    }

    private static GuiaCardio correr(PerfilEntreno p) {
        double[] km;
        int[] ritmo;
        switch (p.nivel()) {
            case PRINCIPIANTE: km = new double[]{2, 3}; ritmo = new int[]{420, 510}; break;
            case INTERMEDIO: km = new double[]{4, 6}; ritmo = new int[]{345, 405}; break;
            default: km = new double[]{8, 12}; ritmo = new int[]{285, 330};
        }
        return armar(Tipo.CORRER, p, km[0] * 1000, km[1] * 1000, ritmo[0], ritmo[1], 1000, 500);
    }

    /**
     * @param ritmoFactor cuánto más lento que el crol
     * @param distanciaFactor qué parte de la distancia del crol
     */
    private static GuiaCardio nadar(PerfilEntreno p, double ritmoFactor, double distanciaFactor) {
        double[] m;
        int[] ritmo;
        switch (p.nivel()) {
            case PRINCIPIANTE: m = new double[]{300, 600}; ritmo = new int[]{165, 210}; break;
            case INTERMEDIO: m = new double[]{1000, 1600}; ritmo = new int[]{125, 155}; break;
            default: m = new double[]{2000, 3000}; ritmo = new int[]{95, 115};
        }
        return armar(Tipo.NADAR, p, m[0] * distanciaFactor, m[1] * distanciaFactor,
                (int) Math.round(ritmo[0] * ritmoFactor), (int) Math.round(ritmo[1] * ritmoFactor), 100, 50);
    }

    /** @param por los metros a los que se refiere el ritmo */
    private static GuiaCardio armar(Tipo tipo, PerfilEntreno p, double min, double max, int rapido, int lento, int por, int paso) {
        switch (p.objetivo()) {
            case RESISTENCIA: min *= 1.3; max *= 1.3; break;
            case BAJAR_GRASA: min *= 1.15; max *= 1.15; rapido += 10; lento += 15; break; // más largo y más suave
            default: min *= 0.8; max *= 0.8; // fuerza o músculo: el cardio acompaña, no manda
        }
        // Que quepa en la sesión al ritmo más lento.
        double cabe = p.minutos() * 60 * TIEMPO_UTIL / lento * por;
        max = Math.min(max, cabe);
        min = Math.min(min, max);
        int metrosMin = Math.max(paso, redondear(min, paso)), metrosMax = Math.max(metrosMin, redondear(max, paso));
        return new GuiaCardio(tipo, metrosMin, metrosMax, redondear(rapido, 5), redondear(lento, 5));
    }

    private static int redondear(double valor, int paso) { return (int) (Math.round(valor / paso) * paso); }

    /** Segundos que lleva la distancia a un ritmo dado. */
    public int segundos(int metros, int ritmo) {
        return (int) Math.round((double) metros / (tipo == Tipo.CORRER ? 1000 : 100) * ritmo);
    }
}
