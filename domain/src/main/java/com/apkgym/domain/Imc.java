package com.apkgym.domain;

/** Índice de masa corporal, redondeado a un decimal. */
public record Imc(double valor, EstadoImc estado) {
    public static Imc de(double kg, Altura altura) {
        double valor = Math.round(kg / (altura.metros() * altura.metros()) * 10) / 10.0;
        return new Imc(valor, EstadoImc.de(valor));
    }
}
